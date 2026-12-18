package com.example.aibuild.architect;

import org.bukkit.Material;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PlacementPolicyTest {
    @Test void requiresExplicitCommandPrefix() {
        assertTrue(PlacementPolicy.isReplacement("REPLACE small fort"));
        assertTrue(PlacementPolicy.isReplacement("replace"));
        assertFalse(PlacementPolicy.isReplacement("a small fort to replace a wall"));
        assertFalse(PlacementPolicy.isReplacement("replacement fort"));
    }
    @Test void defaultNeverOverwrites() {
        assertTrue(PlacementPolicy.canPlace(Material.AIR,false));
        assertFalse(PlacementPolicy.canPlace(Material.GRASS_BLOCK,false));
        assertFalse(PlacementPolicy.canPlace(Material.STONE,false));
    }
    @Test void explicitModePermitsConstructionBlocksButNotWorldBoundaries() {
        for (var terrain : new Material[]{Material.GRASS_BLOCK,Material.DIRT,Material.STONE,Material.SAND,Material.CAVE_AIR,Material.ACACIA_PLANKS,Material.STONE_BRICKS})
            assertTrue(PlacementPolicy.canPlace(terrain,true),terrain.name());
        for (var preserved : new Material[]{Material.BEDROCK,Material.WATER,Material.LAVA,Material.END_PORTAL_FRAME})
            assertFalse(PlacementPolicy.canPlace(preserved,true),preserved.name());
    }
    @Test void clearsGapsWithoutChangingBlueprintCellsOrGoingOutsideVolume() {
        var d=Design.parse("desert cottage 17x15x12",null,null,null);
        var blueprint=Blueprint.compile(d).cells();
        var all=PlacementPolicy.volume(d,blueprint);
        assertEquals(17*15*12,all.size());
        assertEquals(all.size()-blueprint.size(),all.stream().filter(c->c.data().equals("air")).count());
        assertTrue(all.containsAll(blueprint));
        assertEquals(11,all.get(all.size()-1).y());
    }
    @Test void allowsWiderReplacementButRefusesLargeBulkClears(){
        var d=Design.parse("fort 41x41x24",null,null,null);
        assertEquals(41*41*24,PlacementPolicy.volume(d,Blueprint.compile(d).cells()).size());
        var big=Design.parse("fort 101x101x48",null,null,null);
        assertThrows(IllegalArgumentException.class,()->PlacementPolicy.volume(big,Blueprint.compile(big).cells()));
    }
}
