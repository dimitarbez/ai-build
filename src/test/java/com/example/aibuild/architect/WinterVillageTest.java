package com.example.aibuild.architect;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class WinterVillageTest {
    private static Design parse(String s){return Design.parse(s,null,null,null);}
    @Test void seasonalPromptUsesASeparateFamilyAndDefaultsToSeventyBySeventy(){
        for(String s:List.of("big Xmas tree with a market","large Christmas market","grand winter village")){
            var d=parse(s);
            assertEquals(Design.Kind.WINTER_VILLAGE,d.kind());
            assertEquals(70,d.width());
            assertEquals(70,d.depth());
            assertEquals(48,d.height());
        }
        assertThrows(IllegalArgumentException.class,()->parse("Christmas village 52x53x25"));
        assertThrows(IllegalArgumentException.class,()->parse("Christmas village 101x101x49"));
    }
    @Test void allSizesStayInsideThePlanAndDoNotFillTheEntireSite(){
        for(String size:List.of("53x53x25","54x74x31","70x70x48","70x101x25","84x70x48","101x101x48")){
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
    @Test void grandMarketPairsAllSixteenOriginalStallsAroundTwoShortWalks(){
        var p=Blueprint.compile(parse("Christmas village 101x101x48"));
        int[] rows={31,39,61,69};int[] faces={1,-1,1,-1};
        for(int row=0;row<4;row++)for(int i=0;i<4;i++){
            int x=rows[row],z=10+6*i,f=faces[row];
            assertEquals("snow_block",p.at(x,5,z));
            assertEquals("lantern[hanging=true]",p.at(x+3*f,3,z));
            assertEquals("spruce_leaves[persistent=true]",p.at(x+2*f,5,z-1));
            assertEquals("orange_stained_glass",p.at(x-2*f,3,z));
            assertEquals("glowstone",p.at(x+4*f,0,z));
        }
        // The 45-wide arrangement replaces the former 65-wide spread.
        assertEquals("air",p.at(21,5,11));
        assertEquals("cake",p.at(33,2,9));
        for(int lane:List.of(35,65))for(int z=7;z<=32;z++)for(int y=1;y<=2;y++)
            assertEquals("air",p.at(lane,y,z));
        for(int x=48;x<=52;x++)for(int z=10;z<=30;z++)for(int y=1;y<=2;y++)
            assertEquals("air",p.at(x,y,z));
        assertEquals("smooth_sandstone",p.at(46,4,13));
        assertEquals("lantern[hanging=true]",p.at(50,4,17));
        assertEquals("honeycomb_block",p.at(33,6,10));
        String[] stock={"cake[bites=2]","lime_candle[candles=3,lit=true]","azalea","amethyst_cluster[facing=up]",
            "carved_pumpkin[facing=north]","honey_block","bookshelf","end_rod[facing=up]"};
        for(int row=0;row<4;row++)for(int i=0;i<4;i++)
            assertEquals(stock[(row*4+i)%8],p.at(rows[row]-faces[row],2,11+6*i));
    }
    @Test void fullSeventyBlockVillageRetainsEveryDistrictAndClearWays() {
        var p=Blueprint.compile(parse("Christmas village 70x70x48"));
        assertEquals(70*70,p.cells().stream().filter(c->c.y()==0).count());
        assertEquals("gold_block",p.at(35,47,38));
        assertEquals("blue_ice",p.at(35,0,57));
        assertEquals("smooth_sandstone",p.at(31,4,13));
        assertEquals("lantern[hanging=true]",p.at(35,4,17));
        int[] rows={16,24,46,54};
        String[] stock={"cake[bites=2]","lime_candle[candles=3,lit=true]","azalea","amethyst_cluster[facing=up]",
            "carved_pumpkin[facing=north]","honey_block","bookshelf","end_rod[facing=up]"};
        for(int i=0;i<rows.length;i++)for(int j=0;j<4;j++){
            int x=rows[i],z=10+6*j,f=i%2==0?1:-1;
            assertEquals("snow_block",p.at(x,5,z));
            assertEquals("lantern[hanging=true]",p.at(x+3*f,3,z));
            assertEquals(stock[(i*4+j)%8],p.at(x-f,2,z+1));
        }
        for(int x:List.of(8,62))for(int z:List.of(39,49,59)){
            int f=x<35?1:-1;
            assertEquals("glowstone",p.at(x,0,z));
            assertEquals("glowstone",p.at(x,3,z));
            assertEquals("crafting_table",p.at(x-2*f,1,z+1));
            assertEquals("spruce_planks",p.at(x+5*f,0,z));
            for(int y=1;y<=2;y++)assertEquals("air",p.at(x+5*f,y,z));
        }
        for(int x:List.of(20,50))for(int z=7;z<=32;z++)for(int y=1;y<=2;y++)
            assertEquals("air",p.at(x,y,z));
        for(int x:List.of(14,56))for(int z=32;z<=59;z++){
            assertEquals("polished_andesite",p.at(x,0,z));
            for(int y=1;y<=2;y++)assertEquals("air",p.at(x,y,z));
        }
    }
    @Test void compactMarketKeepsFourStockedBoothsAndClearApproaches(){
        var p=Blueprint.compile(parse("Christmas village 53x53x25"));
        for(int i=0;i<2;i++)for(int z:List.of(10,16)){
            int x=i==0?14:38,f=i==0?1:-1;
            assertEquals("snow_block",p.at(x,5,z));
            assertEquals("orange_stained_glass",p.at(x-2*f,3,z));
            assertEquals("air",p.at(x+4*f,2,z));
        }
    }
}
