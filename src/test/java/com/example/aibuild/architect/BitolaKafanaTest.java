package com.example.aibuild.architect;

import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BitolaKafanaTest {
    private final Design design=Design.parse("kafana",null,null,null);
    private final Blueprint b=Blueprint.compile(design);
    @Test void matchesLocalAliasesAndHelp(){
        for(String s:List.of("Macedonian tavern","kafeana","кафана","македонска кафеана","large kafana","kafana 28x24x12"))
            assertEquals(design,Design.parse(s,null,null,null));
        assertEquals("Bitola kafana 28×24×12",design.label());
        assertThrows(IllegalArgumentException.class,()->Design.parse("kafana 25x24x12",null,null,null));
        assertNull(Design.family("mykafana"));
        assertTrue(BuildHelp.page("presets",false,false,false).stream().anyMatch(h->h.example().equals("/aibuild kafana")));
        assertEquals(design,BriefPlanner.decode("a traditional inn","{\"family\":\"KAFANA\",\"style\":\"MEDIEVAL\",\"garden\":false}"));
    }
    @Test void boundedDecoratedAndRepeatable(){
        assertEquals(b.cells(),Blueprint.compile(design).cells());
        assertTrue(b.cells().stream().allMatch(c->c.x()>=0&&c.x()<28&&c.z()>=0&&c.z()<24&&c.y()>=0&&c.y()<12));
        assertTrue(b.cells().stream().map(p->p.data().split("\\[")[0]).distinct().count()>=40);
        for(int x=0;x<28;x++)for(int z=0;z<24;z++)assertNotEquals("air",b.at(x,0,z));
        assertEquals("brick_wall",b.at(18,11,20));
        assertEquals("jukebox",b.at(6,1,20));assertEquals("note_block",b.at(5,1,20));
        assertEquals("cauldron",b.at(3,1,2));assertEquals("smoker[facing=north]",b.at(18,1,20));
        assertEquals("crafting_table",b.at(19,1,20));assertTrue(b.at(17,1,20).startsWith("furnace"));
        assertTrue(b.at(16,1,15).startsWith("barrel"));assertEquals("flower_pot",b.at(20,2,16));
        assertTrue(b.at(11,5,15).startsWith("stripped_birch_log"));
    }
    @Test void doorsHaveTwoHalvesAndPublicAislesReachEverySpace(){
        for(int[] q:new int[][]{{11,9},{12,9},{21,19}}){
            assertTrue(b.at(q[0],1,q[1]).contains("half=lower"));assertTrue(b.at(q[0],2,q[1]).contains("half=upper"));
        }
        // Treat openable doors as passable, but never walk through tables, benches, fences or walls.
        var seen=new HashSet<Integer>();var todo=new ArrayDeque<Integer>();todo.add(11);
        while(!todo.isEmpty()){
            int key=todo.remove(),x=key%28,z=key/28;if(!seen.add(key))continue;
            for(int[] delta:new int[][]{{-1,0},{1,0},{0,-1},{0,1}}){
                int X=x+delta[0],Z=z+delta[1];if(X<0||X>=28||Z<0||Z>=24)continue;
                String lo=b.at(X,1,Z),hi=b.at(X,2,Z);
                if((lo.equals("air")&&hi.equals("air"))||(lo.startsWith("spruce_door")&&hi.startsWith("spruce_door")))todo.add(Z*28+X);
            }
        }
        for(int[] q:new int[][]{{11,8},{12,10},{8,12},{8,16},{8,19},{6,19},{15,16},{18,19},{21,19},{23,12},{22,4},{4,2}})
            assertTrue(seen.contains(q[0]+28*q[1]),"Blocked route "+Arrays.toString(q));
    }
}
