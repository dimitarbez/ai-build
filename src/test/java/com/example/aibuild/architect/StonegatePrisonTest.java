package com.example.aibuild.architect;

import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class StonegatePrisonTest {
    private static final Design DEFAULT=Design.parse("prison",null,null,null);
    private static final Design LARGE=Design.parse("large prison",null,null,null);
    private static final int C=25;
    private static final int[] BAYS={35,40,46,52,58};

    @Test void namesDimensionsAndHelpStayUsable() {
        assertEquals(Design.Kind.PRISON,DEFAULT.kind());
        assertEquals("Stonegate Prison 35×43×19",DEFAULT.label());
        assertEquals("Stonegate Prison 51×63×24",LARGE.label());
        assertEquals(LARGE,Design.parse("prison 51x63x24",null,null,null));
        assertEquals(DEFAULT,Design.parse("large prison 35x43x19",null,null,null));
        assertEquals(DEFAULT,Design.parse("stone jail",null,null,null));
        assertEquals(DEFAULT,Design.parse("build a fortress-style penitentiary",null,null,null));
        assertEquals(DEFAULT,BriefPlanner.decode("build a correctional facility",
            "{\"family\":\"PRISON\",\"style\":\"MEDIEVAL\",\"garden\":false}"));
        assertThrows(IllegalArgumentException.class,()->Design.parse("prison 34x43x19",null,null,null));
        assertThrows(IllegalArgumentException.class,()->Design.parse("prison 65x78x32",null,null,null));
        assertThrows(IllegalArgumentException.class,()->Design.parse("prison 35x43x18",null,null,null));
        assertTrue(BuildHelp.page("presets",false,false,false).stream().anyMatch(h->h.example().equals("/aibuild prison")));
        assertTrue(BuildHelp.page("presets",false,false,false).stream().anyMatch(h->h.example().equals("/aibuild large prison")));
    }

    @Test void planRemainsBoundedDetailedAndDeterministicAtExtremes() {
        var standard=Blueprint.compile(DEFAULT);
        assertEquals(standard.cells(),Blueprint.compile(DEFAULT).cells());
        for(String brief:List.of("prison 35x43x19","prison 36x44x20","prison 43x55x22","prison 44x56x23","prison 65x77x32")){
            Design d=Design.parse(brief,null,null,null);
            var b=Blueprint.compile(d);
            assertTrue(b.cells().size()>6200);
            assertTrue(b.cells().size()<60000);
            assertEquals(d.height()-1,b.cells().get(b.cells().size()-1).y());
            assertTrue(b.cells().stream().allMatch(p->p.x()>=0&&p.x()<d.width()&&p.z()>=0&&p.z()<d.depth()
                &&p.y()>=0&&p.y()<d.height()));
        }
        assertTrue(standard.cells().stream().map(p->material(p.data())).distinct().count()>=55);
    }

    @Test void everyCellHasAPairedIronDoorAnIndependentControlAndUsableFixtures() {
        var b=Blueprint.compile(LARGE);
        long lower=b.cells().stream().filter(p->p.data().startsWith("iron_door")&&p.data().contains("half=lower")).count();
        long switches=b.cells().stream().filter(p->p.data().startsWith("lever")).count();
        assertEquals(16,lower);
        assertEquals(lower,switches);
        for(int y:new int[]{1,6})for(int side:new int[]{-1,1})for(int i=0;i<BAYS.length-1;i++){
            int a=BAYS[i],end=BAYS[i+1],door=(a+end)/2, x=C+side*6;
            String facing=side<0?"east":"west";
            assertEquals("iron_door[facing="+facing+",hinge="+(side<0?"right":"left")
                +",open=false,powered=false,half=lower]",b.at(x,y,door));
            assertEquals(b.at(x,y,door).replace("half=lower","half=upper"),b.at(x,y+1,door));
            assertEquals("lever[face=wall,facing="+facing+",powered=false]",b.at(x-side,y+1,door-1));
            assertEquals("stone_bricks",masonryClass(b.at(x,y+1,door-1)));
            assertTrue(b.at(C+side*11,y,a+1).contains("part=head"));
            assertTrue(b.at(C+side*11,y,a+2).contains("part=foot"));
            assertTrue(b.at(C+side*11,y,end-1).startsWith("barrel"));
            assertEquals("cauldron",b.at(C+side*10,y,end-1));
        }
    }
    @Test void gatewayStartsWithTheSettledGateAndMasonryStates() {
        var b=Blueprint.compile(LARGE);
        assertEquals("andesite_wall[east=tall]",b.at(C-2,1,2));
        assertEquals("andesite_wall[west=tall]",b.at(C+2,1,2));
        for(int x=C-1;x<=C+1;x++)
            assertEquals("dark_oak_fence_gate[facing=south,in_wall="+(x!=C)+"]",b.at(x,1,2));
    }

    private static String masonryClass(String s) {
        return s.endsWith("stone_bricks")?"stone_bricks":s;
    }

    @Test void bothFloorsAndServiceRoomsHaveContinuousWalkwaysAndClimbableTowers() {
        var b=Blueprint.compile(LARGE);
        var lower=reachable(b,C,1,0);
        assertTrue(lower.contains(key(C,27)),"courtyard");
        assertTrue(lower.contains(key(15,20)),"canteen");
        assertTrue(lower.contains(key(36,18)),"infirmary");
        assertTrue(lower.contains(key(C,57)),"ground gallery and rear exit");
        assertTrue(lower.contains(key(C+3,7)),"gatehouse ladder approach");
        // Full steps, clear headroom, and walkable landing on both wings.
        for(int x=C;x<=C+1;x++)for(int step=1;step<=4;step++){
            int z=29+step;
            assertEquals("stone_brick_stairs[facing=south]",b.at(x,step,z));
            assertEquals("air",b.at(x,step+1,z));assertEquals("air",b.at(x,step+2,z));
        }
        var upper=reachable(b,C,6,34);
        for(int side:new int[]{-1,1})for(int i=0;i<BAYS.length-1;i++){
            int mid=(BAYS[i]+BAYS[i+1])/2;
            assertTrue(lower.contains(key(C+8*side,mid)),"lower cell "+side+":"+i);
            assertTrue(upper.contains(key(C+8*side,mid)),"upper cell "+side+":"+i);
        }
        for(int y=1;y<=20;y++)assertEquals("ladder[facing=west]",b.at(C+3,y,7));
        for(int x:new int[]{2,46})for(int z:new int[]{3,58})for(int y=1;y<=9;y++)
            assertEquals("ladder[facing=east]",b.at(x,y,z));
        assertEquals("bell[attachment=floor,facing=north]",b.at(C,22,7));
        assertTrue(b.cells().stream().anyMatch(x->x.data().startsWith("smoker")));
        assertTrue(b.cells().stream().anyMatch(x->x.data().equals("brewing_stand")));
    }
    @Test void compactRetainsWorkingRoomsStairsAndEightIndependentlyAccessibleCells() {
        var b=Blueprint.compile(DEFAULT); int c=17;
        assertEquals(8,b.cells().stream().filter(p->p.data().startsWith("iron_door")
            &&p.data().contains("half=lower")).count());
        assertEquals(8,b.cells().stream().filter(p->p.data().startsWith("lever")).count());
        var low=reachable(b,c,1,0);var high=reachable(b,c,6,29);
        for(int side:new int[]{-1,1})for(int a:new int[]{28,33}){
            int mid=a+2,door=c+side*5;
            assertTrue(low.contains(key(c+8*side,mid)));
            assertTrue(high.contains(key(c+8*side,mid)));
            for(int y:new int[]{1,6}){
                assertTrue(b.at(door,y,mid).contains("half=lower"));
                assertTrue(b.at(door,y+1,mid).contains("half=upper"));
                assertTrue(b.at(door-side,y+1,mid-1).startsWith("lever[face=wall"));
                assertTrue(b.at(c+side*10,y,a+1).contains("part=head"));
            }
        }
        assertTrue(low.contains(key(9,17)),"compact canteen");
        assertTrue(low.contains(key(25,16)),"compact infirmary");
        assertTrue(low.contains(key(c,37)),"compact rear exit");
        for(int n=1;n<=4;n++){
            assertEquals("stone_brick_stairs[facing=south]",b.at(c,n,24+n));
            assertEquals("air",b.at(c,n+2,24+n));
        }
        for(int y=1;y<=15;y++)assertEquals("ladder[facing=west]",b.at(c+3,y,7));
        assertEquals("bell[attachment=floor,facing=north]",b.at(c,17,7));
        for(int x:new int[]{5,29}){
            assertEquals("chiseled_stone_bricks",b.at(x,10,37),"roof clears corner plinth");
            assertEquals("lantern",b.at(x,11,37));
        }
        assertEquals("smoker[facing=east]",b.at(5,1,16));
        assertEquals("brewing_stand",b.at(29,2,18));
    }

    @Test void decorativePlantsUsePersistentFoliageRatherThanGrowableTreeBlocks() {
        for(var design:List.of(DEFAULT,LARGE)){
            var b=Blueprint.compile(design);
            assertTrue(b.cells().stream().noneMatch(p->Set.of("azalea","flowering_azalea").contains(material(p.data()))));
            assertTrue(b.cells().stream().anyMatch(p->p.data().equals("azalea_leaves[persistent=true]")));
            assertTrue(b.cells().stream().anyMatch(p->p.data().equals("flowering_azalea_leaves[persistent=true]")));
        }
    }

    private static String material(String s) {return s.split("\\[",2)[0];}
    private static int key(int x,int z){return x*128+z;}
    private static boolean walkThrough(String s) {
        String m=material(s);
        return m.equals("air")||m.equals("ladder")||m.endsWith("_carpet")||m.endsWith("_door")
            ||m.endsWith("_fence_gate")||m.equals("lever")||m.equals("wall_torch");
    }
    private static Set<Integer> reachable(Blueprint b,int x,int y,int z) {
        var reached=new HashSet<Integer>();var queued=new ArrayDeque<Integer>();
        queued.add(key(x,z));
        while(!queued.isEmpty()){
            int k=queued.removeFirst(),x0=k/128,z0=k%128;
            if(x0<0||z0<0||x0>=b.d.width()||z0>=b.d.depth()||reached.contains(k))continue;
            if(!walkThrough(b.at(x0,y,z0))||!walkThrough(b.at(x0,y+1,z0))
                    ||walkThrough(b.at(x0,y-1,z0)))continue;
            reached.add(k);
            for(int[] dir:new int[][]{{1,0},{-1,0},{0,1},{0,-1}}){
                int nx=x0+dir[0], nz=z0+dir[1];
                if(nx>=0&&nz>=0)queued.add(key(nx,nz));
            }
        }
        return reached;
    }
}
