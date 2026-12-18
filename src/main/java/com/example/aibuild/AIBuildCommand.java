package com.example.aibuild;

import com.example.aibuild.service.BuildOrchestrator;
import com.example.aibuild.service.ConfigService;
import com.example.aibuild.service.PlanParser;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.block.BlockFace;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class AIBuildCommand implements CommandExecutor {
    private final AIBuildPlugin plugin;
    private final BuildHistory history;
    private final ConfigService config;
    private final BuildOrchestrator orchestrator;

    public AIBuildCommand(AIBuildPlugin plugin, OpenAIClient client, BuildHistory history, ConfigService config) {
        this.plugin = plugin;
        this.history = history;
        this.config = config;
        this.orchestrator = new BuildOrchestrator(
                plugin,
                client,
                history,
                config,
                new PlanParser(),
                plugin.getLogger()
        );
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player p)) {
            sender.sendMessage("Players only.");
            return true;
        }
        if (!p.hasPermission("aibuild.use")) {
            sendError(p, "No permission.");
            return true;
        }
        if (args.length == 0) {
            p.sendMessage(ChatColor.YELLOW + "Usage: /aibuild <description|undo>");
            return true;
        }

        // /aibuild undo
        if (args.length == 1 && args[0].equalsIgnoreCase("undo")) {
            BlockPlacer.undoLast(
                    plugin,
                    p,
                    history,
                    config.getPlacePerTickBase()
            );
            return true;
        }

        // cooldown
        int cooldownSec = config.getCooldownSeconds();
        long lastAt = history.getLastBuildAtMs(p.getUniqueId());
        long now = System.currentTimeMillis();
        long waitMs = (cooldownSec * 1000L) - (now - lastAt);
        if (waitMs > 0) {
            long s = (waitMs + 999) / 1000;
            sendError(p, "Cooldown: wait " + s + "s");
            return true;
        }

        String userPrompt = String.join(" ", args);

        // origin: in front of player
        int forwardOffset = config.getForwardOffset();
        Location base = p.getLocation().getBlock().getLocation();
        BlockFace facing = yawToCardinal(p.getLocation().getYaw());
        Location origin = base.clone().add(
                facing.getModX() * forwardOffset,
                0,
                facing.getModZ() * forwardOffset
        );

        orchestrator.startBuild(p, userPrompt, origin, facing);
        return true;
    }

    private BlockFace yawToCardinal(float yaw) {
        float rot = (yaw % 360 + 360) % 360;
        if (rot >= 315 || rot < 45) return BlockFace.SOUTH;
        if (rot < 135) return BlockFace.WEST;
        if (rot < 225) return BlockFace.NORTH;
        return BlockFace.EAST;
    }

    private void sendError(Player player, String message) {
        player.sendMessage(ChatColor.DARK_RED + "[AIBuild] " + ChatColor.RED + message);
    }
}
