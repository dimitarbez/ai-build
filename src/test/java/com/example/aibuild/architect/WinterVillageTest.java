package com.example.aibuild.architect;

import org.junit.jupiter.api.Test;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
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
        for(String size:List.of("53x53x25","54x74x31","70x70x48","70x101x25","84x70x48","94x93x25","100x100x48","101x101x48")){
            var d=parse("Christmas village "+size);
            var cells=Blueprint.compile(d).cells();
            assertEquals(cells,Blueprint.compile(d).cells());
            assertEquals(d.height()-1,cells.get(cells.size()-1).y());
            assertTrue(cells.size()<d.width()*d.depth()*d.height()/5);
            assertTrue(PlacementPolicy.winterFootprint(d,cells).size()<PlacementPolicy.MAX_REPLACE_VOLUME);
            assertTrue(cells.stream().allMatch(c->c.x()>=0&&c.x()<d.width()&&c.y()>=0&&c.y()<d.height()&&c.z()>=0&&c.z()<d.depth()));
        }
    }
    private static boolean clear(Blueprint p,int x,int z){
        return low(p.at(x,1,z))&&low(p.at(x,2,z));
    }
    private static boolean low(String b){
        return b.equals("air")||b.endsWith("_carpet")||b.matches("snow\\[layers=[1-3]\\]")||
            b.contains("_fence_gate[")&&b.contains("open=true");
    }
    private record Point(int x,int z){}
    private static Set<Point> reachable(Blueprint p,int size){
        Point start=new Point(size/2,0);
        var queued=new ArrayDeque<Point>();
        var walk=new HashSet<Point>();
        assertTrue(clear(p,start.x,start.z),"Walk-in entrance must have two-block headroom");
        queued.add(start);walk.add(start);
        while(!queued.isEmpty()){
            var at=queued.removeFirst();
            for(var off:new int[][]{{0,1},{0,-1},{1,0},{-1,0}}){
                int x=at.x+off[0],z=at.z+off[1];
                if(x<0||x>=size||z<0||z>=size||!clear(p,x,z))continue;
                var on=new Point(x,z);
                if(walk.add(on))queued.addLast(on);
            }
        }
        return walk;
    }
    @Test void enhancedVersionsMaintainTheAttractionsAndAnOpenRink(){
        for(int size:new int[]{70,100}){
            boolean large=size==100;
            var p=Blueprint.compile(parse("Christmas village "+size+"x"+size+"x48"));
            assertEquals((long)size*size,p.cells().stream().filter(c->c.y()==0).count());
            var states=p.cells().stream().map(Blueprint.Cell::data).distinct().toList();
            assertTrue(states.size()>94,"Expected multiple materials and states across seasons and districts");
            for(String prefix:List.of("lantern","snow_block","blue_ice","packed_ice","spruce_leaves",
                "dark_oak_trapdoor","snow[layers=","white_wool","gold_block","spruce_fence_gate"))
                assertTrue(states.stream().anyMatch(a->a.startsWith(prefix)),prefix+" missing for "+size);
            assertTrue(p.cells().stream().anyMatch(c->c.y()==47&&c.data().startsWith("gold")));
            int center=size/2,rz=large?80:57,rx=large?14:11,rd=large?10:8;
            long ice=0;
            for(int z=rz-rd+2;z<=rz+rd-2;z++)for(int x=center-rx+2;x<=center+rx-2;x++){
                if(p.at(x,0,z).endsWith("ice"))ice++;
                assertTrue(clear(p,x,z),"Obstructed skating surface at "+x+","+z+" in "+size);
            }
            assertTrue(ice>=.85*(2*rx-3)*(2*rd-3),"Ice floor should offer a generous uninterrupted core");
        }
    }
    @Test void marketAndWinterDistrictsConnectToTheEntrance(){
        for(int size:new int[]{70,100}){
            boolean large=size==100;
            var p=Blueprint.compile(parse("Christmas village "+size+"x"+size+"x48"));
            var walk=reachable(p,size);
            int c=size/2, lane=large?22:15, home=large?28:21;
            for(int s:new int[]{-1,1}){
                for(int z:large?new int[]{11,19,27,35}:new int[]{10,16,22,28})
                    assertTrue(walk.contains(new Point(c+s*lane,z)),"Disconnected market aisle: "+size+" "+s+" "+z);
                for(int z:large?new int[]{46,61,77}:new int[]{39,49,59})
                    assertTrue(walk.contains(new Point(c+s*home,z)),"Disconnected igloo approach: "+size+" "+s+" "+z);
            }
            for(int z:large?new int[]{69,80,91}:new int[]{48,57,66})
                assertTrue(walk.contains(new Point(c,z)),"Disconnected ice rink: "+size+" "+z);
        }
    }
    @Test void sixteenStallsAndSixFurnishedIgloosRemainInEachLayout(){
        for(int size:new int[]{70,100}){
            var p=Blueprint.compile(parse("Christmas village "+size+"x"+size+"x48"));
            int c=size/2;
            boolean show=size==100;
            int[] rows=show?new int[]{23,33,67,77}:new int[]{16,24,46,54};
            int[] slots=show?new int[]{11,19,27,35}:new int[]{10,16,22,28};
            var merchandise=new HashSet<String>();
            for(int i=0;i<rows.length;i++)for(int j=0;j<slots.length;j++){
                int side=i%2==0?1:-1,z=slots[j]+(show&&i%2==1&&j%2==1?1:0),x=rows[i];
                assertTrue(p.at(x+3*side,3,z).startsWith("lantern[hanging=true"),size+" missing stall "+i+"/"+j);
                String a=p.at(x+2*side,2,z-1),b=p.at(x+2*side,2,z+1);
                assertNotEquals("air",a);assertNotEquals("air",b);
                merchandise.add(a+"/"+b);
            }
            assertEquals(16,merchandise.size(),"Every stall gets its own merchandise pair");
            var walk=reachable(p,size);
            for(int side:new int[]{-1,1})for(int z:show?new int[]{46,61+(side>0?2:0),77}:new int[]{39,49,59}){
                int x=c+side*(show?34:27);
                assertEquals("glowstone",p.at(x,0,z));
                assertTrue(p.at(x,3,z).startsWith("lantern[hanging=true"));
                assertTrue(walk.contains(new Point(x-side*5,z)),"Blocked igloo door at "+x+","+z);
                assertTrue(walk.contains(new Point(x,z)),"Blocked igloo interior at "+x+","+z);
            }
        }
    }
    @Test void finalShowcaseDetailsAreAttachedAndHangingLightsHaveSupports(){
        for(int side:new int[]{70,100}){
            var p=Blueprint.compile(parse("Christmas village "+side+"x"+side+"x48"));
            var cells=p.cells();
            var remaining=new HashSet<Integer>();
            var todo=new ArrayDeque<Integer>();
            int plane=side*side;
            for(var c:cells){
                if(c.data().startsWith("lantern[hanging=true")||c.data().startsWith("pointed_dripstone[vertical_direction=down"))
                    assertNotEquals("air",p.at(c.x(),c.y()+1,c.z()),"Missing support for "+c);
                int k=c.y()*plane+c.z()*side+c.x();
                if(c.y()==0)todo.add(k);else remaining.add(k);
            }
            while(!todo.isEmpty()){
                int k=todo.removeFirst(),x=k%side,z=k/side%side,y=k/plane;
                if(x>0)visit(remaining,todo,k-1);
                if(x<side-1)visit(remaining,todo,k+1);
                if(z>0)visit(remaining,todo,k-side);
                if(z<side-1)visit(remaining,todo,k+side);
                if(y>0)visit(remaining,todo,k-plane);
                if(y<47)visit(remaining,todo,k+plane);
            }
            assertTrue(remaining.isEmpty(),side+" plot has "+remaining.size()+" unattached cells");
        }
    }
    private static void visit(Set<Integer> remaining,ArrayDeque<Integer> todo,int key){
        if(remaining.remove(key))todo.addLast(key);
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
