package com.example.aibuild.architect;
import java.util.*;

/** Geometry only: never touches a world or uses an external model. Local front is north. */
public final class Blueprint {
    public record Cell(int x,int y,int z,String data){}
    public final Design d;
    private final TreeMap<Integer,Cell> cells=new TreeMap<>();
    private final int w,h,l,c;
    private final String wall,shade,base,trim,plank,beam,slab,roof,rail;
    private Blueprint(Design design){
        d=design; w=d.width(); l=d.depth(); h=d.height(); c=w/2;
        boolean desert=d.style()==Design.Style.DESERT, alpine=d.style()==Design.Style.ALPINE, tuscan=d.style()==Design.Style.TUSCAN;
        wall=tuscan?"smooth_sandstone":desert?"sandstone":alpine?"stone_bricks":"stone_bricks";
        base=tuscan?"cut_sandstone":desert?"cut_sandstone":alpine?"deepslate_bricks":"cobblestone";
        shade=tuscan?"sandstone":desert?"smooth_sandstone":alpine?"andesite":"cracked_stone_bricks";
        trim=tuscan?"chiseled_sandstone":desert?"chiseled_sandstone":"chiseled_stone_bricks";
        plank=tuscan?"dark_oak_planks":desert?"acacia_planks":alpine?"dark_oak_planks":"spruce_planks";
        beam=tuscan?"stripped_dark_oak_log":desert?"stripped_acacia_log":alpine?"stripped_dark_oak_log":"stripped_spruce_log";
        slab=(desert||tuscan)?"smooth_sandstone_slab":"stone_brick_slab";
        String wood=tuscan?"dark_oak":desert?"acacia":alpine?"dark_oak":"spruce";
        roof=tuscan?"brick_stairs":wood+"_stairs";rail=wood+"_fence";
    }
    public static Blueprint compile(Design d){
        Blueprint b=new Blueprint(d);
        switch(d.kind()){case KAFANA->BitolaKafana.build(b::p);case FORT->b.fort();case COTTAGE->b.cottage();case WATCHTOWER->b.lookout();case SEASIDE_VILLA->SeasideVilla.build(b::p);case MUNICIPALITY->MunicipalPalazzo.build(b::p);case PRISON->StonegatePrison.build(d,b::p);case WINTER_VILLAGE->{if(d.width()>=70&&d.depth()>=70)AlpineVillage.build(d,b::p);else WinterVillage.build(d,b::p);}}
        if(b.cells.size()>60000 || b.cells.isEmpty() || b.cells.lastEntry().getValue().y()!=b.h-1)throw new IllegalArgumentException("Blueprint failed geometry validation.");
        return b;
    }
    public List<Cell> cells(){return List.copyOf(cells.values());}
    public String at(int x,int y,int z){Cell a=cells.get((y*l+z)*w+x);return a==null?"air":a.data();}
    private void p(int x,int y,int z,String mat){
        if(x<0||y<0||z<0||x>=w||y>=h||z>=l)throw new IllegalStateException("Out of bounds: "+x+","+y+","+z);
        cells.put((y*l+z)*w+x,new Cell(x,y,z,mat));
    }
    private String masonry(int x,int y,int z){return y==0?base:(x*37+y*17+z*13)%19==0?shade:wall;}
    private void fort(){
        int ramp=h-6, mid=l/2;
        for(int x=0;x<w;x++)for(int z=0;z<l;z++){
            boolean edge=x==0||z==0||x==w-1||z==l-1;
            boolean lane=Math.abs(x-c)<=1||z==mid;
            p(x,0,z,lane?base:(edge?wall:"gravel"));
            if(!edge)continue;
            boolean gate=z==0&&Math.abs(x-c)<=1;
            for(int y=1;y<=ramp;y++) if(!gate||y>=ramp-1){
                int bay=(z==0||z==l-1)?x:z;
                // Hammered plinth, spaced carved imposts and arrow loops articulate long curtain walls.
                boolean flank=(z==0||z==l-1)?x>=5&&x<w-5:z>=5&&z<l-5;
                boolean loop=flank&&!gate&&bay%4==1&&y==Math.min(3,ramp-1);
                if(!loop)p(x,y,z,flank&&y==1?base:flank&&bay%4==0&&y==ramp-1?trim:masonry(x,y,z));
            }
            if((x+z)%2==0)p(x,ramp+1,z,wall);
            if(x==1||x==w-2||z==1||z==l-2)continue;
            int dx=x==0?1:x==w-1?-1:0, dz=z==0?1:z==l-1?-1:0;
            p(x+dx,ramp,z+dz,plank);
        }
        for(int ox:new int[]{0,w-5})for(int oz:new int[]{0,l-5}){
            for(int i=0;i<5;i++)for(int j=0;j<5;j++){
                int x=ox+i,z=oz+j;boolean boundary=i==0||j==0||i==4||j==4;
                boolean corner=(i==0||i==4)&&(j==0||j==4);
                for(int y=1;y<=h-3;y++){
                    if(y==h-3){p(x,y,z,plank);continue;}
                    if(!boundary)continue;
                    boolean courtyardDoor=(oz==0?j==4:j==0)&&i==2&&y<=2;
                    boolean slit=(i==2||j==2)&&(y==ramp||y==h-5);
                    if(courtyardDoor||slit)continue;
                    p(x,y,z,corner&&y==h-4?trim:masonry(x,y,z));
                }
                if(boundary)p(x,h-2,z,wall);
                if(boundary&&(i+j)%2==0)p(x,h-1,z,corner?trim:wall);
            }
            // Reachable tower roof: ladder backs onto the exterior side wall.
            int bx=ox+1,bz=oz+1;
            for(int y=1;y<=h-3;y++)p(bx,y,bz,"ladder[facing=east]");
        }
        for(int dx:new int[]{-2,2}){
            for(int y=1;y<=ramp+2;y++)p(c+dx,y,0,y==ramp+2?trim:beam);
            p(c+dx,ramp+3,0,slab);
            p(c+dx,2,1,"wall_torch[facing=south]");
        }
        for(int x=c-1;x<=c+1;x++)p(x,ramp,0,beam+"[axis=x]");
        // A raised timber market canopy inside the yard; open counters and a rear supply rack.
        for(int x=3;x<=6;x++)for(int z=mid;z<=mid+2;z++){
            if((x==3||x==6)&&(z==mid||z==mid+2))for(int y=1;y<=3;y++)p(x,y,z,rail);
            p(x,4,z,(x%2==0?"white_wool":d.style()==Design.Style.DESERT?"cyan_wool":"red_wool"));
            if(z==mid+2)p(x,1,z,plank);
        }
        for(int x=w-7;x<=w-5;x++){p(x,1,mid+2,"hay_block");if(d.garden())p(x,1,mid-2,"oak_leaves[persistent=true]");}
        p(w-5,2,mid+2,"hay_block");
    }
    private void cottage(){
        int left=1,right=w-2,front=1,back=l-2,eave=Math.max(4,h-5);
        boolean tuscan=d.style()==Design.Style.TUSCAN;
        for(int x=left;x<=right;x++)for(int z=front;z<=back;z++){
            p(x,0,z,base);
            if(x>left&&x<right&&z>front&&z<back){p(x,0,z,tuscan?(x+z)%3==0?"terracotta":"orange_terracotta":plank);continue;}
            for(int y=1;y<=eave;y++){
                if(x==c&&z==front&&y<=2)continue;
                boolean pillar=(x==left||x==right)&&(z==front||z==back);
                boolean window=!pillar&&y==2&&(z==front||z==back?(x==c-2||x==c+2):(z%4==2));
                p(x,y,z,pillar||y==eave?beam:window?"glass":tuscan||d.style()==Design.Style.DESERT?"smooth_sandstone":"white_terracotta");
            }
        }
        // Gabled roof: overhanging eaves, stair edges, full ridge and closed gable ends.
        int peak=h-2, span=(w-1)/2;
        for(int x=0;x<w;x++){
            int inset=Math.min(x,w-1-x), y=eave+1+(peak-eave-1)*inset/span;
            for(int z=0;z<l;z++)p(x,y,z,inset==span?(tuscan?"bricks":plank):roof+"[facing="+(x<c?"east":"west")+"]");
            for(int z:new int[]{front,back})for(int gy=eave+1;gy<y;gy++)p(x,gy,z, x==c?beam:plank);
        }
        for(int y=1;y<h;y++)p(right-1,y,back-1,y==h-1?slab:base);
        p(c,0,0,plank);p(c-1,3,0,"wall_torch[facing=north]");
        furnishCottage(left,right,front,back,eave,tuscan);
        if(d.garden())for(int x:new int[]{left+1,right-1})p(x,0,0,"oak_leaves[persistent=true]");
    }
    private void interior(int x,int y,int z,String material){
        if(x>1&&x<w-2&&z>1&&z<l-2&&at(x,y,z).equals("air"))p(x,y,z,material);
    }
    private void furnishCottage(int left,int right,int front,int back,int eave,boolean tuscan){
        int lx=left+1, rx=right-1, near=front+2, far=back-1;
        String wood=plank.substring(0,plank.length()-"_planks".length());
        String seat=wood+"_stairs";
        String rug=tuscan?"red_carpet":d.style()==Design.Style.ALPINE?"blue_carpet":"brown_carpet";
        String bedding=tuscan?"red_wool":d.style()==Design.Style.DESERT?"orange_wool":"blue_wool";
        // Entry runner and left-hand sitting nook. The middle stays walkable.
        for(int z=front+1;z<=Math.min(back-2,front+4);z++)interior(c,1,z,rug);
        interior(lx,1,near,seat+"[facing=west]");
        interior(lx,1,near+1,seat+"[facing=west]");
        interior(lx+1,1,near,wood+"_slab");
        interior(lx,1,front+1,"bookshelf");
        interior(lx,2,front+1,"lantern");
        // Kitchen run against the back wall: prep counter, tile backsplash and open shelves.
        interior(lx,1,far,"crafting_table");
        interior(lx+1,1,far,tuscan?"smooth_sandstone":plank);
        interior(lx,2,far,tuscan?"terracotta":"bookshelf");
        interior(lx+1,2,far,tuscan?"yellow_terracotta":"bookshelf");
        if(w>=13){
            interior(lx+2,1,far,tuscan?"smooth_sandstone":plank);
            interior(lx+2,2,far,"lantern");
        }
        // Sleeping alcove beside the chimney: contrasting bedding, pillow and bedside light.
        interior(rx-1,1,far,"white_wool");
        interior(rx-1,1,far-1,bedding);
        interior(rx-1,1,far-2,wood+"_slab");
        interior(rx-2,1,far,wood+"_slab");
        interior(rx-2,2,far,"lantern");
        if(w>=13&&l>=11){
            // Dining table and chairs clear of the central aisle.
            int tx=rx-1;
            interior(tx,1,near+1,wood+"_fence");
            interior(tx,2,near+1,wood+"_pressure_plate");
            interior(tx,1,near,seat+"[facing=north]");
            interior(tx,1,near+2,seat+"[facing=south]");
            // Framed window with an indoor plant and a warm hearth facing the living area.
            interior(rx,1,front+1,wood+"_slab");
            interior(rx,2,front+1,tuscan?"flowering_azalea":"azalea");
            interior(rx,1,far-1,"shroomlight");
            interior(rx,2,far-1,slab);
        }
        // Exposed crossbeams and a hanging entry lantern.
        for(int z:new int[]{front+2,back-2})for(int x=lx;x<=rx;x++)interior(x,eave,z,beam+"[axis=x]");
        interior(c,eave-1,front+2,"lantern[hanging=true]");
    }
    private void lookout(){
        int deck=h-6, inset=2;
        for(int x=1;x<w-1;x++)for(int z=1;z<l-1;z++)p(x,0,z,base);
        for(int x:new int[]{inset,w-1-inset})for(int z:new int[]{inset,l-1-inset})for(int y=1;y<h-2;y++)p(x,y,z,beam);
        for(int x=1;x<w-1;x++)for(int z=1;z<l-1;z++){
            if(!(x==inset+1&&z==inset))p(x,deck,z,plank);
            if(x==1||x==w-2||z==1||z==l-2)p(x,deck+1,z,rail);
        }
        for(int y=1;y<=deck;y++)p(inset+1,y,inset,"ladder[facing=east]");
        for(int y:new int[]{deck/2,deck-1})for(int z=inset;z<=l-1-inset;z++){p(inset,y,z,beam+"[axis=z]");p(w-1-inset,y,z,beam+"[axis=z]");}
        for(int x=0;x<w;x++)for(int z=0;z<l;z++){
            int inset2=Math.min(Math.min(x,w-1-x),Math.min(z,l-1-z));
            p(x,h-3+Math.min(2,inset2),z,inset2>=2?plank:slab);
        }
        p(c,deck+1,l-3,"lantern");
        if(d.garden())p(1,1,1,"oak_leaves[persistent=true]");
    }
}
