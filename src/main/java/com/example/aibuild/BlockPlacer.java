package com.example.aibuild;

import com.example.aibuild.model.BlockSpec;
import com.example.aibuild.model.BuildPlan;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;

import java.lang.reflect.Method;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class BlockPlacer {
    public static BuildSession placeAdaptive(
            JavaPlugin plugin,
            Location origin,
            BlockFace facing,
            BuildPlan structurePlan,
            Set<Material> allowed,
            int placePerTickBase,
            int placePerTickMin,
            int placePerTickMax,
            double targetTps,
            long progressIntervalMs,
            boolean replaceOnlyAir,
            boolean allowSelfOverwriteInDetail,
            boolean expectDetail,
            Player player,
            BuildHistory history
    ) {
        BuildSession session = new BuildSession(
                plugin,
                origin,
                facing,
                allowed,
                placePerTickBase,
                placePerTickMin,
                placePerTickMax,
                targetTps,
                progressIntervalMs,
                replaceOnlyAir,
                allowSelfOverwriteInDetail,
                expectDetail,
                player,
                history
        );
        session.enqueueStructurePhase(structurePlan);
        session.start();
        return session;
    }

    // Backward compatible wrapper for existing code paths.
    public static void placeBatched(
            JavaPlugin plugin,
            Location origin,
            BlockFace facing,
            BuildPlan plan,
            Set<Material> allowed,
            int placePerTick,
            boolean replaceOnlyAir,
            Player player,
            BuildHistory history
    ) {
        BuildSession session = placeAdaptive(
                plugin,
                origin,
                facing,
                plan,
                allowed,
                placePerTick,
                placePerTick,
                placePerTick,
                20.0,
                5000L,
                replaceOnlyAir,
                true,
                false,
                player,
                history
        );
        session.markDetailComplete(true);
    }

    public static void undoLast(JavaPlugin plugin, Player player, BuildHistory history, int placePerTick) {
        Deque<BuildHistory.PlacedBlock> last = history.pop(player.getUniqueId());
        if (last == null || last.isEmpty()) {
            player.sendMessage(ChatColor.YELLOW + "Nothing to undo.");
            return;
        }

        new BukkitRunnable() {
            @Override
            public void run() {
                int n = 0;
                while (n < placePerTick && !last.isEmpty()) {
                    BuildHistory.PlacedBlock pb = last.removeLast();
                    pb.loc().getBlock().setType(pb.previous(), false);
                    n++;
                }
                if (last.isEmpty()) {
                    player.sendMessage(ChatColor.GREEN + "Undo complete.");
                    cancel();
                }
            }
        }.runTaskTimer(plugin, 1L, 1L);
    }

    static int calculateAdaptiveRate(int base, int min, int max, double targetTps, double currentTps) {
        int safeBase = Math.max(1, base);
        int safeMin = Math.max(1, min);
        int safeMax = Math.max(safeMin, max);
        double safeTarget = Math.max(1.0, targetTps);
        double safeCurrent = Math.max(1.0, currentTps);
        double ratio = Math.min(1.0, safeCurrent / safeTarget);
        int scaled = (int) Math.round(safeBase * ratio);
        return Math.max(safeMin, Math.min(safeMax, scaled));
    }

    static double readCurrentTps(JavaPlugin plugin) {
        try {
            Method method = plugin.getServer().getClass().getMethod("getTPS");
            Object value = method.invoke(plugin.getServer());
            if (value instanceof double[] tps && tps.length > 0) {
                return tps[0];
            }
        } catch (Exception ignored) {
            // Fall through to default
        }
        return 20.0;
    }

    public static class BuildSession {
        private final JavaPlugin plugin;
        private final World world;
        private final int originX;
        private final int originY;
        private final int originZ;
        private final BlockFace facing;
        private final Set<Material> allowed;
        private final int placePerTickBase;
        private final int placePerTickMin;
        private final int placePerTickMax;
        private final double targetTps;
        private final long progressIntervalMs;
        private final boolean replaceOnlyAir;
        private final boolean allowSelfOverwriteInDetail;
        private final boolean expectDetail;
        private final Player player;
        private final BuildHistory history;

        private final Deque<QueuedBlock> queue = new ArrayDeque<>();
        private final Set<Long> preExistingNonAir = new HashSet<>();
        private final Set<Long> ownedCoords = new HashSet<>();
        private final Deque<BuildHistory.PlacedBlock> placedHistory = new ArrayDeque<>();

        private volatile boolean detailComplete;
        private volatile boolean detailSucceeded = true;
        private long lastProgressMs = System.currentTimeMillis();
        private int totalStructureBlocks;
        private int totalDetailBlocks;
        private int totalPlacedBlocks;
        private int totalSkippedBlocks;
        private boolean snapshotTaken;

        private BuildSession(
                JavaPlugin plugin,
                Location origin,
                BlockFace facing,
                Set<Material> allowed,
                int placePerTickBase,
                int placePerTickMin,
                int placePerTickMax,
                double targetTps,
                long progressIntervalMs,
                boolean replaceOnlyAir,
                boolean allowSelfOverwriteInDetail,
                boolean expectDetail,
                Player player,
                BuildHistory history
        ) {
            this.plugin = plugin;
            this.world = origin.getWorld();
            this.originX = origin.getBlockX();
            this.originY = origin.getBlockY();
            this.originZ = origin.getBlockZ();
            this.facing = facing;
            this.allowed = allowed;
            this.placePerTickBase = placePerTickBase;
            this.placePerTickMin = placePerTickMin;
            this.placePerTickMax = placePerTickMax;
            this.targetTps = targetTps;
            this.progressIntervalMs = Math.max(500L, progressIntervalMs);
            this.replaceOnlyAir = replaceOnlyAir;
            this.allowSelfOverwriteInDetail = allowSelfOverwriteInDetail;
            this.expectDetail = expectDetail;
            this.player = player;
            this.history = history;
            this.detailComplete = !expectDetail;
        }

        public synchronized void enqueueStructurePhase(BuildPlan plan) {
            if (plan == null || plan.blocks == null || plan.size == null) return;
            snapshotNonAirBoundingBox(plan);
            int count = enqueuePlan(plan, Phase.STRUCTURE);
            totalStructureBlocks += count;
        }

        public synchronized void enqueueDetailPhase(BuildPlan plan) {
            if (plan == null || plan.blocks == null || plan.size == null) {
                return;
            }
            int count = enqueuePlan(plan, Phase.DETAIL);
            totalDetailBlocks += count;
        }

        public synchronized void markDetailComplete(boolean success) {
            detailComplete = true;
            detailSucceeded = success;
        }

        private void start() {
            new BukkitRunnable() {
                @Override
                public void run() {
                    int adaptiveRate = calculateAdaptiveRate(
                            placePerTickBase,
                            placePerTickMin,
                            placePerTickMax,
                            targetTps,
                            readCurrentTps(plugin)
                    );

                    int processed = 0;
                    while (processed < adaptiveRate) {
                        QueuedBlock next;
                        synchronized (BuildSession.this) {
                            next = queue.pollFirst();
                        }
                        if (next == null) break;

                        processBlock(next);
                        processed++;
                    }

                    long now = System.currentTimeMillis();
                    if (now - lastProgressMs >= progressIntervalMs) {
                        sendProgress();
                        lastProgressMs = now;
                    }

                    if (isDone()) {
                        history.store(player.getUniqueId(), placedHistory);
                        String suffix = expectDetail && !detailSucceeded
                                ? " (detail pass skipped)"
                                : "";
                        player.sendMessage(ChatColor.GREEN + "✓ Build complete: " + totalPlacedBlocks +
                                " blocks placed" + suffix);
                        cancel();
                    }
                }
            }.runTaskTimer(plugin, 1L, 1L);
        }

        private synchronized boolean isDone() {
            return queue.isEmpty() && detailComplete;
        }

        private synchronized int enqueuePlan(BuildPlan plan, Phase phase) {
            List<BlockSpec> sorted = new ArrayList<>(plan.blocks);
            sorted.sort(Comparator
                    .comparingInt((BlockSpec b) -> b.layer != null ? b.layer : 0)
                    .thenComparingInt(b -> b.dy));

            int count = 0;
            for (BlockSpec spec : sorted) {
                Material material = safeMaterial(spec.material, allowed);
                if (material == null) continue;

                int[] xz = Rotation.rotateXZ(spec.dx, spec.dz, facing);
                int worldX = originX + xz[0];
                int worldY = originY + spec.dy;
                int worldZ = originZ + xz[1];
                int layer = spec.layer != null ? spec.layer : 0;

                queue.addLast(new QueuedBlock(worldX, worldY, worldZ, material, spec.blockData, layer, phase));
                count++;
            }
            return count;
        }

        private void processBlock(QueuedBlock qb) {
            Block block = world.getBlockAt(qb.x, qb.y, qb.z);
            long key = coordKey(qb.x, qb.y, qb.z);

            if (!canReplace(qb, block, key)) {
                totalSkippedBlocks++;
                return;
            }

            Material previous = block.getType();
            if (previous == qb.material && isSameBlockData(block, qb.material, qb.blockData)) {
                return;
            }

            applyBlockFast(block, qb.material, qb.blockData);
            placedHistory.addLast(new BuildHistory.PlacedBlock(new Location(world, qb.x, qb.y, qb.z), previous));
            ownedCoords.add(key);
            totalPlacedBlocks++;
        }

        private boolean canReplace(QueuedBlock qb, Block block, long key) {
            if (!replaceOnlyAir) {
                return true;
            }

            if (qb.phase == Phase.DETAIL && ownedCoords.contains(key)) {
                return allowSelfOverwriteInDetail;
            }

            if (preExistingNonAir.contains(key) && !ownedCoords.contains(key)) {
                return false;
            }

            return block.getType() == Material.AIR;
        }

        private boolean isSameBlockData(Block block, Material material, String blockData) {
            if (blockData == null || blockData.isBlank()) {
                return true;
            }
            try {
                BlockData desired = Bukkit.createBlockData(normalizeBlockData(material, blockData));
                return block.getBlockData().matches(desired);
            } catch (Exception ignored) {
                return false;
            }
        }

        private void sendProgress() {
            int totalTarget = totalStructureBlocks + totalDetailBlocks;
            String phaseLabel;
            synchronized (this) {
                QueuedBlock next = queue.peekFirst();
                if (next == null && !detailComplete) {
                    phaseLabel = "waiting for detail pass";
                } else if (next != null) {
                    phaseLabel = next.phase == Phase.STRUCTURE ? "structure" : "detail";
                } else {
                    phaseLabel = "finishing";
                }
            }

            int denominator = Math.max(1, totalTarget);
            int percent = Math.min(100, (totalPlacedBlocks * 100) / denominator);
            player.sendMessage(ChatColor.GRAY + "⚒ Building (" + phaseLabel + ") " +
                    percent + "% (" + totalPlacedBlocks + "/" + denominator + ")");
        }

        private void snapshotNonAirBoundingBox(BuildPlan plan) {
            if (snapshotTaken || plan.size == null) return;
            snapshotTaken = true;

            int minX = Integer.MAX_VALUE;
            int maxX = Integer.MIN_VALUE;
            int minZ = Integer.MAX_VALUE;
            int maxZ = Integer.MIN_VALUE;

            for (int dx = 0; dx < plan.size.x; dx++) {
                for (int dz = 0; dz < plan.size.z; dz++) {
                    int[] xz = Rotation.rotateXZ(dx, dz, facing);
                    int wx = originX + xz[0];
                    int wz = originZ + xz[1];
                    if (wx < minX) minX = wx;
                    if (wx > maxX) maxX = wx;
                    if (wz < minZ) minZ = wz;
                    if (wz > maxZ) maxZ = wz;
                }
            }

            int minY = originY;
            int maxY = originY + Math.max(0, plan.size.y - 1);

            for (int x = minX; x <= maxX; x++) {
                for (int y = minY; y <= maxY; y++) {
                    for (int z = minZ; z <= maxZ; z++) {
                        if (world.getBlockAt(x, y, z).getType() != Material.AIR) {
                            preExistingNonAir.add(coordKey(x, y, z));
                        }
                    }
                }
            }
        }
    }

    private enum Phase {
        STRUCTURE,
        DETAIL
    }

    private record QueuedBlock(int x, int y, int z, Material material, String blockData, int layer, Phase phase) {
    }

    private static Material safeMaterial(String materialName, Set<Material> allowed) {
        if (materialName == null) return null;
        try {
            Material m = Material.valueOf(materialName.toUpperCase(Locale.ROOT));
            return allowed.contains(m) ? m : null;
        } catch (Exception e) {
            return null;
        }
    }

    private static void applyBlockFast(Block block, Material material, String blockData) {
        if (blockData != null && !blockData.isBlank()) {
            try {
                BlockData data = Bukkit.createBlockData(normalizeBlockData(material, blockData));
                block.setBlockData(data, false);
                return;
            } catch (Exception ignored) {
                // Fallback to plain material placement
            }
        }
        block.setType(material, false);
    }

    private static String normalizeBlockData(Material material, String blockData) {
        String trimmed = blockData.trim();
        if (trimmed.startsWith("minecraft:")) return trimmed;
        if (trimmed.startsWith(material.getKey().toString())) return trimmed;
        if (trimmed.startsWith("[")) return material.getKey() + trimmed;
        if (trimmed.contains("[")) return "minecraft:" + trimmed;
        return material.getKey() + "[" + trimmed + "]";
    }

    private static long coordKey(int x, int y, int z) {
        long lx = ((long) x & 0x3FFFFFFL);
        long ly = ((long) y & 0xFFFL);
        long lz = ((long) z & 0x3FFFFFFL);
        return (lx << 38) | (lz << 12) | ly;
    }
}
