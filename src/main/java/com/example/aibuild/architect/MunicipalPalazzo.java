package com.example.aibuild.architect;

/** A north-facing civic palazzo. Local coordinates keep the accessible public route on one datum. */
final class MunicipalPalazzo {
    @FunctionalInterface interface Writer { void put(int x,int y,int z,String block); }
    private final Writer out;
    private MunicipalPalazzo(Writer out){this.out=out;}
    static void build(Writer out){
        var s=new MunicipalPalazzo(out);
        s.piazza(); s.shell(); s.loggia(); s.roof(); s.campanile(); s.serviceHall(); s.council();
    }
    private void p(int x,int y,int z,String material){out.put(x,y,z,material);}
    private void line(int x0,int y,int z0,int x1,int z1,String m){
        for(int x=x0;x<=x1;x++)for(int z=z0;z<=z1;z++)p(x,y,z,m);
    }
    private void col(int x,int lo,int hi,int z,String m){for(int y=lo;y<=hi;y++)p(x,y,z,m);}
    private static String stair(String material,String facing){
        return material+"_stairs[facing="+facing+"]";
    }
    private static String corbel(String facing){
        return "quartz_stairs[facing="+facing+",half=top]";
    }
    private static final String MARBLE="smooth_quartz", TRIM="quartz_block", PLINTH="polished_andesite",
        ASHLAR="quartz_bricks", TIMBER="dark_oak_planks", CARVED="chiseled_quartz_block",
        BRASS="raw_gold_block", GREEN="waxed_oxidized_cut_copper", FLUTE="quartz_pillar[axis=y]";
    private void door(int x,int y,int z,String facing,String hinge){
        String props="dark_oak_door[facing="+facing+",hinge="+hinge+",half=";
        p(x,y,z,props+"lower]");p(x,y+1,z,props+"upper]");
    }
    private void lantern(int x,int y,int z){p(x,y,z,"lantern[hanging=true]");}
    private void cypress(int x,int z,int height){
        p(x,0,z,"rooted_dirt");col(x,1,2,z,"spruce_log");
        for(int y=2;y<=height;y++){
            p(x,y,z,"spruce_leaves[persistent=true]");
            if(y<=height-2)for(int[] off:new int[][]{{-1,0},{1,0},{0,-1},{0,1}})
                p(x+off[0],y,z+off[1],"spruce_leaves[persistent=true]");
        }
    }
    private void piazza(){
        for(int x=0;x<33;x++)for(int z=0;z<31;z++){
            boolean border=x==0||x==32||z==0||z==30;
            boolean inlay=z<=8&&(x==12||x==20||z==2);
            p(x,0,z,border?"stone_bricks":inlay?"polished_diorite":(x+z)%6==0?"andesite":"polished_andesite");
        }
        // A rainwater basin on an inlaid plinth; players can fill the real cauldron.
        for(int x=4;x<=8;x++)for(int z=3;z<=5;z++){
            if((x==4||x==8)&&(z==3||z==5))continue;
            p(x,1,z,"smooth_quartz_slab");
        }
        p(6,1,4,"chiseled_quartz_block");p(6,2,4,"cauldron");
        cypress(2,3,5);cypress(30,4,6);
        for(int x=23;x<=26;x++)p(x,1,4,stair("spruce","south"));
        for(int x:new int[]{22,27}){p(x,1,4,"polished_diorite");p(x,2,4,"flowering_azalea_leaves[persistent=true]");}
        for(int x:new int[]{6,26})for(int z:new int[]{28}){
            p(x,1,z,ASHLAR);p(x,2,z,"flowering_azalea_leaves[persistent=true]");
        }
    }
    private void shell(){
        for(int x=3;x<=29;x++)for(int z=9;z<=26;z++){
            boolean aisle=x>=15&&x<=17, edging=x==14||x==18;
            p(x,0,z,aisle?MARBLE:edging?"polished_andesite":(x+z)%4==0?"polished_diorite":ASHLAR);
            // A real open stairwell: no landing or ceiling clips the steps.
            if(!(x>=24&&x<=26&&z>=13&&z<=18))p(x,6,z,"stripped_spruce_wood");
            if(x!=3&&x!=29&&z!=9&&z!=26)continue;
            boolean end=z==9||z==26, corner=(x==3||x==29)&&end;
            int bay=end?x:z;
            boolean window=end?(bay==6||bay==7||bay==11||bay==12||bay==20||bay==21||bay==25||bay==26):
                (bay==12||bay==13||bay==17||bay==18||bay==22||bay==23);
            for(int y=1;y<=11;y++){
                if(z==9&&(x==15||x==16)&&y<=2){if(y==1)door(x,y,z,"north",x==15?"left":"right");continue;}
                boolean glazing=window&&(y==2||y==3||y==8||y==9||y==10);
                // Rusticated quartz below, calm marble above, with a directional stringcourse.
                String course=end?"quartz_pillar[axis=x]":"quartz_pillar[axis=z]";
                String mat=corner?(y==5||y==7||y==11?CARVED:y%2==0?TRIM:FLUTE):
                    y==1?PLINTH:y==5||y==7||y==11?course:
                    glazing?(end?"light_blue_stained_glass_pane[east=true,west=true]":"light_blue_stained_glass_pane[north=true,south=true]"):
                    y<=4?ASHLAR:MARBLE;
                p(x,y,z,mat);
            }
            int ox=x,oz=z;if(end)oz+=z==9?-1:1;else ox+=x==3?-1:1;
            if((window||corner)&&!(z==9&&x>=9&&x<=23)){
                for(int y:new int[]{1,7,11})p(ox,y,oz,y==7?"smooth_quartz_slab[type=top]":"quartz_slab[type=top]");
                if(corner){for(int y=2;y<=10;y++)p(ox,y,oz,y==6?CARVED:y%2==0?TRIM:FLUTE);}
            }
        }
        // Blue-green shutters echo the patinated copper and help the glazing read against the marble.
        for(int z:new int[]{8,27})for(int x:new int[]{5,8,10,13,19,22,24,27}){
            for(int y:new int[]{8,9})p(x,y,z,"warped_trapdoor[open=true,facing="+(z==8?"north":"south")+"]");
        }
    }
    private void loggia(){
        for(int x=9;x<=23;x++)for(int z=5;z<=8;z++)p(x,5,z,"smooth_quartz");
        for(int x:new int[]{10,14,18,22}){
            p(x,1,5,"chiseled_quartz_block");col(x,2,3,5,FLUTE);p(x,4,5,"chiseled_quartz_block");
            if(x<22)p(x+1,4,5,corbel("west"));
            if(x>10)p(x-1,4,5,corbel("east"));
            p(x,6,5,CARVED);p(x,7,5,"smooth_quartz_slab");
        }
        for(int x=10;x<=22;x++)if(x%4!=2)p(x,6,5,"diorite_wall[east=low,west=low,up=false]");
        for(int x:new int[]{9,23})for(int z=6;z<=7;z++)p(x,6,z,"diorite_wall[north=low,south=low,up=false]");
        for(int x:new int[]{12,20})lantern(x,4,7);
        // Pair of civic standards on the balcony, never in the walking line.
        for(int x:new int[]{10,22}){p(x,6,6,TRIM);p(x,7,6,"cyan_banner[rotation=8]");}
    }
    private void roof(){
        for(int x=2;x<=30;x++)for(int z=8;z<=27;z++){
            int west=x-2,east=30-x,north=z-8,south=27-z,in=Math.min(Math.min(west,east),Math.min(north,south));
            int rise=Math.min(5,in),y=12+rise;
            String facing=in==north?"south":in==south?"north":in==west?"east":"west";
            // Keep the silhouette light; use slim stone-gray shadow lines at the drip edge and upper course.
            String tile=in==0?"polished_diorite":in==3?"quartz":"smooth_quartz";
            p(x,y,z,in>=5?(in==5?ASHLAR:"smooth_quartz_slab"):stair(tile,facing));
            if(in>0&&in<=5)p(x,y-1,z,in==5?ASHLAR:MARBLE);
        }
        // Two small dormers break the long roof plane; chiseled quartz gables and leaded windows face the square.
        for(int cx:new int[]{8,24}){
            for(int x=cx-2;x<=cx+2;x++){
                int q=2-Math.abs(x-cx);
                for(int z=10;z<=14;z++){
                    p(x,15+q,z,q==2?"waxed_weathered_cut_copper_slab":stair("quartz",x<cx?"east":"west"));
                    if(z==10&&q>0)for(int y=14;y<15+q;y++)p(x,y,z,x==cx&&y==15?"light_blue_stained_glass":CARVED);
                }
            }
        }
        for(int x:new int[]{5,27}){
            col(x,12,15,22,ASHLAR);p(x,16,22,TRIM);p(x,17,22,"flower_pot");
        }
        // A stepped ridge with an oxidized copper ridge cap.
        for(int x=9;x<=23;x++)for(int z=15;z<=20;z++){
            int e=Math.min(Math.min(x-9,23-x),Math.min(z-15,20-z));
            p(x,18+e,z,e<2?stair(e==0?"quartz":"smooth_quartz",Math.min(x-9,23-x)<Math.min(z-15,20-z)?(x<16?"east":"west"):(z<18?"south":"north")):"waxed_weathered_cut_copper_slab");
        }
    }
    private void campanile(){
        // Square clock stage above the facade, an open bell stage, copper cap, and gilt finial.
        for(int x=13;x<=19;x++)for(int z=8;z<=14;z++){
            boolean edge=x==13||x==19||z==8||z==14;
            boolean corner=(x==13||x==19)&&(z==8||z==14);
            if(edge)for(int y=12;y<=16;y++)p(x,y,z,corner?FLUTE:y==16?CARVED:MARBLE);
            p(x,17,z,"smooth_quartz");
            if(corner){col(x,18,19,z,FLUTE);p(x,20,z,CARVED);}
            p(x,21,z,GREEN);
        }
        // Four ivory clock faces, each with discrete hour markers and raised contrasting hands.
        for(int t=-2;t<=2;t++)for(int v=-2;v<=2;v++){
            if(Math.abs(t)==2&&Math.abs(v)==2)continue;
            String m=t==0&&v>=0||t==1&&v==0?"polished_blackstone":(Math.abs(v)==2&&t==0||Math.abs(t)==2&&v==0)?BRASS:"smooth_quartz";
            p(16+t,14+v,7,m);p(16-t,14+v,15,m);p(12,14+v,11-t,m);p(20,14+v,11+t,m);
        }
        line(13,20,11,19,11,"stripped_dark_oak_log[axis=x]");
        p(16,19,11,"bell[attachment=ceiling,facing=north]");
        for(int x=12;x<=20;x++)for(int z=7;z<=15;z++){
            int d=Math.max(Math.abs(16-x),Math.abs(11-z));
            p(x,d>=3?21:d>=1?22:23,z,d>=3?"waxed_weathered_cut_copper_slab":GREEN);
        }
        p(16,24,11,"lightning_rod[facing=up]");
    }
    private void serviceHall(){
        // Two front offices: allow visitors to approach counters, and clerks to walk around them.
        for(int x:new int[]{5,6,7,8,9,19,20,21}){
            boolean registry=x<10;
            p(x,1,15,x==6?"cartography_table":x==20?"crafting_table":TIMBER);
            if(x==5||x==19)p(x,2,15,"flower_pot");
            if(x==9||x==21)p(x,2,15,"lantern");
            p(x,0,14,registry?"green_terracotta":"cyan_terracotta");
        }
        for(int x:new int[]{6,20})p(x,1,17,stair("spruce","south"));
        for(int x:new int[]{5,7,9})p(x,1,11,stair("birch","north"));
        // A brass service bell on a desk between the two counters.
        p(12,1,15,"polished_granite");p(12,2,15,"bell[attachment=floor,facing=north]");
        line(14,1,10,17,13,"red_carpet");
        // A rear records room with real storage; rear circulation remains open to both departments.
        for(int x=4;x<=12;x++){
            if(x==8){door(x,1,19,"north","left");col(x,3,5,19,TRIM);}
            else col(x,1,5,19,x==5||x==11?"bookshelf":MARBLE);
        }
        for(int z=20;z<=25;z++)col(12,1,5,z,TRIM);
        for(int x=4;x<=10;x++){
            p(x,1,25,x%2==0?"barrel[facing=north]":"bookshelf");
            p(x,2,25,x%2==0?"chiseled_bookshelf[facing=north]":"bookshelf");
        }
        p(10,1,22,"lectern[facing=west]");p(4,1,22,"loom[facing=east]");p(4,2,22,"lantern");
        // Writing room: cartography and book lectern, open circulation at z20 along the archives.
        for(int x=14;x<=18;x++)p(x,1,25,x==15?"cartography_table":x==17?"barrel[facing=north]":TIMBER);
        p(14,2,25,"decorated_pot");p(18,2,25,"lantern");p(16,1,23,stair("dark_oak","north"));
        for(int x:new int[]{8,16,22})for(int z:new int[]{12,21})lantern(x,5,z);
        for(int i=0;i<6;i++){
            for(int x=24;x<=26;x++){
                // Place full risers under the tread (the open stairwell above is never capped).
                if(i>0)col(x,1,i,13+i,ASHLAR);
                p(x,1+i,13+i,stair("smooth_quartz","south"));
            }
            if(i>1){p(27,i,13+i,TRIM);p(27,i+1,13+i,"birch_fence");}
        }
        p(28,1,10,"barrel[facing=up]");p(28,2,10,"azalea_leaves[persistent=true]");
    }
    private void council(){
        // Councillors face the aisle; visitors can walk directly from the landing to either row.
        for(int z=15;z<=20;z++){
            p(11,7,z,"dark_oak_planks");p(21,7,z,"dark_oak_planks");
            if(z%2==0){
                p(9,7,z,stair("spruce","west"));p(23,7,z,stair("spruce","east"));
            }
        }
        // Symmetric green felt on desks but a narrow linen runner and individual work lights.
        line(11,8,15,11,20,"green_carpet");line(21,8,15,21,20,"green_carpet");
        line(15,7,13,17,22,"red_carpet");
        for(int x:new int[]{7,8,9,10,12,13,19,20,21,22})p(x,7,11,stair("dark_oak","north"));
        for(int x=12;x<=20;x++)p(x,7,24,x==16?"lectern[facing=north]":TIMBER);
        p(13,8,24,"lantern");p(19,8,24,"lantern");
        p(16,7,25,stair("dark_oak","south"));
        for(int x:new int[]{15,17}){p(x,7,25,"polished_andesite");p(x,8,25,"cyan_banner[rotation=8]");}
        // Raised removable rail, never closing the landing on the south side.
        for(int z=13;z<=18;z++)p(27,7,z,"birch_fence[north=true,south=true]");
        for(int x:new int[]{24,25,26})p(x,7,12,"birch_fence[east=true,west=true]");
        for(int x:new int[]{5,27}){p(x,7,24,ASHLAR);p(x,8,24,"flowering_azalea_leaves[persistent=true]");}
        // Exposed transverse roof trusses and pendant lamps.
        for(int z:new int[]{12,17,22}){
            line(4,11,z,28,z,"stripped_dark_oak_log[axis=x]");
            for(int x:new int[]{7,16,22}){p(x,10,z,"iron_bars");lantern(x,9,z);}
        }
    }
}
