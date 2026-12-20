package com.example.aibuild.architect;

import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class SeasideVillaTest {
    private static final Design SITE=Design.parse("seaside villa",null,null,null);
    private static final Blueprint B=Blueprint.compile(SITE);
    @Test void distinctLocalFamilyAndAliasWithExactDimensions(){
        assertEquals(Design.Kind.SEASIDE_VILLA,SITE.kind());
        assertEquals("Ligurian seaside villa 20×20×14",SITE.label());
        for(String name:List.of("coastal villa","Italian villa 20x20","Ligurian villa 20 × 20","Casa del Limone 20x20x14","a cozy seaside vacation home"))
            assertEquals(SITE,Design.parse(name,null,null,null));
        for(String wrong:List.of("seaside villa 21x20x14","seaside villa 20x20x15","seaside villa 20x20x0","seaside villa 20x20 and 20x20"))
            assertThrows(IllegalArgumentException.class,()->Design.parse(wrong,null,null,null));
        assertEquals(Design.Kind.COTTAGE,Design.parse("Tuscan house",null,null,null).kind());
        assertTrue(BuildHelp.page("presets",false,false,false).stream().anyMatch(h->h.example().equals("/aibuild seaside villa")));
    }
    @Test void deterministicPlotIncludingAllLandscapingAndFacings(){
        var cells=B.cells();
        assertEquals(cells,Blueprint.compile(SITE).cells());
        for(int x=0;x<20;x++)for(int z=0;z<20;z++)assertNotEquals("air",B.at(x,0,z));
        assertEquals(13,cells.get(cells.size()-1).y());
        assertTrue(cells.stream().allMatch(v->v.x()>=0&&v.x()<20&&v.z()>=0&&v.z()<20&&v.y()>=0&&v.y()<14));
        assertTrue(cells.stream().map(v->v.data().split("\\[",2)[0]).distinct().count()>=55);
        for(var c:cells){
            String name=c.data().split("\\[",2)[0].toUpperCase(Locale.ROOT);
            assertFalse(Set.of("GRASS_BLOCK","AZALEA","FLOWERING_AZALEA","WATER","WATER_CAULDRON").contains(name),"No dirtifying turf, guarded saplings or non-item fluids");
            assertTrue(org.bukkit.Material.valueOf(name).isItem(),"The placement event needs a real item: "+name);
        }
        for(String face:List.of("north","east","south","west"))
            assertTrue(cells.stream().anyMatch(v->v.data().startsWith("warped_trapdoor")&&v.data().contains("facing="+face)));
    }
    private record Tile(int x,int z){}
    private static boolean traversable(String b){return b.equals("air")||b.contains("_carpet")||b.contains("_door[");}
    /** Two blocks of clearance plus support; operable doors can be opened by the player. */
    private static Set<Tile> reachable(int x,int feet,int z){
        var seen=new HashSet<Tile>();var q=new ArrayDeque<Tile>();q.add(new Tile(x,z));
        while(!q.isEmpty()){
            var t=q.remove();if(t.x<0||t.z<0||t.x>=20||t.z>=20||seen.contains(t))continue;
            if(!traversable(B.at(t.x,feet,t.z))||!traversable(B.at(t.x,feet+1,t.z))||B.at(t.x,feet-1,t.z).equals("air"))continue;
            seen.add(t);
            q.add(new Tile(t.x+1,t.z));q.add(new Tile(t.x-1,t.z));q.add(new Tile(t.x,t.z+1));q.add(new Tile(t.x,t.z-1));
        }return seen;
    }
    @Test void walkFromSeaGateToTerraceKitchenStairBedroomAndBalcony(){
        var ground=reachable(8,1,0);
        for(Tile t:List.of(new Tile(11,4),new Tile(13,4),new Tile(9,8),new Tile(6,6),new Tile(6,12),new Tile(5,15),new Tile(13,9)))
            assertTrue(ground.contains(t),"Ground route to "+t);
        for(int x:new int[]{12,13})for(int i=0;i<5;i++){
            assertEquals("spruce_stairs[facing=south]",B.at(x,1+i,10+i));
            assertEquals("air",B.at(x,2+i,10+i));assertEquals("air",B.at(x,3+i,10+i));
        }
        var upper=reachable(13,6,15);
        for(Tile t:List.of(new Tile(10,12),new Tile(8,12),new Tile(6,14),new Tile(6,8),new Tile(6,6)))
            assertTrue(upper.contains(t),"Upper route to "+t);
    }
    @Test void houseHasFunctionalPairedFixturesAndCourtyardScenes(){
        for(int x:new int[]{5,6}){assertEquals("white_bed[part=head,facing=south]",B.at(x,6,16));assertEquals("white_bed[part=foot,facing=south]",B.at(x,6,15));}
        assertEquals("smoker[facing=north]",B.at(5,1,16));assertEquals("cauldron",B.at(6,1,16));
        assertEquals("crafting_table",B.at(7,1,16));assertEquals("light_blue_stained_glass",B.at(3,1,3));
        assertTrue(B.at(9,1,8).startsWith("spruce_door"));assertEquals(B.at(9,1,8).replace("lower","upper"),B.at(9,2,8));
        for(var lamp:B.cells().stream().filter(v->v.data().equals("lantern[hanging=true]")).toList()){
            String bracket=B.at(lamp.x(),lamp.y()+1,lamp.z());
            assertTrue(bracket.startsWith("stripped_spruce_log")||bracket.equals("smooth_sandstone"),"Solid overhead support at "+lamp);
        }
        assertEquals("white_candle[candles=2,lit=true]",B.at(15,2,4));assertEquals("lantern[hanging=true]",B.at(14,4,2));
    }
}
