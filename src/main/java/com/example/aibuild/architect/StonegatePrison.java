package com.example.aibuild.architect;

/**
 * A vanilla, north-front prison campus. All geometry shares the ordinary preview/placement path.
 * Interactive blocks are supplied as paired states with supports, not schematic placeholders.
 */
final class StonegatePrison {
    @FunctionalInterface interface Writer { void put(int x,int y,int z,String block); }

    private static final String BRICK="bricks", ASHLAR="stone_bricks", SLATE="deepslate_tiles",
        BASE="polished_andesite", OAK="dark_oak_planks", SPRUCE="spruce_planks",
        CARVED="chiseled_stone_bricks", COPPER="waxed_weathered_cut_copper";
    private static final int BALCONY=5;
    private final Writer out;
    private final int w,l,h,c,left,right,rear,cellFront,firstBay,bridgeEnd,outer,jamb,rail;
    private final boolean compact;

    private StonegatePrison(Design d,Writer writer) {
        out=writer; w=d.width(); l=d.depth(); h=d.height(); c=w/2;
        compact=w<43||l<55||h<22;
        outer=compact?11:12; jamb=compact?5:6; rail=jamb-3;
        left=c-outer; right=c+outer; rear=l-5;
        cellFront=compact?23:28; firstBay=compact?28:35;
        bridgeEnd=Math.max(firstBay,cellFront+7);
    }
    static void build(Design design,Writer writer) {
        var site=new StonegatePrison(design,writer);
        site.ground();
        site.enclosure();
        site.gatehouse();
        site.services(false);
        site.services(true);
        site.yards();
        site.cellblock();
    }
    private void p(int x,int y,int z,String data) { out.put(x,y,z,data); }
    private void floor(int x0,int x1,int y,int z0,int z1,String data) {
        for(int x=x0;x<=x1;x++)for(int z=z0;z<=z1;z++)p(x,y,z,data);
    }
    private void pillar(int x,int y0,int y1,int z,String data) {
        for(int y=y0;y<=y1;y++)p(x,y,z,data);
    }
    private static String masonry(int x,int y,int z) {
        int v=Math.floorMod(x*37+y*17+z*13,37*19);
        return v%23==0?"mossy_stone_bricks":v%13==0?"cracked_stone_bricks":ASHLAR;
    }
    private static String pavement(int x,int z,boolean formal) {
        int v=Math.floorMod(x*47+z*29+x*z,29);
        return formal?(v==0?"cracked_stone_bricks":v<6?BASE:ASHLAR):
            (v<4?"coarse_dirt":v<10?"cobblestone":v<25?"tuff":"andesite");
    }
    private static String stairs(String name,String facing) {return name+"_stairs[facing="+facing+"]";}
    private static String beam(String axis) {return "stripped_dark_oak_log[axis="+axis+"]";}
    private static String fence(boolean runsX) {
        return runsX?"dark_oak_fence[east=true,west=true]":"dark_oak_fence[north=true,south=true]";
    }
    private static String grille(boolean runsX) {return (runsX?"iron_bars[east=true,west=true]":"iron_bars[north=true,south=true]");}
    private static String glazing(boolean runsX) {return (runsX?"glass_pane[east=true,west=true]":"glass_pane[north=true,south=true]");}
    private void door(int x,int y,int z,String type,String facing,String hinge) {
        String state=type+"_door[facing="+facing+",hinge="+hinge+",open=false,powered=false,half=";
        p(x,y,z,state+"lower]"); p(x,y+1,z,state+"upper]");
    }
    private void bed(int x,int y,int z,String color) {
        p(x,y,z,color+"_bed[facing=north,part=head,occupied=false]");
        p(x,y,z+1,color+"_bed[facing=north,part=foot,occupied=false]");
    }
    private void bench(int x,int y,int z,String back) {
        p(x,y,z,stairs("dark_oak",back));
    }
    private void treePlanter(int x,int z,boolean blossom) {
        p(x,0,z,"rooted_dirt");
        // These are ornamental shrubs, not trees intended to grow off the structure's slab.
        p(x,1,z,blossom?"flowering_azalea_leaves[persistent=true]":"azalea_leaves[persistent=true]");
    }

    private void ground() {
        for(int x=0;x<w;x++)for(int z=0;z<l;z++){
            boolean formal=Math.abs(x-c)<=2||x==3||x==w-4||z==l-4||
                (z==18&&Math.abs(x-c)<=9)||(z==25&&Math.abs(x-c)<=7);
            p(x,0,z,pavement(x,z,formal));
        }
        for(int z=0;z<=cellFront;z++){
            p(c-3,0,z,BASE);p(c+3,0,z,BASE);
        }
        for(int x=c-2;x<=c+2;x++)p(x,0,0,CARVED);
    }

    private void enclosure() {
        for(int z=7;z<l-6;z++)for(int x:new int[]{1,w-2})curtain(x,z,false,z);
        for(int x=6;x<w-6;x++){
            if(Math.abs(x-c)>8)curtain(x,2,true,x);
            curtain(x,l-2,true,x);
        }
        for(int x:new int[]{1,w-6})for(int z:new int[]{2,l-6})cornerTower(x,z);
    }
    private void curtain(int x,int z,boolean runsX,int bay) {
        boolean buttress=bay%6==0;
        for(int y=1;y<=5;y++){
            String block=y==1?BASE:y==5?SLATE:buttress?y==4?CARVED:ASHLAR:masonry(x,y,z);
            p(x,y,z,block);
        }
        if((bay&1)==0)p(x,6,z,"stone_brick_wall");
        else p(x,6,z,"deepslate_tile_slab");
        int fx=runsX?x:x==1?0:w-1, fz=runsX?(z==2?1:l-1):z;
        if(buttress){
            pillar(fx,1,3,fz,BASE);
            p(fx,4,fz,"polished_andesite_slab");
        }else if(bay%6==3){
            int ix=runsX?x:x==1?2:w-3, iz=runsX?(z==2?3:l-3):z;
            p(ix,3,iz,BASE);
            p(ix,2,iz,"lantern[hanging=true]");
        }
    }
    private void cornerTower(int ox,int oz) {
        boolean southDoor=oz==2;
        floor(ox,ox+4,0,oz,oz+4,BASE);
        for(int i=0;i<=4;i++)for(int j=0;j<=4;j++){
            int x=ox+i,z=oz+j;
            boolean edge=i==0||i==4||j==0||j==4;
            boolean corner=(i==0||i==4)&&(j==0||j==4);
            if(i!=1||j!=1)p(x,9,z,SLATE);
            if(!edge)continue;
            for(int y=1;y<9;y++){
                if(i==2&&j==(southDoor?4:0)&&y<=2){if(y==1)door(x,1,z,"dark_oak",southDoor?"south":"north","left");continue;}
                boolean slot=(i==2||j==2)&&y>=5&&y<=6;
                p(x,y,z,y==8?CARVED:slot?grille(j==0||j==4):corner?BASE:masonry(x,y,z));
            }
            p(x,10,z,corner?CARVED:SLATE);
            p(x,11,z,corner?"lantern":(i+j)%2==0?"stone_brick_wall":"deepslate_tile_slab");
        }
        pillar(ox+1,1,9,oz+1,"ladder[facing=east]");
        p(ox+3,1,oz+1,"barrel[facing=up]");
        p(ox+3,2,oz+1,"lantern");
    }

    private void gatehouse() {
        int x0=c-8,x1=c+8, back=12;
        floor(x0,x1,0,2,back,BASE);
        for(int x=x0;x<=x1;x++)for(int z=2;z<=back;z++){
            boolean front=z==2, backWall=z==back, edge=front||backWall||x==x0||x==x1;
            // Upper observation room and hatch: the ladder continues up one continuous backing wall.
            if(x!=c+3||z!=7)p(x,7,z,Math.abs(x-c)<=4&&z>=4&&z<=10?OAK:SLATE);
            if(!edge)continue;
            int dx=x-c;
            for(int y=1;y<=6;y++){
                if((front||backWall)&&Math.abs(dx)<=2&&y<=4)continue;
                boolean pier=(front||backWall)&&(Math.abs(dx)==3||Math.abs(dx)==8);
                boolean window=(front||backWall?Math.abs(dx)==6:z==5||z==9)&&y>=3&&y<=4;
                p(x,y,z,y==6?CARVED:window?grille(front||backWall):pier||y==1?BASE:masonry(x,y,z));
            }
        }
        // Three manual timber gates under a curved, lamp-lit arch. No electrical dependency.
        for(int x=c-2;x<=c+2;x++){
            if(Math.abs(x-c)==2){
                p(x,1,2,x<c?"andesite_wall[east=tall]":"andesite_wall[west=tall]"); p(x,2,2,CARVED);
                p(x,3,2,"stone_brick_stairs[facing="+(x<c?"east":"west")+",half=top]");
                p(x,4,2,CARVED);
            }else{
                // Start in the state vanilla settles on for use from the approach.
                p(x,1,2,"dark_oak_fence_gate[facing=south,in_wall="+(x!=c)+"]");
                p(x,4,2,grille(true));
            }
            p(x,5,1,"deepslate_tile_slab[type=top]");
        }
        p(c,5,1,SLATE);
        p(c,4,1,"lantern[hanging=true]");
        for(int x:new int[]{c-7,c+7}){
            pillar(x,1,3,1,BASE);p(x,4,1,CARVED);p(x,5,1,"lantern");
        }
        for(int x:new int[]{c-6,c+6}){
            p(x,2,1,"polished_andesite_slab[type=top]");
            p(x,5,1,"stone_brick_slab[type=top]");
        }
        for(int x:new int[]{c-4,c+4})for(int z=3;z<back;z++)for(int y=1;y<=6;y++){
            if(z==9&&y<=2){if(y==1)door(x,1,z,"dark_oak",x<c?"east":"west","right");continue;}
            p(x,y,z,(z==3||z==back-1)?beam("y"):y==6?beam("z"):y==1?BASE:BRICK);
        }
        for(int z:new int[]{4,10}){
            for(int x=c-3;x<=c+2;x++)p(x,6,z,beam("x"));
            p(c,5,z,"lantern[hanging=true]");
        }
        for(int z=3;z<back;z++)p(c-2,1,z,"red_carpet");
        p(c-7,1,5,"lectern[facing=east]");
        p(c-6,1,4,"cartography_table");p(c-5,1,4,"barrel[facing=south]");
        bench(c-7,1,8,"west");p(c-7,2,10,"wall_torch[facing=east]");
        bed(c+7,1,4,"brown");
        p(c+5,1,4,"barrel[facing=south]");
        p(c+7,1,9,"smithing_table");p(c+6,1,10,"grindstone[face=floor,facing=west]");
        p(c+7,2,10,"wall_torch[facing=west]");

        int deck=h-4;
        for(int x=c-4;x<=c+4;x++)for(int z=4;z<=10;z++){
            boolean edge=x==c-4||x==c+4||z==4||z==10;
            if(x!=c+3||z!=7)p(x,deck,z,SLATE);
            if(!edge)continue;
            boolean corner=(x==c-4||x==c+4)&&(z==4||z==10);
            for(int y=8;y<deck;y++){
                boolean opening=(z==4||z==10?Math.abs(x-c)<=1:z==6||z==8)
                    &&(y>=9&&y<=11||y>=deck-4&&y<=deck-3);
                p(x,y,z,y==deck-1?CARVED:corner?BASE:opening?glazing(z==4||z==10):
                    y==8||y==12?CARVED:masonry(x,y,z));
            }
            p(x,deck+1,z,corner?CARVED:SLATE);
            if(corner){p(x,deck+2,z,"deepslate_brick_wall");p(x,deck+3,z,"lantern");}
            else p(x,deck+2,z,(x+z)%2==0?"stone_brick_wall":"deepslate_tile_slab");
        }
        pillar(c+3,1,deck,7,"ladder[facing=west]");
        p(c,deck+1,7,CARVED);
        p(c,deck+2,7,"bell[attachment=floor,facing=north]");
        // Terrace wings have their own shallow oxidized-copper copings and standards.
        for(int z=2;z<=12;z++)for(int x:new int[]{c-8,c-7,c+7,c+8}){
            p(x,7,z,COPPER);if(z==2||z==12)p(x,8,z,"waxed_weathered_cut_copper_slab");
        }
        for(int x:new int[]{c-7,c+7}){
            p(x,8,2,COPPER);
            p(x,9,2,"black_banner[rotation=8]");
        }
    }

    private void services(boolean infirmary) {
        int x0=infirmary?c+7:4, x1=infirmary?w-5:c-7;
        int z0=compact?(infirmary?13:14):(infirmary?14:16);
        int z1=compact?(infirmary?19:21):(infirmary?22:26),doorZ=(z0+z1)/2;
        String trim=infirmary?"calcite":BASE,tile=infirmary?"polished_diorite":SPRUCE;
        for(int x=x0;x<=x1;x++)for(int z=z0;z<=z1;z++){
            boolean edge=x==x0||x==x1||z==z0||z==z1;
            p(x,0,z,edge?BASE:infirmary&&(x+z)%6==0?"calcite":tile);
            if(!edge)continue;
            boolean door=x==(infirmary?x0:x1)&&z==doorZ, runsX=z==z0||z==z1;
            boolean corner=(x==x0||x==x1)&&runsX;
            for(int y=1;y<=5;y++){
                if(door&&y<=2){if(y==1)door(x,y,z,"dark_oak",infirmary?"west":"east","left");continue;}
                boolean window=!corner&&!door&&y>=2&&y<=3&&(runsX?(x-x0)%4==2:(z-z0)%4==2);
                p(x,y,z,window?glazing(runsX):y==1?BASE:y==5?beam(runsX?"x":"z"):
                    corner?trim:infirmary?"white_terracotta":BRICK);
            }
            if(!corner&&!door&&(runsX?(x-x0)%4==2:(z-z0)%4==2)){
                int nx=x+(x==x0?-1:x==x1?1:0),nz=z+(z==z0?-1:z==z1?1:0);
                p(nx,1,nz,"polished_andesite_slab[type=top]");
            }
        }
        int peak=(z0+z1)/2;
        String roof=infirmary?"waxed_weathered_cut_copper":"deepslate_tile";
        for(int z=z0-1;z<=z1+1;z++){
            int rise=Math.min(z-(z0-1),z1+1-z), y=6+rise;
            for(int x=x0-1;x<=x1+1;x++)p(x,y,z,z==peak?roof+"_slab[type=top]":stairs(roof,z<peak?"south":"north"));
            for(int x:new int[]{x0,x1})for(int gy=6;gy<y;gy++)if(z>=z0&&z<=z1)
                p(x,gy,z,z==peak&&gy<y-1&&gy>6?glazing(false):gy==6?beam("z"):infirmary?"white_terracotta":BRICK);
        }
        int porch=infirmary?x0-1:x1+1;
        for(int z=doorZ-1;z<=doorZ+1;z++)p(porch,4,z,z==doorZ?OAK:"dark_oak_slab[type=top]");
        p(porch,3,doorZ,"lantern[hanging=true]");
        // The floor sees real storage/workstations, with a clear aisle from the entrance.
        if(infirmary){
            for(int x=x0+2;x<=x1-2;x+=3){bed(x,1,z0+1,"white");p(x,1,z0+3,"white_carpet");}
            p(x1-1,1,z1-1,"crafting_table");
            p(x1-2,1,z1-1,"barrel");
            p(x1-3,1,z1-1,"cauldron");
            p(x1-1,2,z1-1,"brewing_stand");
            p(x0+2,1,z1-1,"bookshelf");
            p(x0+2,2,z1-1,"lantern");
            p(x0+1,1,z1-2,"red_banner[rotation=4]");
        }else{
            p(x0+1,1,z0+1,"furnace[facing=east]");
            p(x0+1,1,z0+2,"smoker[facing=east]");
            p(x0+1,1,z0+3,"barrel[facing=east]");
            p(x0+1,1,z0+4,"cauldron");
            p(x0+1,1,z0+5,"crafting_table");
            for(int z=z0+1;z<=z0+3;z++)p(x0+3,1,z,"dark_oak_slab[type=top]");
            p(x0+3,2,z0+1,"flower_pot");
            for(int x=x0+(compact?2:5);x<=x1-(compact?2:3);x+=3){
                bench(x,1,z1-4,"north");
                p(x,1,z1-3,"stripped_spruce_log[axis=y]");
                p(x,2,z1-3,"spruce_pressure_plate");
                bench(x,1,z1-2,"south");
            }
            int chimney=x0+1,cz=z0+2;
            pillar(chimney,2,10,cz,BRICK);
            p(chimney,11,cz,"campfire[lit=true,facing=north]");
        }
        for(int x:new int[]{x0+2,x1-2}){
            for(int z=z0+1;z<z1;z++)p(x,5,z,beam("z"));
            p(x,4,doorZ,"lantern[hanging=true]");
        }
    }

    private void yards() {
        // Reception court: seating, contrasting stone borders, trees and a still-useful wash station.
        for(int z:new int[]{15,compact?20:24}){
            treePlanter(c-5,z,z==24);treePlanter(c+5,z,z==15);
            p(c-6,1,z,"stone_brick_slab");p(c+6,1,z,"stone_brick_slab");
        }
        for(int x:new int[]{c-5,c+5}){
            p(x,1,13,CARVED);p(x,2,13,"lantern");
            int far=compact?21:26;
            p(x,1,far,CARVED);p(x,2,far,"lantern");
        }
        int rest=compact?16:19, wash=rest+1;
        for(int z=rest;z<=rest+2;z++)bench(c-4,1,z,"west");
        p(c+5,1,wash,"cauldron");p(c+5,1,wash+1,"cauldron");
        p(c+6,1,wash,"barrel");p(c+6,2,wash,"lantern");
        // Quiet side courts between the cell exterior and the perimeter. Clear the perimeter path.
        for(int sign:new int[]{-1,1}){
            int edge=c+sign*(compact?13:15),posts=c+sign*(compact?15:17);
            if(compact){
                // Planter, bench, exercise and service strips share one narrow yard on either side.
                for(int z=cellFront+2;z+4<rear;z+=6){
                    p(edge,1,z,CARVED);p(edge,2,z,"lantern");
                    bench(edge,1,z+2,sign<0?"east":"west");
                    bench(edge,1,z+3,sign<0?"east":"west");
                    treePlanter(posts,z+4,z%3==0);
                }
                for(int z=cellFront+3;z<=cellFront+5;z++){
                    if(sign<0)p(posts,1,z,z==cellFront+4?"spruce_slab[type=top]":"stripped_spruce_log[axis=y]");
                    else p(posts,1,z,z==cellFront+4?"composter[level=3]":"barrel[facing=up]");
                }
                continue;
            }
            for(int z=30;z<rear-2;z+=8){
                p(edge,1,z,CARVED);p(edge,2,z,"lantern");
                bench(edge,1,z+2,sign<0?"east":"west");
                bench(edge,1,z+3,sign<0?"east":"west");
                treePlanter(posts,z+4,z%3==0);
            }
            // Low training beam and balancing steps, not obstacles in the main entry route.
            if(sign<0){
                for(int z=34;z<=39;z++)p(posts,1,z,z==34||z==39?"stripped_spruce_log[axis=y]":"spruce_slab[type=top]");
                for(int z=42;z<=44;z++)p(edge,0,z,COPPER);
                for(int z=41;z<=45;z+=2)p(posts,1,z,"polished_andesite_slab");
            }else{
                for(int z=34;z<=39;z++){
                    p(posts,0,z,"coarse_dirt");
                    if((z&1)==0)p(posts,1,z,"composter[level=3]");else p(posts,1,z,"flowering_azalea_leaves[persistent=true]");
                }
                p(edge,1,40,"barrel");
            }
        }
    }

    private void cellblock() {
        floor(left,right,0,cellFront,rear,BASE);
        for(int x=left+1;x<right;x++)for(int z=cellFront+1;z<rear;z++){
            int dx=Math.abs(x-c);
            p(x,0,z,dx<jamb?pavement(x,z,true):(x+z)%7==0?"polished_andesite":ASHLAR);
            boolean landing=(z>=cellFront+6&&z<=bridgeEnd&&dx<jamb)||(z>=rear-2&&dx<jamb);
            if(landing||dx>=rail)p(x,BALCONY,z,landing?BASE:dx>=jamb?SPRUCE:SLATE);
            boolean catwalk=z>bridgeEnd&&z<rear-2;
            if(dx==rail&&catwalk)p(x,6,z,fence(false));
        }
        // Broad masonry stair to a cross-bridge; both wings ascend from one uninterrupted aisle.
        for(int x=c;x<=c+1;x++)for(int step=1;step<=4;step++){
            int z=cellFront+1+step;
            pillar(x,1,step-1,z,ASHLAR);p(x,step,z,stairs("stone_brick","south"));
        }
        // End walls with big framed north arch, rear access, and clerestory glazing.
        for(int z:new int[]{cellFront,rear})for(int x=left;x<=right;x++)for(int y=1;y<=10;y++){
            int dx=Math.abs(x-c);
            if(dx<=1&&y<=3&&z==cellFront)continue;
            if(z==rear&&x==c&&y<=2){if(y==1)door(x,1,z,"dark_oak","south","left");continue;}
            boolean pier=dx==3||dx==jamb||dx==outer;
            boolean window=(dx==4||dx==5||dx==8||dx==10)&&((y>=2&&y<=3)||(y>=7&&y<=8));
            boolean high=dx<=2&&y>=7&&y<=9;
            p(x,y,z,window?grille(true):high?glazing(true):y==5||y==10?CARVED:
                y==1||pier?BASE:y>=6?BRICK:masonry(x,y,z));
        }
        for(int x:new int[]{c-3,c+3})for(int z:new int[]{cellFront-1,rear+1}){
            pillar(x,1,3,z,BASE);p(x,4,z,CARVED);p(x,5,z,"lantern");
        }
        for(int x=c-2;x<=c+2;x++){
            p(x,4,cellFront-1,x==c?CARVED:Math.abs(x-c)==2?ASHLAR:"stone_brick_slab[type=top]");
            if(Math.abs(x-c)==2)p(x,5,cellFront-1,"brown_banner[rotation=8]");
        }
        p(c,3,cellFront-1,"lantern[hanging=true]");
        // Thin side walls carry pilasters, single-cell barred windows, and a string course.
        for(int x:new int[]{left,right})for(int z=cellFront+1;z<rear;z++)for(int y=1;y<=9;y++)
            p(x,y,z,y==1?BASE:y==5?CARVED:y>=6?BRICK:masonry(x,y,z));
        for(int side:new int[]{-1,1}){
            for(int z=cellFront+2;z<=firstBay;z++)for(int y=1;y<=9;y++)if(y!=5)
                p(c+side*jamb,y,z,y==1?BASE:y==4||y==9?beam("z"):masonry(c+side*6,y,z));
            int bays=(rear-firstBay)/5;
            for(int i=0;i<bays;i++){
                int a=firstBay+(rear-firstBay)*i/bays, b=firstBay+(rear-firstBay)*(i+1)/bays;
                cell(side,a,b,1,i);
                cell(side,a,b,6,i);
                int wx=c+side*outer, ext=wx+side;
                p(ext,2,a,"andesite_wall");p(ext,3,a,BASE);
                p(ext,4,a,"polished_andesite_slab");
                p(ext,6,a,"stone_brick_stairs[facing="+(side<0?"east":"west")+",half=top]");
                p(ext,7,a,CARVED);
                int mid=(a+b)/2;
                p(ext,2,mid,"polished_andesite_slab[type=top]");
                p(ext,7,mid,(i&1)==0?BASE:"polished_andesite_slab[type=top]");
                if((i&1)==0)p(ext,6,mid,"lantern[hanging=true]");
                // Lower lights hang beneath the balcony. Upper lamps hang on the structural cross-ties.
                p(c+side*(jamb-1),4,mid,"lantern[hanging=true]");
                p(c+side*(jamb-1),9,mid,"lantern[hanging=true]");
                for(int x=c-jamb;x<=c+jamb;x++)p(x,10,mid,beam("x"));
                p(c,9,mid,"iron_bars"); p(c,8,mid,"lantern[hanging=true]");
            }
        }
        p(c-jamb+1,1,cellFront+1,"barrel");p(c+jamb-1,1,cellFront+1,"bookshelf");
        p(c-jamb+1,2,cellFront+1,"lantern");p(c+jamb-1,2,cellFront+1,"lantern");
        // Two lower side benches and an upper guard station away from cell levers.
        bench(c-4,1,cellFront+3,"west");bench(c+4,1,cellFront+3,"east");
        p(c-jamb+1,6,rear-1,"lectern[facing=east]");
        p(c+jamb-1,6,rear-1,"barrel");p(c+jamb-1,7,rear-1,"lantern");
        for(int x=left-1;x<=right+1;x++){
            int dx=Math.abs(x-c);
            int y=dx<=jamb?13+(jamb-dx):10+(outer+1-dx)/2;
            for(int z=cellFront-1;z<=rear+1;z++){
                // At the narrowest sites the projecting eave meets the corner tower,
                // not the cell wall. Leave the tower's lantern plinth intact.
                if(compact&&dx==outer+1&&z>=l-6&&(x<=5||x>=w-6))continue;
                boolean skylight=dx==4&&z>cellFront+5&&z<rear-4&&z%7<=1;
                p(x,y,z,dx==0?COPPER:skylight?"glass":stairs("deepslate_tile",x<c?"east":"west"));
            }
            for(int z:new int[]{cellFront,rear})for(int gy=11;gy<y;gy++)
                p(x,gy,z,dx==0?beam("y"):dx<=3&&gy>12&&gy<16?glazing(true):BRICK);
        }
        // An extra solid fascia under the roof where overhang meets the side wall.
        for(int z=cellFront;z<=rear;z++)for(int x:new int[]{left,right})p(x,10,z,SLATE);
        for(int z:new int[]{cellFront+4,rear-3})for(int x:new int[]{c-7,c+7}){
            pillar(x,13,15,z,BRICK);p(x,16,z,"brick_slab[type=top]");
        }
    }

    private void cell(int side,int a,int b,int y0,int bay) {
        int jamb=c+side*this.jamb, shell=c+side*outer, dz=(a+b)/2;
        String hallFace=side<0?"east":"west";
        for(int z=a;z<b;z++){
            if(z==dz)door(jamb,y0,z,"iron",hallFace,side<0?"right":"left");
            for(int y=y0;y<=y0+3;y++){
                if(z==dz&&y<=y0+1)continue;
                p(jamb,y,z,z==a?BASE:y==y0+3?beam("z"):z==dz?CARVED:masonry(jamb,y,z));
            }
        }
        for(int i=1;i<=5;i++)pillar(jamb+side*i,y0,y0+3,a, i==1?BASE:ASHLAR);
        // This wall lever powers the solid jamb next to the iron door's upper half.
        p(jamb-side,y0+1,dz-1,"lever[face=wall,facing="+hallFace+",powered=false]");
        for(int y=y0+2;y<=y0+3;y++)p(shell,y,dz,grille(false));
        bed(shell-side,y0,a+1,y0==1?(bay%2==0?"gray":"red"):(bay%2==0?"brown":"light_gray"));
        p(shell-side,y0,b-1,"barrel[facing=up]");
        p(shell-2*side,y0,b-1,"cauldron");
        bench(shell-3*side,y0,a+1,side<0?"west":"east");
        p(shell-3*side,y0+2,b-1,"wall_torch[facing=north]");
        p(shell-3*side,y0+2,b,"polished_andesite");
        p(jamb+2*side,y0,a+1,bay%2==0?"brown_carpet":"gray_carpet");
    }
}
