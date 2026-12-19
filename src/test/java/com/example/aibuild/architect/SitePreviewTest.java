package com.example.aibuild.architect;

import static com.example.aibuild.architect.SitePreview.Effect.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class SitePreviewTest {
    @Test void rotatedBoundsContainEveryCellInAnEvenRectangularBuild() {
        var j=new ArchitectPlugin.Job();
        j.ax=100;j.ay=-10;j.az=200;j.width=20;j.depth=15;j.height=10;
        for(int r=0;r<4;r++){
            j.rotation=r;
            var bounds=SitePreview.Bounds.enclosing(j.pos(new Blueprint.Cell(0,0,0,"air")),
                j.pos(new Blueprint.Cell(j.width-1,j.height-1,j.depth-1,"air")));
            assertEquals(r%2==0?j.width:j.depth,bounds.maxX()-bounds.minX()+1);
            assertEquals(r%2==0?j.depth:j.width,bounds.maxZ()-bounds.minZ()+1);
            for(int x=0;x<j.width;x++)for(int y=0;y<j.height;y++)for(int z=0;z<j.depth;z++){
                int[] p=j.pos(new Blueprint.Cell(x,y,z,"air"));
                assertTrue(bounds.minX()<=p[0]&&p[0]<=bounds.maxX());
                assertTrue(bounds.minY()<=p[1]&&p[1]<=bounds.maxY());
                assertTrue(bounds.minZ()<=p[2]&&p[2]<=bounds.maxZ());
            }
        }
    }

    @Test void distinguishesPlacementOverwriteClearAndNoOp() {
        assertEquals(PLACE,SitePreview.difference(true,false,false));
        assertEquals(REPLACE,SitePreview.difference(false,false,false));
        assertEquals(CLEAR,SitePreview.difference(false,true,false));
        assertNull(SitePreview.difference(false,false,true));
        assertNull(SitePreview.difference(true,true,false),"All air variants are a no-op.");
    }

    @Test void samplesMarkOnlyExaminedDifferencesAndShowAboveOriginalFloor() {
        var view=new SitePreview(new SitePreview.Bounds(10,20,30,19,30,39),true);
        view.record(PLACE,14,23,36);
        view.record(REPLACE,17,20,34);
        view.record(CLEAR,11,21,32);
        view.record(null,13,21,31);
        var frame=view.frame(15,24,34,true);
        assertTrue(frame.contains(new SitePreview.Dot(14.5,24.12,36.5,PLACE)));
        assertTrue(frame.contains(new SitePreview.Dot(17.5,21.12,34.5,REPLACE)));
        assertTrue(frame.contains(new SitePreview.Dot(11.5,22.12,32.5,CLEAR)));
        assertTrue(frame.stream().anyMatch(d->d.effect()==OUTLINE&&d.x()==10&&d.y()==21.1&&d.z()==30));
        assertTrue(frame.stream().anyMatch(d->d.effect()==OUTLINE&&d.y()==31.1));
        assertEquals(3,frame.stream().filter(d->d.effect()!=OUTLINE).count());
        for(var kind:List.of(PLACE,REPLACE,CLEAR))assertEquals(1,view.count(kind));
        assertTrue(view.frame(15,24,34,false).stream().allMatch(d->d.effect()==OUTLINE));
    }

    @Test void showcaseFrameHasFixedSizeBudgetAndNeverUsesDistantParticles() {
        var view=new SitePreview(new SitePreview.Bounds(0,0,0,99,47,99),true);
        for(int x=0;x<100;x++)for(int z=0;z<100;z++){
            view.record(PLACE,x,0,z);
            view.record(REPLACE,x,1,z);
            view.record(CLEAR,x,2,z);
        }
        var frame=view.frame(13,7,11,true);
        assertTrue(frame.size()<=SitePreview.MAX_FRAME_POINTS);
        assertTrue(frame.size()<=SitePreview.FRAME_TICKS*SitePreview.POINTS_PER_TICK);
        for(var kind:List.of(PLACE,REPLACE,CLEAR)){
            assertTrue(frame.stream().anyMatch(d->d.effect()==kind));
            assertEquals(10_000,view.count(kind));
        }
        assertTrue(frame.stream().allMatch(d->d.isNear(13,7,11)));
        assertTrue(frame.contains(new SitePreview.Dot(0,1.1,0,OUTLINE)),"Never thin a visible corner out of the outline.");
        assertTrue(view.frame(1000,7,1000,true).isEmpty());
        assertEquals(frame,view.frame(13,7,11,true),"Returning to the same spot shows the same dots.");
    }
}
