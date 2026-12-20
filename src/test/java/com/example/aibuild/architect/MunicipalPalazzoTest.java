package com.example.aibuild.architect;

import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MunicipalPalazzoTest {
    private final Blueprint b=Blueprint.compile(Design.parse("municipality",null,null,null));
    private record P(int x,int y,int z){}
    @Test void aliasesAndMeasuredDesign(){
        for(String s:List.of("municipality","city hall","town hall","municipal building","palazzo civico","grand municipal hall 33x31x25")){
            var d=Design.parse(s,null,null,null);
            assertEquals(Design.Kind.MUNICIPALITY,d.kind());assertEquals(b.cells(),Blueprint.compile(d).cells());
        }
        assertThrows(IllegalArgumentException.class,()->Design.parse("municipality 32x31x25",null,null,null));
        var cells=b.cells();
        assertTrue(cells.stream().allMatch(c->c.x()>=0&&c.x()<33&&c.y()>=0&&c.y()<25&&c.z()>=0&&c.z()<31));
        assertEquals(24,cells.get(cells.size()-1).y());
        assertTrue(cells.stream().map(c->c.data().split("\\[")[0]).distinct().count()>=50);
        assertTrue(BuildHelp.page("presets",false,false,false).stream().anyMatch(h->h.example().equals("/aibuild municipality")));
    }
    @Test void quartzFacadeExtendsAroundAllSidesAndUpToTheRoof(){
        for(P p:List.of(new P(9,4,9),new P(29,4,16),new P(9,4,26),new P(3,4,16)))
            assertEquals("quartz_bricks",b.at(p.x,p.y,p.z));
        for(P p:List.of(new P(9,8,9),new P(29,8,16),new P(9,8,26),new P(3,8,16)))
            assertEquals("smooth_quartz",b.at(p.x,p.y,p.z));
        assertEquals("quartz_pillar[axis=x]",b.at(9,7,9));
        assertEquals("quartz_pillar[axis=z]",b.at(29,7,16));
        assertTrue(b.at(7,13,9).startsWith("smooth_quartz_stairs"));
        assertEquals("waxed_oxidized_cut_copper",b.at(16,23,11));
        assertEquals(4455,b.cells().size(),"keep the original structural plan");
    }
    private boolean open(String block){return block.equals("air")||block.endsWith("_carpet")||block.startsWith("dark_oak_door");}
    // Conservative graph: full headroom, solid datum or known staircase under the player; doors can be opened.
    private boolean walk(P p){
        if(p.x<0||p.x>=33||p.y<1||p.y>10||p.z<0||p.z>=31)return false;
        var ground=b.at(p.x,p.y-1,p.z);
        return (p.y==1||p.y==7&&ground.equals("stripped_spruce_wood")||ground.startsWith("smooth_quartz_stairs"))&&
            open(b.at(p.x,p.y,p.z))&&open(b.at(p.x,p.y+1,p.z));
    }
    @Test void doorsCountersArchiveStairsAndCouncilAreReachable(){
        Set<P> seen=new HashSet<>();var q=new ArrayDeque<P>();P start=new P(16,1,0);q.add(start);seen.add(start);
        while(!q.isEmpty()){
            P a=q.remove();
            for(int[] d:new int[][]{{0,1},{0,-1},{1,0},{-1,0}})for(int dy=-1;dy<=1;dy++){
                P next=new P(a.x+d[0],a.y+dy,a.z+d[1]);if(walk(next)&&seen.add(next))q.add(next);
            }
        }
        for(P publicPoint:List.of(new P(16,1,10),new P(6,1,14),new P(20,1,14),new P(12,1,14),
            new P(8,1,20),new P(8,1,24),new P(15,1,24),new P(25,1,12),new P(25,7,19),new P(16,7,20),new P(16,7,23)))
            assertTrue(seen.contains(publicPoint),"unreachable "+publicPoint);
        for(int i=0;i<6;i++)for(int x=24;x<=26;x++){
            assertEquals("smooth_quartz_stairs[facing=south]",b.at(x,i+1,13+i));
            assertTrue(open(b.at(x,i+2,13+i))&&open(b.at(x,i+3,13+i)),"stair headroom");
        }
        assertEquals("cartography_table",b.at(6,1,15));
        assertEquals("crafting_table",b.at(20,1,15));assertTrue(b.at(8,1,25).startsWith("barrel["));
        assertTrue(b.at(12,2,15).startsWith("bell["));assertTrue(b.at(16,7,24).startsWith("lectern["));
        for(int x:new int[]{15,16}){assertTrue(b.at(x,1,9).contains("half=lower"));assertTrue(b.at(x,2,9).contains("half=upper"));}
    }
}
