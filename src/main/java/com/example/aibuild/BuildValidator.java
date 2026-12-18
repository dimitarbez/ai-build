package com.example.aibuild;

import com.example.aibuild.exception.BuildValidationException;
import com.example.aibuild.model.BuildPlan;
import com.example.aibuild.model.BlockSpec;
import org.bukkit.Material;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Validates building plans for safety and correctness
 */
public class BuildValidator {
    private static final int MAX_DIMENSION = 80;
    private static final Set<String> DIRECTIONAL_KEYS = Set.of("facing");
    private static final Set<String> STAIRS_KEYS = Set.of("facing", "half", "shape", "waterlogged");
    private static final Set<String> SLAB_KEYS = Set.of("type", "waterlogged");
    private static final Set<String> FENCE_GATE_KEYS = Set.of("facing", "open", "in_wall", "powered");
    private static final Set<String> BANNER_KEYS = Set.of("rotation");
    private static final Set<String> LIGHT_KEYS = Set.of("waterlogged", "hanging");

    /**
     * Validate a build plan
     * @param plan The build plan to validate
     * @throws BuildValidationException if validation fails
     */
    public static void validate(BuildPlan plan) throws BuildValidationException {
        validate(plan, null);
    }

    /**
     * Validate a build plan and optionally enforce allowed materials.
     * Also performs deterministic dedupe by coordinate, preferring higher layer blocks.
     */
    public static void validate(BuildPlan plan, Set<Material> allowedMaterials) throws BuildValidationException {
        if (plan.size == null) {
            throw new BuildValidationException("Missing size");
        }
        if (plan.blocks == null) {
            throw new BuildValidationException("Missing blocks");
        }

        int sx = plan.size.x;
        int sy = plan.size.y;
        int sz = plan.size.z;

        if (sx <= 0 || sy <= 0 || sz <= 0) {
            throw new BuildValidationException("Invalid size: dimensions must be positive");
        }
        if (sx > MAX_DIMENSION || sy > MAX_DIMENSION || sz > MAX_DIMENSION) {
            throw new BuildValidationException("Size too large: maximum " + MAX_DIMENSION + " blocks per dimension");
        }

        Map<String, BlockSpec> deduped = new LinkedHashMap<>(plan.blocks.size() * 2);

        for (var b : plan.blocks) {
            if (b == null) {
                throw new BuildValidationException("Null block entry found");
            }
            if (b.dx < 0 || b.dx >= sx) {
                throw new BuildValidationException(String.format(
                    "Block X coordinate %d out of bounds [0, %d)", b.dx, sx));
            }
            if (b.dy < 0 || b.dy >= sy) {
                throw new BuildValidationException(String.format(
                    "Block Y coordinate %d out of bounds [0, %d)", b.dy, sy));
            }
            if (b.dz < 0 || b.dz >= sz) {
                throw new BuildValidationException(String.format(
                    "Block Z coordinate %d out of bounds [0, %d)", b.dz, sz));
            }

            Material material = parseMaterial(b.material);
            if (allowedMaterials != null && !allowedMaterials.contains(material)) {
                throw new BuildValidationException("Disallowed material in plan: " + material.name());
            }
            validateBlockDataForMaterial(material, b.blockData);

            String coordKey = key(b.dx, b.dy, b.dz);
            BlockSpec existing = deduped.get(coordKey);
            if (existing == null) {
                deduped.put(coordKey, b);
                continue;
            }

            int existingLayer = layer(existing);
            int candidateLayer = layer(b);
            if (candidateLayer >= existingLayer) {
                deduped.put(coordKey, b);
            }
        }

        plan.blocks = new ArrayList<>(deduped.values());

        // Check: at least one foundation block must exist
        boolean hasFoundation = false;
        for (BlockSpec b : plan.blocks) {
            if (b.dy == 0) {
                hasFoundation = true;
                break;
            }
        }
        if (!hasFoundation) {
            throw new BuildValidationException("No foundation: structure must have at least one block at ground level (dy=0)");
        }

        // Allow architectural features like overhangs, balconies, archways
        // Don't validate floating blocks - AI can create complex structures
    }

    private static String key(int x, int y, int z) {
        return x + "," + y + "," + z;
    }

    private static int layer(BlockSpec spec) {
        return spec.layer != null ? spec.layer : 0;
    }

    private static Material parseMaterial(String materialName) throws BuildValidationException {
        if (materialName == null || materialName.isBlank()) {
            throw new BuildValidationException("Missing material in block entry");
        }
        try {
            return Material.valueOf(materialName.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new BuildValidationException("Invalid material: " + materialName);
        }
    }

    private static void validateBlockDataForMaterial(Material material, String blockData) throws BuildValidationException {
        if (blockData == null || blockData.isBlank()) {
            return;
        }
        String trimmed = blockData.trim();
        if (!trimmed.startsWith("[") || !trimmed.endsWith("]")) {
            throw new BuildValidationException("Invalid block state format for " + material.name() + ": " + blockData);
        }

        String inner = trimmed.substring(1, trimmed.length() - 1).trim();
        if (inner.isEmpty()) {
            return;
        }

        Set<String> allowedKeys = allowedStateKeys(material);
        String[] parts = inner.split(",");
        for (String part : parts) {
            String p = part.trim();
            int eq = p.indexOf('=');
            if (eq <= 0 || eq >= p.length() - 1) {
                throw new BuildValidationException("Malformed block state entry for " + material.name() + ": " + p);
            }
            String key = p.substring(0, eq).trim().toLowerCase(Locale.ROOT);
            if (!allowedKeys.contains(key)) {
                throw new BuildValidationException("Illegal state key '" + key + "' for material " + material.name());
            }
        }
    }

    private static Set<String> allowedStateKeys(Material material) {
        String name = material.name();
        if (name.endsWith("_STAIRS")) return STAIRS_KEYS;
        if (name.endsWith("_SLAB")) return SLAB_KEYS;
        if (name.endsWith("_FENCE_GATE")) return FENCE_GATE_KEYS;
        if (name.endsWith("_BANNER")) return BANNER_KEYS;
        if (name.equals("LANTERN") || name.equals("SOUL_LANTERN")) return LIGHT_KEYS;
        if (name.endsWith("_DOOR") || name.endsWith("_TRAPDOOR")) return Set.of("facing", "half", "open", "powered");
        if (name.endsWith("_LOG") || name.endsWith("_WOOD")) return Set.of("axis");
        if (name.endsWith("_FENCE")) return Set.of("north", "south", "east", "west", "waterlogged");
        if (name.equals("TORCH") || name.equals("SOUL_TORCH")) return Set.of();
        return DIRECTIONAL_KEYS;
    }
}
