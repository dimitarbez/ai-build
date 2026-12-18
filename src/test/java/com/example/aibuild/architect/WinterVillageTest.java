package com.example.aibuild.architect;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class WinterVillageTest {
    private static Design parse(String s){return Design.parse(s,null,null,null);}
    @Test void seasonalPromptUsesASeparateFamilyAndDefaultsToGrandScale(){
        for(String s:List.of("big Xmas tree with a market","large Christmas market","grand winter village")){
            var d=parse(s);
            assertEquals(Design.Kind.WINTER_VILLAGE,d.kind());
            assertEquals(101,d.width());
            assertEquals(101,d.depth());
            assertEquals(48,d.height());
        }
        assertThrows(IllegalArgumentException.class,()->parse("Christmas village 52x53x25"));
        assertThrows(IllegalArgumentException.class,()->parse("Christmas village 101x101x49"));
    }
    @Test void allSizesStayInsideThePlanAndDoNotFillTheEntireSite(){
        for(String size:List.of("53x53x25","54x74x31","101x101x48")){
            var d=parse("Christmas village "+size);
            var cells=Blueprint.compile(d).cells();
            assertEquals(cells,Blueprint.compile(d).cells());
            assertEquals(d.height()-1,cells.get(cells.size()-1).y());
            assertTrue(cells.size()<d.width()*d.depth()*d.height()/8);
            assertTrue(cells.stream().allMatch(c->c.x()>=0&&c.x()<d.width()&&c.y()>=0&&c.y()<d.height()&&c.z()>=0&&c.z()<d.depth()));
        }
    }
    @Test void atGrandScaleTheVillageHasLightsOrnamentsAndWinterBuildings(){
        var cells=Blueprint.compile(parse("Christmas village 101x101x48")).cells();
        assertTrue(cells.stream().anyMatch(c->c.y()==47&&c.data().contains("gold")));
        assertTrue(cells.stream().anyMatch(c->c.y()>25&&c.data().startsWith("spruce_leaves")));
        for(String motif:List.of("lantern","snow_block","packed_ice","red_wool","white_wool"))
            assertTrue(cells.stream().anyMatch(c->c.data().startsWith(motif)),motif);
    }
    @Test void snowyBaseKeepsPathsAndRinkAndAddsFestiveDetails(){
        var design=parse("Christmas village 101x101x48");
        var plan=Blueprint.compile(design);
        assertEquals(101*101,plan.cells().stream().filter(c->c.y()==0).count());
        assertTrue(plan.cells().stream().filter(c->c.y()==0&&c.data().equals("snow_block")).count()>7_000);
        assertEquals("polished_andesite",plan.at(50,0,0));
        assertEquals("blue_ice",plan.at(50,0,88));
        assertEquals("red_wool",plan.at(42,5,5));
        assertTrue(plan.cells().stream().anyMatch(c->c.data().startsWith("carved_pumpkin")));
        assertTrue(plan.cells().stream().anyMatch(c->c.data().contains("candles=2,lit=true")));
        assertTrue(plan.cells().stream().anyMatch(c->c.data().equals("cake")));
    }
}
