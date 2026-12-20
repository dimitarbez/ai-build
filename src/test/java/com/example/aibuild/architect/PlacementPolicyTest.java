package com.example.aibuild.architect;

import org.bukkit.Material;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PlacementPolicyTest {
    @Test void placementVerdictsNeverAcceptVetoesOrCallbackMutations() {
        var accept=PlacementPolicy.PlacementVerdict.ACCEPT;
        var cancelled=PlacementPolicy.PlacementVerdict.CANCELLED;
        var denied=PlacementPolicy.PlacementVerdict.BUILD_DENIED;
        var changed=PlacementPolicy.PlacementVerdict.BLOCK_CHANGED;
        assertEquals(accept,PlacementPolicy.PlacementVerdict.from(false,true,true));
        assertEquals(cancelled,PlacementPolicy.PlacementVerdict.from(true,true,true));
        assertEquals(cancelled,PlacementPolicy.PlacementVerdict.from(true,false,false));
        assertEquals(denied,PlacementPolicy.PlacementVerdict.from(false,false,true));
        assertEquals(denied,PlacementPolicy.PlacementVerdict.from(false,false,false));
        assertEquals(changed,PlacementPolicy.PlacementVerdict.from(false,true,false));
    }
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
    @Test void explicitModePermitsAllInBoundsTypes() {
        for (var terrain : new Material[]{Material.GRASS_BLOCK,Material.DIRT,Material.STONE,Material.SAND,Material.CAVE_AIR,Material.ACACIA_PLANKS,Material.STONE_BRICKS})
            assertTrue(PlacementPolicy.canPlace(terrain,true),terrain.name());
        for (var preserved : new Material[]{Material.BEDROCK,Material.BARRIER,Material.END_GATEWAY,Material.END_PORTAL_FRAME})
            assertTrue(PlacementPolicy.canPlace(preserved,true),preserved.name());
    }
    @Test void fluidsRequireExplicitReplacementAndDoNotDisableBoundaryProtection() {
        for (var fluid : new Material[]{Material.WATER, Material.LAVA, Material.BUBBLE_COLUMN}) {
            assertFalse(PlacementPolicy.canPlace(fluid,false));
            assertTrue(PlacementPolicy.canPlace(fluid,true));
        }
    }
    @Test void marksWaterLavaAndWaterloggedBlocksForThePreview() {
        var water = state(Material.WATER, false);
        var lava = state(Material.LAVA, false);
        var dry = state(Material.OAK_STAIRS, false);
        var wet = state(Material.OAK_STAIRS, true);
        assertEquals(PlacementPolicy.Fluid.WATER, PlacementPolicy.fluid(water));
        assertEquals(PlacementPolicy.Fluid.LAVA, PlacementPolicy.fluid(lava));
        assertEquals(PlacementPolicy.Fluid.WATERLOGGED, PlacementPolicy.fluid(wet));
        assertNull(PlacementPolicy.fluid(dry));
    }
    private static org.bukkit.block.data.BlockData state(Material material, boolean wet) {
        return (org.bukkit.block.data.BlockData) java.lang.reflect.Proxy.newProxyInstance(
            PlacementPolicyTest.class.getClassLoader(), new Class<?>[]{org.bukkit.block.data.Waterlogged.class},
            (obj, method, args) -> switch (method.getName()) {
                case "getMaterial" -> material;
                case "isWaterlogged" -> wet;
                case "equals" -> obj == args[0];
                case "toString" -> material.name();
                default -> throw new UnsupportedOperationException(method.getName());
            });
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
    @Test void largeReplacementChecksTheEntireBoxInBottomUpOrder() {
        var d=Design.parse("Christmas village 100x100x48",null,null,null);
        var blueprint=Blueprint.compile(d).cells();
        var volume=PlacementPolicy.volume(d,blueprint);
        assertEquals(480_000,volume.size());
        assertEquals(new Blueprint.Cell(0,0,0,blueprint.get(0).data()),volume.get(0));
        assertEquals(new Blueprint.Cell(50,3,0,"air"),volume.get(30_050));
        assertEquals(new Blueprint.Cell(99,47,99,"air"),volume.get(volume.size()-1));
        for(var c:blueprint)assertEquals(c,volume.get((c.y()*100+c.z())*100+c.x()));
        assertThrows(IllegalArgumentException.class,()->PlacementPolicy.volume(101,101,50,java.util.List.of()));
    }
}
