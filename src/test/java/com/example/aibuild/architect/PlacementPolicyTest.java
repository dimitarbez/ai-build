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
    @Test void grandVillageReplacesGroundAndWalkingSpaceWithoutClearingEntireBox(){
        var d=Design.parse("Christmas village 101x101x48",null,null,null);
        var blueprint=Blueprint.compile(d).cells();
        var footprint=PlacementPolicy.winterFootprint(d,blueprint);
        assertTrue(footprint.size()<45_000, "enhanced showcase keeps a bounded sparse footprint");
        assertTrue(footprint.containsAll(blueprint));
        int entrance=d.width()/2;
        assertTrue(footprint.contains(new Blueprint.Cell(entrance,0,0,"polished_andesite")));
        assertTrue(footprint.contains(new Blueprint.Cell(entrance,1,0,"air")));
        assertTrue(footprint.contains(new Blueprint.Cell(entrance,2,0,"air")));
        assertFalse(footprint.stream().anyMatch(c->c.x()==entrance&&c.z()==0&&c.y()>2));
        assertTrue(footprint.stream().anyMatch(c->c.y()==47&&c.data().equals("gold_block")));
        for(int j=1;j<footprint.size();j++)assertTrue(footprint.get(j-1).y()<=footprint.get(j).y());
    }
}
