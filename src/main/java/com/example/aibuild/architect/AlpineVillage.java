package com.example.aibuild.architect;

import java.util.BitSet;

/** Hand-composed alpine districts. Plan north (-Z) faces the player at the entrance. */
final class AlpineVillage {
    private static final String SNOW="snow_block", SPRUCE="spruce", DARK="dark_oak",
        PLANK="spruce_planks", TIMBER="stripped_spruce_log", STONE="stone_bricks",
        LEAF="spruce_leaves[persistent=true]", FIR="dark_oak_leaves[persistent=true]",
        AZALEA="azalea_leaves[persistent=true]", WARM="ochre_froglight[axis=y]",
        GOLD="gold_block", LANTERN="lantern", HANG="lantern[hanging=true]";
    private static final int[][] STEPS={{0,-1},{1,0},{0,1},{-1,0}};
    private static final String[] DIRECTIONS={"north","east","south","west"};

    private final int w,d,h,c,treeZ,rinkZ,radius,rx,rz,stallLane,homeOffset;
    private final boolean showcase;
    private final String[][] layer;
    private final BitSet street, hardscape;

    static void build(Design design, WinterVillage.Blocks output) {
        new AlpineVillage(design).compile(output);
    }

    private AlpineVillage(Design design) {
        w=design.width(); d=design.depth(); h=design.height(); c=w/2;
        showcase=w>=94&&d>=93;
        treeZ=showcase?d/2-1:Math.min(d-32,d/2+3);
        rinkZ=d-(showcase?20:13);
        radius=showcase?13:10;
        rx=showcase?14:11;
        rz=showcase?10:8;
        stallLane=showcase?22:15;
        homeOffset=showcase?34:27;
        layer=new String[h][w*d];
        street=new BitSet(w*d);
        hardscape=new BitSet(w*d);
    }

    private void compile(WinterVillage.Blocks out) {
        box(0,0,0,w-1,0,d-1,SNOW);
        avenues();
        entrance();
        market();
        tree();
        plazaFurniture();
        homes();
        rink();
        commons();
        mountainEdge();
        keepSnowAwayFromWarmLamps();
        for(int y=0;y<h;y++)for(int z=0;z<d;z++)for(int x=0;x<w;x++){
            String b=at(x,y,z);
            if(b!=null)out.put(x,y,z,b);
        }
    }

    private int key(int x,int z) { return z*w+x; }
    private boolean in(int x,int z) { return x>=0&&x<w&&z>=0&&z<d; }
    private String at(int x,int y,int z) { return in(x,z)&&y>=0&&y<h?layer[y][key(x,z)]:null; }
    private void p(int x,int y,int z,String block) {
        if(!in(x,z)||y<0||y>=h)throw new IllegalStateException("Alpine village outside plan: "+x+","+y+","+z);
        layer[y][key(x,z)]=block;
    }
    private void box(int x1,int y1,int z1,int x2,int y2,int z2,String block) {
        for(int y=y1;y<=y2;y++)for(int z=z1;z<=z2;z++)for(int x=x1;x<=x2;x++)p(x,y,z,block);
    }
    private boolean open(int x,int y,int z) { return at(x,y,z)==null; }
    private boolean clear(int x,int z) {
        return in(x,z)&&!street.get(key(x,z))&&open(x,1,z)&&open(x,2,z)&&open(x,3,z);
    }
    private boolean nook(int x,int z,int halfW,int halfD) {
        for(int dz=-halfD;dz<=halfD;dz++)for(int dx=-halfW;dx<=halfW;dx++)
            if(!clear(x+dx,z+dz))return false;
        return true;
    }
    private void floor(int x,int z,String block) { p(x,0,z,block);hardscape.set(key(x,z)); }
    private void way(int x,int z,String block) { floor(x,z,block);street.set(key(x,z)); }
    private static String dir(int x,int z){return x<0?"west":x>0?"east":z>0?"south":"north";}
    private static String stair(String mat,String facing){return stair(mat,facing,"bottom");}
    private static String stair(String mat,String facing,String half) {
        return mat+"_stairs[facing="+facing+",half="+half+",shape=straight,waterlogged=false]";
    }
    private static String slab(String mat,String type) { return mat+"_slab[type="+type+",waterlogged=false]"; }
    private static String trap(String wood,String facing,boolean open) {
        return wood+"_trapdoor[facing="+facing+",half=bottom,open="+open+",powered=false,waterlogged=false]";
    }
    private static String fence(String wood,boolean n,boolean e,boolean s,boolean w) {
        return wood+"_fence[north="+n+",east="+e+",south="+s+",west="+w+",waterlogged=false]";
    }
    private static String gate(String wood,String facing) {
        return wood+"_fence_gate[facing="+facing+",open=true,in_wall=false,powered=false]";
    }
    private static String snow(int layers){return "snow[layers="+layers+"]";}
    private static String axis(String block,String axis){return block+"[axis="+axis+"]";}
    private static String candle(String color,int count){return color+"_candle[candles="+count+",lit=true,waterlogged=false]";}
    private static int weave(int x,int z,int mod){return Math.floorMod(x*37+z*29+(x/3-z/4)*13,mod);}
    private static String cobbles(int x,int z,boolean edge) {
        int t=weave(x,z,17);
        return edge?(t<5?"mossy_cobblestone":t<9?"cobblestone":"andesite"):t<3?"cobblestone":t<6?STONE:t<8?"andesite":"polished_andesite";
    }

    /** Orthogonal routes use weathered blocks at the shoulders, not scattered obstacles. */
    private void path(int x1,int z1,int x2,int z2,int half) {
        if(x1!=x2&&z1!=z2)throw new IllegalArgumentException("Split village paths into orthogonal legs");
        for(int z=Math.min(z1,z2)-(z1==z2?half:0);z<=Math.max(z1,z2)+(z1==z2?half:0);z++)
            for(int x=Math.min(x1,x2)-(x1==x2?half:0);x<=Math.max(x1,x2)+(x1==x2?half:0);x++){
                if(!in(x,z))continue;
                int offset=x1==x2?Math.abs(x-x1):Math.abs(z-z1);
                way(x,z,cobbles(x,z,half>1&&offset==half));
            }
    }

    private void avenues() {
        path(c,0,c,treeZ-radius+2,2);
        for(int x=c-2;x<=c+2;x++)way(x,0,"polished_andesite");
        int end=showcase?41:33, fore=showcase?7:6;
        path(c-stallLane,fore,c+stallLane,fore,1);
        path(c-stallLane,end,c+stallLane,end,1);
        for(int side:new int[]{-1,1}) {
            int x=c+side*stallLane;
            path(x,fore,x,end,showcase?2:1);
            path(x,end,c+side*(radius-2),end,1);
            path(c+side*(radius-2),end,c+side*(radius-2),treeZ+1,1);
        }
        // The tree's setting is an octagonal cobbled square with a medallion and
        // continuous, three-block ring, not a circle of props around a flat base.
        for(int dz=-radius;dz<=radius;dz++)for(int dx=-radius;dx<=radius;dx++) {
            double r=Math.hypot(dx,dz);
            if(r>radius+.15)continue;
            boolean ring=r>=radius-3.3;
            String tile=r>=radius-.9?STONE:
                (Math.abs(dx)==Math.abs(dz)&&r<radius-3?"chiseled_stone_bricks":cobbles(c+dx,treeZ+dz,false));
            if(ring)way(c+dx,treeZ+dz,tile);else floor(c+dx,treeZ+dz,tile);
        }
        path(c,treeZ+radius-1,c,rinkZ-rz-1,1);
        path(c,rinkZ+rz+1,c,d-1,1);
    }

    private void entrance() {
        int z=3;
        for(int s:new int[]{-1,1}){
            int x=c+s*5;
            for(int dz=-1;dz<=1;dz++)for(int dx=-1;dx<=1;dx++)
                floor(x+dx,z+dz,dx==0&&dz==0?"chiseled_stone_bricks":STONE);
            box(x,1,z,x,2,z,"cobblestone");
            box(x,3,z,x,7,z,TIMBER);
            p(x,4,z-1,trap(DARK,"north",true));
            p(x,2,z+1,trap(SPRUCE,"south",true));
            p(x-s,5,z,stair(DARK,dir(-s,0),"top"));
            p(x-s,6,z,TIMBER);
            p(x+s,6,z,stair(SPRUCE,dir(-s,0)));
            p(x-s,4,z,HANG);
            p(x,8,z,slab(DARK,"bottom"));
            p(x,9,z,snow(2));
            p(x+s,1,z-1,"stripped_dark_oak_wood"); // a crate silhouette, not an inventory
            p(x+s,2,z-1,"red_carpet");
            candyCane(c+s*8,5,s);
        }
        box(c-5,7,z,c+5,7,z,axis(TIMBER,"x"));
        for(int dx=-4;dx<=4;dx++){
            p(c+dx,8,z,dx==0?STONE:slab(DARK,"double"));
            p(c+dx,9,z,(dx%2==0)?snow(3):snow(1));
            p(c+dx,7,z-1,dx%3==0?"red_wool":LEAF);
        }
        for(int y=7;y<=11;y++)for(int dx=-2;dx<=2;dx++) {
            int r=dx*dx+(y-9)*(y-9);
            if(r>=3&&r<=5)p(c+dx,y,z-1,dx==0&&y==7?"red_wool":LEAF);
        }
        p(c,9,z-1,GOLD);
        p(c,10,z,LEAF);
        p(c,11,z,"red_wool");
        p(c,6,z,HANG);
    }

    /** Sixteen individual storefronts. Merchandise and crest guide the palette, roof and displays. */
    private record Vendor(String awning,String edge,String wood,String worktop,String crest,
                          String left,String right,String back,String side,int roof) {}
    private static final Vendor[] VENDORS={
        // Front, counter and rear shelves have distinct stock and supports.
        new Vendor("red","white",SPRUCE,"bricks","honeycomb_block","cake[bites=2]","flower_pot","hay_block",candle("white",2),0), // gingerbread
        new Vendor("green","yellow",DARK,"cut_copper","yellow_wool",candle("yellow",3),candle("red",2),"waxed_cut_copper",candle("lime",3),1), // chandler
        new Vendor("green","white",SPRUCE,"moss_block","flowering_azalea_leaves[persistent=true]","azalea","flowering_azalea","spruce_sapling","moss_block",2), // fir nursery
        new Vendor("magenta","white",DARK,"chiseled_quartz_block","amethyst_block","amethyst_cluster[facing=up]","purple_stained_glass",GOLD,"amethyst_block",1), // jeweller
        new Vendor("orange","white",SPRUCE,"cartography_table","red_glazed_terracotta[facing=north]","carved_pumpkin[facing=north]","redstone_lamp","bookshelf","yellow_terracotta",3), // maps and winter produce
        new Vendor("yellow","white",DARK,"cut_sandstone","orange_terracotta","honey_block","honeycomb_block","waxed_copper_block","flower_pot",0), // preserves
        new Vendor("red","yellow",DARK,"dark_oak_planks","bookshelf","bookshelf","cartography_table","bookshelf","red_carpet",2), // bookbinder
        new Vendor("cyan","white",SPRUCE,"prismarine_bricks","cyan_stained_glass","end_rod[facing=up]","light_blue_stained_glass","sea_lantern","cyan_stained_glass",3), // glassmaker
        new Vendor("red","white",DARK,"polished_granite","brown_terracotta","flower_pot","brown_mushroom","white_carpet","brown_glazed_terracotta[facing=north]",1), // hot chocolate
        new Vendor("green","white",SPRUCE,"stripped_birch_wood","blue_wool","red_concrete","blue_concrete","yellow_wool","target",0), // wooden toys
        new Vendor("red","yellow",DARK,"cut_sandstone","gold_block","lime_stained_glass","red_stained_glass","amethyst_block",candle("white",3),2), // tree ornaments
        new Vendor("orange","white",SPRUCE,"smooth_sandstone","terracotta","cake","cake[bites=3]","hay_block","flower_pot",3), // baked goods
        new Vendor("green","yellow",DARK,"polished_granite","jack_o_lantern[facing=north]","red_mushroom","red_terracotta","hay_block","honeycomb_block",1), // winter food
        new Vendor("red","white",SPRUCE,"red_terracotta","magenta_glazed_terracotta[facing=north]","white_carpet","green_carpet","white_wool","red_wool",2), // ribbons
        new Vendor("cyan","white",DARK,"prismarine_bricks","white_glazed_terracotta[facing=north]","blue_ice","cyan_stained_glass","quartz_block","white_carpet",0), // ice carver
        new Vendor("green","yellow",SPRUCE,"polished_andesite","moss_block","flowering_azalea","azalea","spruce_sapling","red_mushroom",3), // wreath maker
    };

    private void market() {
        int[] rows=showcase?new int[]{-27,-17,17,27}:new int[]{-19,-11,11,19};
        int[] slots=showcase?new int[]{11,19,27,35}:new int[]{10,16,22,28};
        for(int row=0;row<rows.length;row++)for(int i=0;i<4;i++){
            int z=slots[i]+(showcase&&(row==1||row==3)&&i%2==1?1:0);
            stall(c+rows[row],z,row%2==0?1:-1,VENDORS[row*4+i],row*4+i);
        }
        nutcracker(c-4,13,false);
        nutcracker(c+4,13,true);
        festoon(c,17,5,false);
        festoon(c,showcase?33:27,5,true);
        for(int side:new int[]{-1,1}){
            // Two little chains of light on the long market lanes, above headroom.
            for(int z:showcase?new int[]{15,31}:new int[]{13,25})lightSpan(c+side*stallLane,z,3,SPRUCE);
        }
    }

    private void stall(int x,int z,int f,Vendor v,int id) {
        String wood=v.wood(), boards=wood+"_planks", cloth=v.awning()+"_wool", bright=v.edge()+"_wool";
        String log=wood.equals(DARK)?"stripped_dark_oak_log":TIMBER;
        String fore=dir(f,0), back=dir(-f,0);
        for(int a=-2;a<=2;a++)for(int k=-2;k<=2;k++)floor(x+a*f,z+k,(a==-2||k==2||k==-2)?boards:PLANK);
        // Inset side panels, a buttressed sill and a three-block service opening.
        for(int a:new int[]{-2,2})for(int k:new int[]{-2,2}){
            p(x+a*f,1,z+k,STONE);
            box(x+a*f,2,z+k,x+a*f,4,z+k,log);
            p(x+a*f,2,z+k+(k<0?-1:1),trap(wood,dir(0,k),true));
        }
        for(int k=-1;k<=1;k++){
            p(x+2*f,1,z+k,k==0?v.worktop():boards);
            p(x-2*f,1,z+k,k==0?STONE:boards);
            p(x-2*f,2,z+k,k==0?"orange_stained_glass":boards);
            p(x-2*f,3,z+k,k==0?"orange_stained_glass":log);
            p(x+2*f,4,z+k,axis(log,"z"));
            p(x-2*f,4,z+k,axis(log,"z"));
            p(x-3*f,2,z+k,k==0?slab(wood,"top"):trap(wood,back,true));
        }
        p(x+2*f,2,z-1,orient(v.left(),fore));
        p(x+2*f,2,z+1,orient(v.right(),fore));
        p(x-f,1,z+1,v.worktop());
        p(x-f,2,z+1,orient(v.back(),fore));
        p(x-2*f,1,z-1,boards);
        p(x-f,1,z-1,stair(wood,back));
        p(x+f,1,z+(id%2==0?2:-2),v.worktop());
        p(x+f,2,z+(id%2==0?2:-2),orient(v.side(),dir(0,id%2==0?1:-1)));

        // Four canopy profiles: ridge, layered mansard, asymmetric tent and timber gable.
        for(int a=-3;a<=3;a++)for(int k=-2;k<=2;k++) {
            int y;
            String m;
            switch(v.roof()){
                case 0 -> {y=4+(Math.abs(a)<=1?1:0);m=(k+2)%2==0?cloth:bright;}
                case 1 -> {y=4+(Math.abs(a)<=1?1:0)+(a==0?1:0);m=Math.abs(a)==3?stair(wood,dir(-a*f,0)):k==0||k==2?bright:cloth;}
                case 2 -> {y=a<=-1?5:4;m=a==0||a==3?(k%2==0?bright:cloth):cloth;}
                default -> {y=4+(2-Math.abs(k));m=Math.abs(k)==2?stair(wood,dir(0,-k)):Math.abs(a)==3?bright:cloth;}
            }
            p(x+a*f,y,z+k,m);
            if(y>4&&open(x+a*f,y-1,z+k))p(x+a*f,y-1,z+k,slab(wood,"bottom"));
            if((Math.abs(a)<2&&Math.abs(k)==1&&Math.floorMod(id+a+k,3)==0)||(a==0&&k==0)){
                if(open(x+a*f,y+1,z+k))p(x+a*f,y+1,z+k,snow(a==0?4:2));
            }
        }
        // Lit service awning, wreath with shop-specific emblem, back icicles.
        p(x+3*f,4,z,cloth);
        p(x+3*f,3,z,HANG);
        p(x+3*f,4,z-2,bright);
        p(x+3*f,4,z+2,bright);
        p(x+3*f,3,z-2,LEAF);
        p(x+3*f,3,z+2,FIR);
        p(x+2*f,5,z-1,LEAF);
        p(x+2*f,5,z+1,AZALEA);
        if(open(x+2*f,5,z))p(x+2*f,5,z,boards);
        p(x+2*f,6,z,orient(v.crest(),fore));
        p(x+2*f,7,z,snow(2));
        int icicle=z+(id%2==0?-2:2);
        int underside=open(x-3*f,4,icicle)?4:3;
        p(x-3*f,underside,icicle,"pointed_dripstone[vertical_direction=down,thickness=tip,waterlogged=false]");
        // The two side elevations alternate slatted storage and a timber sill.
        int k=id%2==0?-2:2;
        p(x-2*f,3,z+k,axis(log,"x"));
        p(x-f,2,z+k,trap(wood,dir(0,k),true));
        p(x+f,4,z+k,stair(wood,fore,"top"));
    }
    private static String orient(String block,String facing) {
        return block.replace("facing=north","facing="+facing);
    }

    private int treeBase() { return 5; }
    private int treeTop() { return h-7; }
    private double bough(double angle,double y) {
        double t=Math.max(0,Math.min(1,(y-treeBase())/(treeTop()-treeBase())));
        double size=Math.min(showcase?13:10.4,Math.max(6.5,(h-10)*.34));
        double whorl=t*(showcase?7.1:6.4);
        double fr=whorl-Math.floor(whorl);
        double lobe=.12*Math.cos(5*angle+.74*Math.floor(whorl))+.08*Math.sin(3*angle-1.1*whorl);
        return Math.max(0.5,size*Math.pow(1-t,.91)*(.91-.27*fr+lobe)+.45);
    }
    private int lean(int y) {
        double t=(y-treeBase())/(double)(treeTop()-treeBase());
        return t<.15||t>.91?0:(int)Math.round(Math.sin(t*Math.PI*2)*1.15);
    }

    private void tree() {
        int lo=treeBase(), hi=treeTop();
        box(c-1,1,treeZ-1,c+1,lo,treeZ+1,axis("spruce_log","y"));
        for(int y=lo;y<=hi;y++){
            int cx=c+lean(y);
            p(cx,y,treeZ,axis("spruce_log","y"));
            if(open(cx,y-1,treeZ))p(cx,y-1,treeZ,axis("spruce_log","y"));
            int extent=showcase?17:14;
            for(int dz=-extent;dz<=extent;dz++)for(int dx=-extent;dx<=extent;dx++){
                double a=Math.atan2(dz,dx), r=Math.hypot(dx,dz), edge=bough(a,y);
                if(r>edge||r<1||(r>2.4&&r<edge-2.4&&dx!=0&&dz!=0&&Math.abs(dx)!=Math.abs(dz)))continue;
                double band=(y-lo)/(double)(hi-lo);
                String leaf=r<edge-1.65||Math.cos(a*3+band*12)<-.78?FIR:
                    Math.cos(a*5-band*9)>.85&&r>edge-1.05?AZALEA:LEAF;
                if(open(cx+dx,y,treeZ+dz))p(cx+dx,y,treeZ+dz,leaf);
            }
        }
        // Snow drapes over the upward-facing tips of several authored branch fans.
        for(int y=lo+1;y<hi-1;y++)for(int dx=-15;dx<=15;dx++)for(int dz=-15;dz<=15;dz++){
            int x=c+lean(y)+dx,z=treeZ+dz;
            String leaf=at(x,y,z);
            if(leaf==null||!leaf.contains("_leaves")||!open(x,y+1,z))continue;
            double a=Math.atan2(dz,dx), r=Math.hypot(dx,dz), b=bough(a,y);
            if(r>b*.68&&r<b-.2&&Math.cos(a*3+y*.57)>.63&&Math.sin(a*5-y*.24)>.08)p(x,y+1,z,snow(2+weave(dx,dz,3)));
        }
        // A continuous golden garland follows the irregular envelope. Lights are spaced
        // along the strand; ribbons and baubles get their own positions on the whorls.
        int samples=(hi-lo)*11, knot=0, lastX=Integer.MIN_VALUE,lastY=-1,lastZ=-1;
        for(int i=0;i<=samples;i++){
            double t=(double)i/samples, a=1.35+t*Math.PI*2*(showcase?3.65:3.1);
            double level=lo+1+t*(hi-lo-2);
            int y=(int)Math.round(level), cx=c+lean(y);
            double r=bough(a,y)-.25;
            int x=cx+(int)Math.round(Math.cos(a)*r), z=treeZ+(int)Math.round(Math.sin(a)*r);
            if(x==lastX&&y==lastY&&z==lastZ||x==cx&&z==treeZ)continue;
            lastX=x;lastY=y;lastZ=z;
            String garland=knot%9==0?WARM:knot%11<2?GOLD:knot%4==0?"yellow_stained_glass":"honeycomb_block";
            knot++;
            if(knot%7==0)continue; // break the heavy ribbon at the branch tips
            branchTo(x,y,z);
            p(x,y,z,garland);
        }
        int groups=showcase?7:6;
        for(int band=0;band<groups;band++){
            int y=lo+1+(hi-lo-4)*band/groups;
            double offset=.27+band*.83;
            for(int arm=0;arm<5;arm++){
                double a=offset+arm*2*Math.PI/5, r=bough(a,y)+.32;
                int x=c+lean(y)+(int)Math.round(r*Math.cos(a)),z=treeZ+(int)Math.round(r*Math.sin(a));
                String[] glass={"red_stained_glass","purple_stained_glass","cyan_stained_glass","orange_stained_glass","lime_stained_glass"};
                String[] wraps={"red_wool","purple_wool","cyan_wool","orange_wool","green_wool"};
                int tone=(arm+band*2)%glass.length;
                branchTo(x,y,z);
                p(x,y,z,wraps[tone]);
                int e=Math.abs(Math.cos(a))>=Math.abs(Math.sin(a))?(Math.cos(a)>0?1:-1):0;
                int s=e==0?(Math.sin(a)>0?1:-1):0;
                p(x+e,y,z+s,glass[tone]);
                if(open(x+e,y+1,z+s))p(x+e,y+1,z+s,arm%2==0?WARM:"yellow_wool");
                if(band<4&&arm%2==0&&open(x,y-1,z))p(x,y-1,z,wraps[tone]);
            }
        }
        for(int y=h-8;y<=h-4;y++)p(c,y,treeZ,y==h-8?"red_wool":GOLD);
        String[] star={"...#...","..###..","#######",".#####.","..###..",".##.##.",".#...#."};
        for(int row=0;row<star.length;row++)for(int col=0;col<7;col++)if(star[row].charAt(col)=='#') {
            int y=h-1-row, k=col-3;
            String mat=row==3&&k==0?WARM:GOLD;
            p(c+k,y,treeZ,mat);p(c,y,treeZ+k,mat);
            if(row>=3&&row<=4&&Math.abs(k)<=1)p(c+k,y,treeZ+1,GOLD);
        }
    }

    /** Furnishing put on a curved branch still needs a physical attachment. */
    private void branchTo(int x,int y,int z) {
        int cx=c+lean(y);
        for(int u=x,v=z;u!=cx||v!=treeZ;){
            if(open(u,y,v))p(u,y,v,LEAF);
            if(Math.abs(u-cx)>=Math.abs(v-treeZ))u+=Integer.compare(cx,u);
            else v+=Integer.compare(treeZ,v);
        }
    }

    private void plazaFurniture() {
        for(int s:new int[]{-1,1}){
            int x=c+s*4, z=treeZ+3;
            gift(x,z,"red",s,true);gift(x+s,z-2,"green",s,false);
            gift(x,z-6,"blue",s,false);gift(x-s*2,z-7,"purple",s,true);
            if(clear(x+s,z-4)){p(x+s,1,z-4,STONE);p(x+s,2,z-4,LANTERN);}
            for(int zz:new int[]{treeZ-1,treeZ,treeZ+1}){
                int xx=c+s*(radius-4);
                if(clear(xx,zz))p(xx,1,zz,stair(SPRUCE,dir(-s,0)));
            }
        }
        for(int x:new int[]{c-3,c+3}){
            if(clear(x,treeZ+4)){p(x,1,treeZ+4,slab(DARK,"bottom"));p(x,2,treeZ+4,"red_carpet");}
        }
    }

    private void festoon(int x,int z,int half,boolean green) {
        for(int s:new int[]{-1,1}){
            int pole=x+s*half;
            floor(pole,z,"chiseled_stone_bricks");
            box(pole,1,z,pole,5,z,TIMBER);
            p(pole,6,z,slab(DARK,"double"));
            p(pole,7,z,snow(3));
            p(pole,3,z-1,trap(SPRUCE,"north",true));
        }
        for(int k=-half;k<=half;k++){
            p(x+k,6,z,axis(TIMBER,"x"));
            int y=Math.abs(k)>=3?6:5;
            if(Math.abs(k)<half){
                p(x+k,y,z-1,k==0?GOLD:Math.abs(k)==2?(green?"green_wool":"red_wool"):LEAF);
                if(k%3==0)p(x+k,y-1,z-1,HANG);
            }
        }
        p(x,5,z,WARM);
        p(x,4,z,HANG);
    }

    private void lightSpan(int x,int z,int half,String wood) {
        for(int s:new int[]{-1,1}){
            int pole=x+s*half;
            if(!clear(pole,z))continue;
            p(pole,1,z,"chiseled_stone_bricks");
            box(pole,2,z,pole,5,z,TIMBER);
            p(pole,6,z,snow(2));
        }
        if(open(x-half,5,z)&&open(x+half,5,z))return;
        for(int k=-half;k<=half;k++){
            int y=Math.abs(k)==half?5:4;
            if(Math.abs(k)==half){
                if(!open(x+k,y,z)&&open(x+k,4,z))p(x+k,4,z,wood+"_planks");
                continue;
            }
            p(x+k,y,z,slab(wood,"bottom"));
            if(Math.abs(k)==1)p(x+k,y-1,z,HANG);
            if(k==0)p(x,y-1,z,"red_wool");
        }
    }

    private void nutcracker(int x,int z,boolean green) {
        String coat=green?"green_concrete":"red_concrete", cap=green?"red_carpet":"yellow_carpet";
        floor(x,z,"chiseled_stone_bricks");
        p(x,1,z,"polished_blackstone_bricks");
        p(x,2,z,coat);p(x,3,z,coat);
        p(x,3,z-1,"polished_blackstone_button[face=wall,facing=north]");
        for(int s:new int[]{-1,1}){p(x+s,2,z,"white_wool");p(x+s,3,z,s>0&&green?"green_wool":"yellow_wool");}
        p(x,4,z,"smooth_sandstone");p(x,4,z-1,"birch_button[face=wall,facing=north]");
        p(x,5,z,"black_concrete");p(x,6,z,cap);
    }

    private void gift(int x,int z,String color,int side,boolean pair) {
        if(!clear(x,z))return;
        p(x,1,z,color+"_concrete");p(x,2,z,color.equals("yellow")?"white_carpet":"yellow_carpet");
        if(pair&&clear(x+side,z)){
            p(x+side,1,z,color+"_wool");p(x+side,2,z,"white_carpet");
        }
    }

    private void candyCane(int x,int z,int side) {
        floor(x,z,"polished_andesite");
        for(int y=1;y<=5;y++)p(x,y,z,y%2==1?"red_wool":"white_wool");
        p(x-side,5,z,"white_wool");p(x-side*2,5,z,"red_wool");p(x-side*2,4,z,"white_wool");
        p(x+side,1,z,slab("stone_brick","bottom"));
    }

    private void snowman(int x,int z,int variant) {
        String[] scarf={"red","cyan","green","purple","orange","blue"};
        String color=scarf[Math.floorMod(variant,scarf.length)];
        String heading=variant%2==0?"north":"south";
        int s=variant%2==0?-1:1;
        p(x,1,z,SNOW);p(x,2,z,SNOW);
        p(x,3,z,"carved_pumpkin[facing="+heading+"]");
        p(x-1,2,z,fence(SPRUCE,false,true,false,false));p(x+1,2,z,fence(SPRUCE,false,false,false,true));
        p(x,2,z+s,color+"_wool");
        p(x,1,z+s,"black_carpet");
        p(x,4,z,variant%3==0?slab(DARK,"bottom"):color+"_carpet");
    }

    private void homes() {
        int first=showcase?treeZ-3:treeZ+1, last=showcase?d-23:treeZ+21;
        int[] rows={first,(first+last)/2,last};
        for(int side:new int[]{-1,1}) {
            int x=c+side*homeOffset, walkway=x-side*6;
            int start=showcase?42:33;
            path(c+side*stallLane,start,walkway,start,1);
            path(walkway,start,walkway,last+2,1);
            for(int i=0;i<rows.length;i++){
                int z=rows[i]+(showcase&&side>0&&i==1?2:0);
                path(walkway,z,x-side*4,z,0);
                igloo(x,z,-side,(side>0?3:0)+i);
            }
            int join=treeZ+3;
            path(c+side*(radius-1),join,walkway,join,0);
            if(showcase)path(c+side*(rx+4),rinkZ,walkway,rinkZ,1);
        }
    }

    private void igloo(int x,int z,int f,int id) {
        int[] radii={4,4,4,3,2,1};
        for(int dz=-4;dz<=4;dz++)for(int dx=-4;dx<=4;dx++){
            int q=dx*dx+dz*dz;
            if(q<=17)floor(x+dx,z+dz,q>=13?STONE:PLANK);
            for(int y=1;y<radii.length;y++){
                int r=radii[y];
                if(q>r*r+1||(y<4&&q<(r-1)*(r-1)))continue;
                if(y<=2&&dx*f>=2&&Math.abs(dz)<=1)continue;
                if(y==2&&Math.abs(dz)>=3&&Math.abs(dx)<=1){
                    p(x+dx,y,z+dz,id==2||id==4?"cyan_stained_glass":"light_blue_stained_glass");
                }else {
                    String material=y==1&&weave(dx,dz,9)<2?"packed_ice":y==2&&q>=15&&weave(dx+id,dz,15)<=2?"blue_ice":SNOW;
                    p(x+dx,y,z+dz,material);
                }
            }
        }
        // Recessed entry, with a separate timber face and room for two avatars to pass the threshold.
        for(int a=4;a<=5;a++){
            floor(x+a*f,z,PLANK);
            for(int k:new int[]{-1,1}){
                p(x+a*f,1,z+k,a==5?STONE:SNOW);
                p(x+a*f,2,z+k,a==5?TIMBER:SNOW);
                p(x+a*f,3,z+k,a==5?stair(DARK,dir(0,-k)):SNOW);
            }
            p(x+a*f,3,z,a==5?axis(TIMBER,"z"):SNOW);
        }
        p(x+5*f,4,z,slab(DARK,"bottom"));
        p(x+5*f,5,z,snow(2));
        p(x+4*f,4,z,LEAF);
        p(x+4*f,5,z,(id%2==0?"red":"cyan")+"_carpet");
        p(x+5*f,3,z-1,axis(TIMBER,"z"));
        p(x+6*f,4,z-1,slab(DARK,"bottom"));
        p(x+5*f,4,z-1,stair(DARK,dir(f,0),"top"));
        p(x+6*f,3,z-1,HANG);
        // Small deep window details along both side faces; the back is a service wall.
        for(int k:new int[]{-1,1}){
            p(x,1,z+4*k,"packed_ice");p(x-1,1,z+4*k,SNOW);p(x+1,1,z+4*k,SNOW);
            p(x,2,z+4*k,"light_blue_stained_glass");
            p(x,3,z+4*k,slab(SPRUCE,"top"));
            int bed=x-f*(id%2==0?1:2);
            p(bed,1,z+k*(id%2==0?2:1),id%2==0?(id<3?"red":"blue")+"_carpet":slab(DARK,"bottom"));
        }
        p(x-4*f,1,z,"packed_ice");
        p(x-4*f,2,z,"light_blue_stained_glass");
        p(x-4*f,3,z,slab(SPRUCE,"top"));
        p(x-4*f,2,z-1,trap(DARK,dir(-f,0),true));
        p(x-4*f,2,z+1,trap(DARK,dir(-f,0),true));
        for(int a=2;a<=5;a++)if(open(x-f*2,a,z+2))p(x-f*2,a,z+2,a==5?STONE:"cobblestone");
        p(x-f*2,6,z+2,slab("stone_brick","bottom"));
        p(x,0,z,"glowstone");
        p(x,3,z,HANG);
        p(x-2*f,1,z-1,id%3==0?"bookshelf":id%3==1?"cartography_table":"crafting_table");
        p(x-2*f,2,z-1,id%2==0?candle("red",2):"flower_pot");
        p(x-2*f,1,z+1,"crafting_table");
        p(x-f,1,z-2,stair(SPRUCE,"south"));
        p(x-f,1,z+2,stair(SPRUCE,"north"));
        p(x-f,1,z-1,slab(SPRUCE,"bottom"));
        p(x-f,2,z-1,slab(SPRUCE,"top"));
        if(clear(x-5*f,z+1)){
            p(x-5*f,1,z+1,axis("spruce_log","x"));
            p(x-5*f,1,z+2,axis("spruce_log","x"));
            p(x-5*f,2,z+1,snow(3));
        }
    }

    private boolean ice(int dx,int dz) {
        return Math.abs(dx)<=rx&&Math.abs(dz)<=rz&&Math.abs(dx)+Math.abs(dz)<=rx+rz-3;
    }
    private boolean board(int dx,int dz) {
        return Math.abs(dx)<=rx+1&&Math.abs(dz)<=rz+1&&Math.abs(dx)+Math.abs(dz)<=rx+rz-1&&!ice(dx,dz);
    }
    private boolean gap(int dx,int dz) {
        return Math.abs(dz)==rz+1&&Math.abs(dx)<=2||Math.abs(dx)==rx+1&&Math.abs(dz)<=1;
    }
    private boolean rail(int dx,int dz) {
        // A chamfer with stairs in the rail, not a decoration on the ice.
        return board(dx,dz)&&!gap(dx,dz)&&
            (Math.abs(dx)==rx+1||Math.abs(dz)==rz+1||Math.abs(dx)+Math.abs(dz)>=rx+rz-2);
    }

    private void rink() {
        for(int dz=-rz-1;dz<=rz+1;dz++)for(int dx=-rx-1;dx<=rx+1;dx++){
            int x=c+dx,z=rinkZ+dz;
            if(ice(dx,dz)){
                // A broad, tapered blue vein and one reflection near the skate pavilion.
                int flow=dx*2-dz+3;
                floor(x,z,Math.abs(flow)<=2&&dz<4||Math.pow(dx+4,2)+Math.pow(dz-4,2)<=5?"blue_ice":"packed_ice");
                continue;
            }
            if(!board(dx,dz))continue;
            if(gap(dx,dz)){
                way(x,z,PLANK);
                if(Math.abs(dx)==2)p(x,1,z,gate(SPRUCE,dir(0,dz)));
                continue;
            }
            floor(x,z,rail(dx,dz)?STONE:PLANK);
            if(!rail(dx,dz))continue;
            boolean pier=(Math.abs(dx)==rx+1&&Math.abs(dz)==4)||(Math.abs(dz)==rz+1&&(Math.abs(dx)==4||Math.abs(dx)==rx-2));
            if(pier){
                p(x,1,z,TIMBER);p(x,2,z,"chiseled_stone_bricks");p(x,3,z,LANTERN);
            }else p(x,1,z,fence(SPRUCE,rail(dx,dz-1),rail(dx+1,dz),rail(dx,dz+1),rail(dx-1,dz)));
        }
        for(int s:new int[]{-1,1}){
            path(c+s*(rx+1),rinkZ,c+s*(rx+5),rinkZ,1);
            // Seating, warm pier lights and intentionally large 3-wide entrance.
            int x=c+s*(rx+2);
            for(int dz:new int[]{-5,3,4})if(clear(x,rinkZ+dz))p(x,1,rinkZ+dz,stair(DARK,dir(s,0)));
        }
        int left=c-rx-5,right=c+rx+5;
        serviceKiosk(left,rinkZ-4,1,false);
        serviceKiosk(right,rinkZ+4,-1,true);
        for(int s:new int[]{-1,1}) {
            int z=rinkZ+s*(rz+2);
            // Overhead brackets at the north and south entrances leave the ice unobstructed.
            for(int k:new int[]{-3,3}) {
                int x=c+k;floor(x,z,STONE);box(x,1,z,x,4,z,TIMBER);
                p(x,5,z,snow(3));
            }
            box(c-3,4,z,c+3,4,z,axis(TIMBER,"x"));
            p(c,3,z,HANG);
            p(c-2,4,z-1,LEAF);p(c+2,4,z-1,FIR);
            p(c,4,z-1,s>0?GOLD:"light_blue_stained_glass");
        }
    }

    private void serviceKiosk(int x,int z,int face,boolean drinks) {
        if(!nook(x,z,2,2))return;
        String color=drinks?"red":"cyan", wood=drinks?DARK:SPRUCE;
        for(int dx=-2;dx<=2;dx++)for(int dz=-2;dz<=2;dz++){
            floor(x+dx,z+dz,wood+"_planks");
            if(Math.abs(dx)==2&&Math.abs(dz)==2)box(x+dx,1,z+dz,x+dx,3,z+dz,TIMBER);
            int roof=4+(Math.abs(dx)<=1?1:0);
            p(x+dx,roof,z+dz,Math.abs(dx)==2?stair(wood,dir(-dx,0)):color+"_wool");
            if(roof>4)p(x+dx,roof-1,z+dz,slab(wood,"bottom"));
            if(roof==5&&Math.abs(dx)==0)p(x+dx,6,z+dz,snow(dz<=0?4:2));
        }
        for(int k=-1;k<=1;k++){
            p(x+face*2,1,z+k,drinks?"polished_granite":"smooth_quartz");
            p(x-face*2,1,z+k,wood+"_planks");
            p(x-face*2,2,z+k,k==0?"orange_stained_glass":TIMBER);
        }
        p(x+2*face,2,z-1,drinks?"flower_pot":"light_blue_stained_glass");
        p(x+2*face,2,z+1,drinks?"cake":"end_rod[facing=up]");
        p(x+2*face,3,z,HANG);
        p(x+2*face,4,z,color+"_wool");
        p(x+2*face,5,z,drinks?"orange_terracotta":"blue_ice");
        p(x-face,1,z-1,stair(wood,dir(-face,0)));
        p(x-face,1,z+1,drinks?"bricks":"crafting_table");
        p(x-face,2,z+1,candle(drinks?"orange":"white",2));
    }

    private void commons() {
        // Storytelling groups: an arrival team, merchants' deliveries, and a warm
        // public terrace. The larger plot gets two staffed-looking timber lodges.
        if(nook(c-14,3,4,1))sleigh(c-14,3,1,false);
        if(nook(c+14,3,3,1))reindeer(c+14,3,-1);
        if(nook(c-27,22,4,2))sleigh(c-27,22,1,true);
        if(nook(c+27,17,3,2))delivery(c+27,17,-1);
        for(int s:new int[]{-1,1}){
            int x=c+s*(radius+3), z=treeZ-2;
            putSnowman(x,z,s<0?0:1);
            int backX=c+s*(showcase?rx+11:rx+7), backZ=Math.min(d-4,rinkZ+7);
            putSnowman(backX,backZ,s<0?2:3);
            if(nook(x,treeZ+5,2,1))candyCane(x,treeZ+5,s);
            int a=c+s*(radius+6);
            if(nook(a,treeZ-1,2,2))smallFir(a,treeZ-1,6,s>0);
            if(nook(c+s*7,8,1,1))signpost(c+s*7,8,s);
            if(nook(c+s*(rx+4),rinkZ-1,1,1))signpost(c+s*(rx+4),rinkZ-1,s);
        }
        int east=c+(showcase?22:14), west=c-(showcase?23:16);
        if(nook(west,treeZ+9,3,3))hearth(west,treeZ+9);
        else if(nook(west-2,treeZ+7,3,3))hearth(west-2,treeZ+7);
        if(nook(east,treeZ+8,2,2))delivery(east,treeZ+8,-1);
        if(nook(c+7,rinkZ+rz+3,3,2))hearth(c+7,rinkZ+rz+3);
        if(showcase) {
            if(nook(c-37,23,4,3))lodge(c-37,23,false);
            if(nook(c+36,26,4,3))lodge(c+36,26,true);
            if(nook(c+31,36,3,2))reindeer(c+31,36,1);
            if(nook(c-28,treeZ+4,4,2))sleigh(c-28,treeZ+4,1,true);
            if(nook(c-22,rinkZ+10,3,3))hearth(c-22,rinkZ+10);
            if(nook(c+24,rinkZ+8,4,2))sleigh(c+24,rinkZ+8,-1,false);
        }
        if(showcase)serviceDistricts();
        // Northeastern and southwestern little groves frame the sightlines. Paths
        // remain clear, and the centre is not filled with unrelated props.
        for(int[] f:new int[][]{{5,9,5},{w-6,11,7},{5,28,8},{w-6,29,5},
                {7,d-5,8},{w-8,d-6,7},{c-13,d-4,5},{c+17,d-5,6}}){
            if(nook(f[0],f[1],2,2))smallFir(f[0],f[1],f[2],true);
        }
        if(showcase)for(int[] f:new int[][]{{9,35,8},{w-10,45,7},{14,72,6},{w-10,62,9},
                {c-33,d-7,8},{c+31,d-9,9},{4,56,6},{w-6,72,6}}){
            if(nook(f[0],f[1],2,2))smallFir(f[0],f[1],f[2],true);
        }
    }

    private void serviceDistricts() {
        int west=c-homeOffset-8,east=c+homeOffset+8;
        int zWest=treeZ+5,zEast=treeZ+7;
        if(nook(west,zWest,4,4)){
            path(west+4,zWest,c-homeOffset+6,zWest,1);
            workyard(west,zWest,true);
        }
        if(nook(east,zEast,4,4)){
            path(c+homeOffset-6,zEast,east-4,zEast,1);
            workyard(east,zEast,false);
        }
        int terrace=c+rx+7,tz=treeZ+14;
        if(nook(terrace,tz,3,3)){
            path(terrace+3,tz,c+homeOffset-6,tz,1);
            hearth(terrace,tz);
            for(int side:new int[]{-1,1}){
                p(terrace+side*3,1,tz-2,"andesite_wall");
                p(terrace+side*3,2,tz-2,LANTERN);
                p(terrace+side*3,1,tz+2,"moss_block");
                p(terrace+side*3,2,tz+2,side>0?"flowering_azalea":"azalea");
            }
        }
        int copse=c-rx-7,cz=treeZ+18;
        if(nook(copse,cz,4,4)){
            path(c-homeOffset+6,cz,copse-3,cz,1);
            smallFir(copse+1,cz+1,7,true);
            smallFir(copse+3,cz-3,6,false);
            for(int k=-1;k<=1;k++)p(copse-2,1,cz+k,stair(DARK,"east"));
            p(copse-1,0,cz,"polished_andesite");
        }
    }

    private void workyard(int x,int z,boolean wood) {
        int gateSign=wood?1:-1;
        for(int dx=-4;dx<=4;dx++)for(int dz=-4;dz<=4;dz++){
            if(Math.abs(dx)+Math.abs(dz)>7)continue;
            floor(x+dx,z+dz,(Math.abs(dx)==4||Math.abs(dz)==4)?STONE:cobbles(x+dx,z+dz,false));
            boolean alongX=Math.abs(dz)==4, alongZ=Math.abs(dx)==4;
            if(!alongX&&!alongZ||dx==gateSign*4&&Math.abs(dz)<=1)continue;
            if((dx+dz)%4==0||Math.abs(dz)==3&&alongZ){
                p(x+dx,1,z+dz,axis(TIMBER,"y"));
                p(x+dx,2,z+dz,snow(2));
            }else{
                p(x+dx,1,z+dz,fence(SPRUCE,alongZ,alongX,alongZ,alongX));
                if((dx+dz)%3==0)p(x+dx,2,z+dz,snow(2));
            }
        }
        if(wood) {
            // Covered wood store and the loaded cart beside its workbench.
            for(int dx=-3;dx<=2;dx++)for(int dz=-3;dz<=-1;dz++){
                if((dx==-3||dx==2)&&(dz==-3||dz==-1)){
                    p(x+dx,1,z+dz,STONE);box(x+dx,2,z+dz,x+dx,4,z+dz,TIMBER);
                }
                p(x+dx,4,z+dz,dz==-3?stair(DARK,"north"):slab(DARK,"double"));
                if((dx+dz)%2==0)p(x+dx,5,z+dz,snow(2+weave(dx,dz,3)));
                if(dz==-3&&Math.abs(dx)<=2){
                    p(x+dx,1,z+dz,axis("spruce_log","z"));
                    p(x+dx,2,z+dz,axis("dark_oak_log","z"));
                    if(dx%2==0)p(x+dx,3,z+dz,axis("spruce_log","z"));
                }
            }
            p(x-1,3,z-1,HANG);
            p(x+2,1,z+1,"crafting_table");p(x+2,2,z+1,LANTERN);
            delivery(x-1,z+2,1);
        }else {
            // Tether rail, fur-lined sleigh, feed and a decorated little evergreen.
            reindeer(x-1,z-2,1);
            sleigh(x-1,z+2,1,false);
            p(x+3,1,z-3,"hay_block");p(x+3,2,z-3,"hay_block");
            p(x+3,1,z-2,"spruce_fence");p(x+3,2,z-2,LANTERN);
        }
    }

    private void putSnowman(int x,int z,int variant) {
        for(int[] q:new int[][]{{0,0},{-2,2},{2,2},{0,3},{0,-3}}){
            if(nook(x+q[0],z+q[1],1,1)){snowman(x+q[0],z+q[1],variant);return;}
        }
    }

    private void signpost(int x,int z,int side) {
        p(x,1,z,STONE);
        p(x,2,z,TIMBER);p(x,3,z,TIMBER);p(x,4,z,slab(DARK,"bottom"));
        if(clear(x+side,z)){
            p(x+side,3,z,axis(TIMBER,"x"));p(x+side,4,z,snow(3));
            p(x+side,3,z-1,"birch_button[face=wall,facing=north]");
        }
        p(x,5,z,snow(1));
    }

    private void sleigh(int x,int z,int facing,boolean cargo) {
        String trim=cargo?SPRUCE:DARK;
        // Bottom runners, high-curved prow, slatted rails, full pile and rope-hitch.
        for(int dz:new int[]{-1,1}){
            for(int k=-2;k<=2;k++)p(x+k*facing,1,z+dz,slab(trim,"bottom"));
            p(x+3*facing,1,z+dz,stair(trim,dir(-facing,0)));
            p(x-2*facing,2,z+dz,stair(trim,dir(facing,0),"top"));
            p(x+2*facing,2,z+dz,stair(trim,dir(-facing,0),"top"));
            for(int k=-1;k<=1;k++)p(x+k*facing,2,z+dz,trap(trim,dir(0,dz),true));
        }
        for(int k=-2;k<=2;k++)p(x+k*facing,1,z,cargo?PLANK:"red_wool");
        p(x+2*facing,2,z,stair(trim,dir(-facing,0)));
        p(x+3*facing,1,z,fence(SPRUCE,false,facing<0,false,facing>0));
        p(x-1*facing,2,z,"green_concrete");p(x-1*facing,3,z,"white_carpet");
        p(x,2,z,"red_concrete");p(x,3,z,"yellow_carpet");
        p(x+facing,2,z,"blue_wool");p(x+facing,3,z,"white_carpet");
        p(x-2*facing,2,z,LANTERN);
    }

    private void reindeer(int x,int z,int facing) {
        String fore=dir(facing,0), back=dir(-facing,0);
        for(int k:new int[]{-1,1})for(int dz:new int[]{-1,1}){
            p(x+k*facing,1,z+dz,"dark_oak_fence");
            p(x+k*facing,2,z+dz,"stripped_dark_oak_wood");
        }
        for(int k=-1;k<=1;k++)p(x+k*facing,2,z,axis(TIMBER,"x"));
        p(x-facing,3,z,stair(DARK,back));
        p(x,3,z,"spruce_planks");p(x+facing,3,z,axis(TIMBER,"y"));
        p(x+2*facing,3,z,"stripped_spruce_wood");
        p(x+2*facing,2,z,"red_wool");p(x+3*facing,3,z,stair(SPRUCE,fore));
        for(int dz:new int[]{-1,1}){
            p(x+2*facing,4,z+dz,"dark_oak_fence");
            p(x+2*facing,5,z+dz,slab(DARK,"bottom"));
            p(x+2*facing,3,z+dz,"polished_blackstone_button[face=wall,facing="+dir(0,dz)+"]");
        }
        p(x+2*facing,4,z,slab(SPRUCE,"bottom"));
    }

    private void delivery(int x,int z,int facing) {
        int near=x+facing;
        for(int k=-1;k<=1;k++)p(x+k,1,z,axis(TIMBER,"x"));
        for(int dx:new int[]{-1,1})for(int dz:new int[]{-1,1}){
            p(x+dx,1,z+dz,stair(DARK,dir(0,dz)));
            p(x+dx,2,z+dz,trap(SPRUCE,dir(0,dz),true));
        }
        p(x-1,2,z,"stripped_dark_oak_wood");
        p(x-1,3,z,trap(SPRUCE,"west",false));
        p(x+1,2,z,"orange_terracotta");
        p(x+1,3,z,"white_carpet");
        p(x,2,z,"red_concrete");p(x,3,z,"yellow_carpet");
        p(x+2*facing,1,z,fence(SPRUCE,false,facing<0,false,facing>0));
        p(near,1,z-2,axis("spruce_log","z"));p(near,2,z-2,snow(2));
    }

    private void hearth(int x,int z) {
        for(int dx=-2;dx<=2;dx++)for(int dz=-2;dz<=2;dz++)
            floor(x+dx,z+dz,cobbles(x+dx,z+dz,Math.abs(dx)==2||Math.abs(dz)==2));
        p(x,0,z,"shroomlight");p(x,1,z,candle("orange",3));
        for(int dx:new int[]{-1,1}){
            p(x+dx,1,z,stair("stone_brick",dir(-dx,0),"top"));
            p(x+dx,1,z+2,stair(DARK,"north"));
            p(x+dx,1,z-2,stair(DARK,"south"));
        }
        p(x,1,z-1,slab("stone_brick","top"));
        p(x-2,1,z,axis("spruce_log","x"));p(x-2,2,z,snow(2));
        p(x+2,1,z,"andesite_wall");p(x+2,2,z,LANTERN);
        p(x,1,z+2,slab(DARK,"bottom"));p(x,2,z+2,"red_carpet");
    }

    private void smallFir(int x,int z,int height,boolean decorated) {
        box(x,1,z,x,height-1,z,axis("spruce_log","y"));
        for(int y=2;y<height;y++){
            int r=y<4?2:y<=height-2?1:0;
            for(int dz=-r;dz<=r;dz++)for(int dx=-r;dx<=r;dx++)if((dx!=0||dz!=0)&&dx*dx+dz*dz<=r*r+1){
                p(x+dx,y,z+dz,(y+dx+dz)%4==0?FIR:LEAF);
            }
        }
        p(x,height,z,decorated?GOLD:LEAF);
        p(x-1,3,z+1,snow(3));p(x+1,3,z-1,snow(2));
        if(decorated){
            p(x-2,2,z,WARM);p(x+1,3,z+1,"red_wool");
            p(x,3,z-2,"white_carpet");
            gift(x+2,z+1,"green",-1,false);
        }
    }

    private void lodge(int x,int z,boolean right) {
        String wall=right?"light_gray_terracotta":"white_terracotta", timber=right?"stripped_dark_oak_log":TIMBER,
            wood=right?DARK:SPRUCE;
        for(int dx=-4;dx<=4;dx++)for(int dz=-3;dz<=3;dz++){
            floor(x+dx,z+dz,(Math.abs(dx)==4||Math.abs(dz)==3)?STONE:wood+"_planks");
            for(int y=1;y<=4;y++){
                if(Math.abs(dx)!=4&&Math.abs(dz)!=3)continue;
                if(dz==-3&&dx==0&&y<=2)continue;
                boolean frame=(Math.abs(dx)==4&&Math.abs(dz)==3)||y==4||Math.abs(dx)==4&&dz==0;
                boolean glaze=y==2&&(Math.abs(dz)==3&&(Math.abs(dx)==1||Math.abs(dx)==2)||Math.abs(dx)==4&&Math.abs(dz)==1);
                p(x+dx,y,z+dz,frame?timber:glaze?"orange_stained_glass":y==1?STONE:wall);
            }
        }
        for(int dx=-4;dx<=4;dx++){
            int peak=9-Math.abs(dx);
            for(int dz=-3;dz<=3;dz++){
                p(x+dx,peak,z+dz,dx==0?slab(wood,"double"):stair(wood,dir(-dx,0)));
                if(peak>5)p(x+dx,peak-1,z+dz,slab(wood,"bottom"));
                if((dz==-3||dz==3)&&Math.abs(dx)>=1&&Math.abs(dx)<=3)p(x+dx,peak+1,z+dz,snow(2+(dz==3?1:0)));
                if(dz==-3||dz==3)for(int y=5;y<peak;y++)p(x+dx,y,z+dz,dx%2==0?timber:wall);
            }
        }
        // Same muted timber-palette, different sides, windows and interior purposes.
        for(int s:new int[]{-1,1}){
            p(x+2*s,3,z-3,trap(wood,"north",true));
            p(x+2*s,3,z+3,trap(wood,"south",true));
            p(x+s,1,z-2,"moss_block");
            p(x+s,2,z-2,s<0?"azalea":"flowering_azalea");
            p(x+s,4,z-3,LEAF);
            p(x+4*s,2,z+2,trap(wood,dir(s,0),true));
        }
        for(int y=4;y<=11;y++)p(x+(right?-2:2),y,z+2,y==11?slab("stone_brick","bottom"):"bricks");
        p(x,4,z-3,right?"red_wool":GOLD);
        p(x,3,z-3,HANG);
        p(x,5,z-3,LEAF);
        p(x-3,1,z+1,right?"bookshelf":"crafting_table");
        p(x-3,2,z+1,candle(right?"white":"red",3));
        p(x+3,1,z+2,stair(wood,"west"));
        p(x+2,1,z+2,slab(wood,"bottom"));
        p(x,1,z+1,right?"blue_carpet":"red_carpet");
        p(x,1,z-2,right?"blue_carpet":"red_carpet");
        box(x-4,4,z+1,x+4,4,z+1,axis(timber,"x"));p(x,3,z+1,HANG);
    }

    /**
     * Minecraft snow layers melt at block light 12. Within our own fixtures'
     * maximum reach, model shallow powder with carpet and deep caps with quartz
     * or compacted snow. The rest of the village keeps real variable snow layers.
     */
    private void keepSnowAwayFromWarmLamps() {
        for(int y=0;y<h;y++)for(int z=0;z<d;z++)for(int x=0;x<w;x++) {
            String block=at(x,y,z);
            if(block==null)continue;
            int light=visualLight(block), reach=light-12;
            if(reach<0)continue;
            for(int dy=-reach;dy<=reach;dy++)for(int dz=-reach;dz<=reach;dz++){
                int horizontal=reach-Math.abs(dy)-Math.abs(dz);
                for(int dx=-horizontal;dx<=horizontal;dx++){
                    String cap=at(x+dx,y+dy,z+dz);
                    if(cap==null||!cap.startsWith("snow[layers="))continue;
                    int depth=cap.charAt("snow[layers=".length())-'0';
                    p(x+dx,y+dy,z+dz,depth<=2?"white_carpet":depth<=4?slab("smooth_quartz","bottom"):SNOW);
                }
            }
        }
    }

    private static int visualLight(String state) {
        int delimiter=state.indexOf('[');
        String name=delimiter<0?state:state.substring(0,delimiter);
        return switch(name) {
            case "lantern","glowstone","shroomlight","sea_lantern","jack_o_lantern","ochre_froglight" -> 15;
            case "end_rod","torch","wall_torch" -> 14;
            default -> 0;
        };
    }

    private void mountainEdge() {
        // Layered snowbanks follow broad ridges around the plot and tuck into the
        // gaps between buildings. They never enter hardscape or path headroom.
        for(int x=0;x<w;x++)for(int z=0;z<d;z++){
            if(!clear(x,z)||hardscape.get(key(x,z)))continue;
            int edge=Math.min(Math.min(x,w-1-x),Math.min(z,d-1-z));
            double contour=Math.cos(x*.35+Math.sin(z*.19))*.55+Math.sin(z*.31-x*.11)*.45;
            int lip=edge<4?(int)Math.round((4-edge)*(.85+contour*.9)):
                contour>.52?2+(int)(contour*2):0;
            if(lip<=0||x==0&&z==0)continue;
            if(edge<=1&&lip>=5&&Math.abs(x-c)>9){
                p(x,1,z,SNOW);p(x,2,z,snow(Math.min(6,lip-2)));
            } else p(x,1,z,snow(Math.min(6,lip)));
        }
        // Granite chips and timber boundary markers peek through the banks in small groups.
        for(int[] a:new int[][]{{1,14},{w-2,15},{2,34},{w-3,37},{2,53},{w-3,53},{9,d-2},{w-11,d-2}}){
            int x=a[0],z=a[1];
            for(int i=-1;i<=1;i++){
                if(!in(x,z+i)||street.get(key(x,z+i))||hardscape.get(key(x,z+i)))continue;
                String original=at(x,1,z+i);
                if(original!=null&&!original.startsWith("snow"))continue;
                p(x,1,z+i,i==0?"cobblestone":slab("cobblestone","top"));
                p(x,2,z+i,i==0?"spruce_fence":snow(3));
                if(i==0)p(x,3,z+i,LANTERN);
            }
        }
    }
}
