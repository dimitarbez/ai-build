package com.example.aibuild.architect;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
class ArchitectTest {
    Design parse(String s){return Design.parse(s,null,null,null);}
    @Test void naturalBriefAndSize(){var d=parse("build a small alpine fort 21 x 19 x 12 with a garden");assertEquals(Design.Kind.FORT,d.kind());assertEquals(Design.Style.ALPINE,d.style());assertEquals(19,d.depth());assertTrue(d.garden());}
    @Test void rejectBadDimensionsAndUnknowns(){for(String s:List.of("ship","fort 21x19","fort 102x80x12","fort -21x19x12","fort 0x19x12","fort 21.5x19x12","fort 21x19x12x13","tower 11x11x10","cottage 9x9x7")) assertThrows(IllegalArgumentException.class,()->parse(s),s);}
    @Test void allLimitsAndPalettes(){for(var k:List.of(Design.Kind.FORT,Design.Kind.COTTAGE,Design.Kind.WATCHTOWER))for(var t:Design.Style.values())for(boolean big:new boolean[]{false,true})for(boolean g:new boolean[]{false,true}){
        int width=k==Design.Kind.FORT?(big?31:17):k==Design.Kind.WATCHTOWER?(big?17:9):(big?31:9);
        int h=k==Design.Kind.FORT?(big?24:10):k==Design.Kind.COTTAGE?(big?18:8):(big?24:11);
        var d=new Design(k,t,width,width,h,g);var cells=Blueprint.compile(d).cells();
        assertTrue(cells.size()<14000);var positions=new HashSet<String>();int last=-1;Set<String> materials=new HashSet<>();
        for(var c:cells){assertTrue(c.y()>=last);last=c.y();assertTrue(c.x()>=0&&c.x()<width&&c.z()>=0&&c.z()<width&&c.y()<h); assertTrue(positions.add(c.x()+","+c.y()+","+c.z()));materials.add(c.data());}
        assertEquals(h-1,last);assertTrue(materials.size()>=5);assertEquals(cells,Blueprint.compile(d).cells());
    }}
    @Test void fortIsMoreThanWalls(){var b=Blueprint.compile(parse("small medieval fort with garden 21x19x12"));
        for(int z=0;z<8;z++)for(int y:new int[]{1,2})assertEquals("air",b.at(10,y,z),"unobstructed gate & path");
        for(int x:new int[]{0,20})for(int z:new int[]{0,18})assertTrue(b.at(x,11,z).contains("chiseled"));
        assertTrue(b.at(1,9,1).contains("ladder"));assertEquals("hay_block",b.at(16,2,11));assertTrue(b.cells().stream().anyMatch(c->c.data().contains("wool")));assertTrue(b.cells().stream().anyMatch(c->c.data().contains("torch")));
    }
    @Test void cottageHasRoofWorkroomAndClearDoor(){var b=Blueprint.compile(parse("desert cottage 13x11x10"));
        assertEquals("air",b.at(6,1,1));assertEquals("air",b.at(6,2,1));assertEquals("crafting_table",b.at(2,1,8));
        assertTrue(b.cells().stream().anyMatch(c->c.data().equals("glass")));assertTrue(b.cells().stream().anyMatch(c->c.data().startsWith("acacia_stairs")));assertTrue(b.at(10,9,8).contains("slab"));
    }
    @Test void towerHasFloorAndAccess(){var b=Blueprint.compile(parse("watchtower 11x11x15"));assertTrue(b.at(3,9,2).contains("ladder"));assertEquals("spruce_planks",b.at(5,9,5));assertTrue(b.at(5,10,8).contains("lantern"));}
    @Test void modelDataCannotInjectBlocksOrOverrideSize(){var d=BriefPlanner.decode("small alpine fort 21x19x12","{\"family\":\"COTTAGE\",\"style\":\"DESERT\",\"garden\":true}");assertEquals(Design.Kind.FORT,d.kind());assertEquals(Design.Style.ALPINE,d.style());assertEquals(21,d.width());
        for(String json:List.of("{\"family\":\"SPACESHIP\",\"style\":\"MEDIEVAL\",\"garden\":false}","{\"family\":\"UNSUPPORTED\",\"style\":\"MEDIEVAL\",\"garden\":false}","{\"family\":\"FORT\",\"style\":\"MEDIEVAL\",\"garden\":true,\"blocks\":[]}"))assertThrows(IllegalArgumentException.class,()->BriefPlanner.decode("draw something",json));
    }
    @Test void tuscanCottageHasDistinctInteriorAndOpenEntrance(){
        var d=parse("Tuscan house 17x15x12 with a garden");
        assertEquals(Design.Style.TUSCAN,d.style());
        var b=Blueprint.compile(d);
        assertEquals("air",b.at(8,1,1));
        assertEquals("red_carpet",b.at(8,1,2));
        assertEquals("crafting_table",b.at(2,1,12));
        assertEquals("white_wool",b.at(13,1,12));
        assertEquals("red_wool",b.at(13,1,11));
        assertEquals("lantern[hanging=true]",b.at(8,6,3));
        assertTrue(b.cells().stream().anyMatch(c->c.data().startsWith("brick_stairs")));
        assertTrue(b.cells().stream().anyMatch(c->c.data().contains("pressure_plate")));
    }
    @Test void fullSizeBlueprintsRespectBoundsAndWorkBudget(){
        for(String prompt:List.of("alpine fort 101x101x48","Tuscan house 101x101x48","watchtower 33x33x48")){
            var design=parse(prompt);
            var cells=Blueprint.compile(design).cells();
            assertTrue(cells.size()>14000 || design.kind()==Design.Kind.WATCHTOWER);
            assertTrue(cells.size()<=60000);
            assertEquals(47,cells.get(cells.size()-1).y());
            assertTrue(cells.stream().allMatch(c->c.x()>=0 && c.x()<design.width() && c.z()>=0 && c.z()<design.depth()));
        }
        for(String invalid:List.of("fort 102x101x48","house 101x101x49","watchtower 34x33x48"))
            assertThrows(IllegalArgumentException.class,()->parse(invalid));
    }
}
