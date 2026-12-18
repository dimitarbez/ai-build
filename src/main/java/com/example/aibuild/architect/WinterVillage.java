package com.example.aibuild.architect;

/** Deterministic winter village, using ordinary blocks and no block entities. */
final class WinterVillage {
    @FunctionalInterface interface Blocks { void put(int x,int y,int z,String data); }
    private static final String SNOW="snow_block", PATH="polished_andesite", EDGE="stone_bricks",
        LOG="spruce_log", PLANK="spruce_planks", LIGHT="glowstone", GOLD="gold_block";
    private static final String[] COLORS={"red","green","blue","purple","orange","cyan","magenta","lime"};
    // Signs, worktops, and stock are separate so stalls differ in silhouette
    // and material, not just awning colour. Each display has a suitable base.
    private record Vendor(String sign,String worktop,String stock){}
    private static final Vendor[] VENDORS={
        new Vendor("honeycomb_block","bricks","cake[bites=2]"),                   // gingerbread bakery
        new Vendor("yellow_wool","cut_copper","lime_candle[candles=3,lit=true]"), // candle maker
        new Vendor("flowering_azalea_leaves[persistent=true]","moss_block","azalea"),
        new Vendor("amethyst_block","chiseled_quartz_block","amethyst_cluster[facing=up]"),
        new Vendor("red_glazed_terracotta[facing=north]","cartography_table","carved_pumpkin[facing=north]"),
        new Vendor("orange_terracotta","cut_sandstone","honey_block"),           // honey and preserves
        new Vendor("bookshelf","dark_oak_planks","bookshelf"),                  // bookbinder
        new Vendor("cyan_stained_glass","prismarine_bricks","end_rod[facing=up]") // glassworker
    };
    private final int w, dep, h, cx, cz, marketEnd, rinkZ;
    private final boolean grand, village, full;
    private final Blocks b;

    static void build(Design d, Blocks out) { new WinterVillage(d,out).build(); }
    private WinterVillage(Design d, Blocks out) {
        w=d.width(); dep=d.depth(); h=d.height(); cx=w/2;
        grand=w>=85&&dep>=85;
        full=w>=70&&dep>=70;
        village=full&&!grand;
        // The full 70-block village shares one deck. Give the tree a little
        // breathing room behind the market; move the igloos on either side.
        cz=village?dep/2+3:dep/2;
        marketEnd=full?32:Math.min(21,cz-7);
        rinkZ=dep-(full?13:8); b=out;
    }
    private void p(int x,int y,int z,String block) { b.put(x,y,z,block); }
    private void box(int x1,int y1,int z1,int x2,int y2,int z2,String block) {
        for(int x=x1;x<=x2;x++) for(int y=y1;y<=y2;y++) for(int z=z1;z<=z2;z++) p(x,y,z,block);
    }
    private void trail(int x1,int z1,int x2,int z2,int r) {
        if(z1==z2) box(Math.min(x1,x2),0,z1-r,Math.max(x1,x2),0,z1+r,PATH);
        else box(x1-r,0,Math.min(z1,z2),x1+r,0,Math.max(z1,z2),PATH);
    }
    private void build() {
        // A continuous snowy base; paths, buildings and ice are inlaid into this same level.
        box(0,0,0,w-1,0,dep-1,SNOW);
        trail(cx,0,cx,cz-6,2);
        trail(cx,cz+6,cx,rinkZ,2);
        int radius=grand?14:10;
        for(int x=-radius;x<=radius;x++) for(int z=-radius;z<=radius;z++) {
            int r=x*x+z*z;
            if(r<=radius*radius) p(cx+x,0,cz+z,r>(radius-1)*(radius-1)?EDGE:PATH);
        }
        arch();
        for(int z=10;z<Math.min(marketEnd,cz-radius);z+=7)for(int side:new int[]{-1,1}){
            int x=cx+side*4;
            p(x,0,z,EDGE);p(x,1,z,"spruce_fence");p(x,2,z,"spruce_fence");p(x,3,z,"lantern");
        }
        tree();
        market();
        rink();
        homes();
        festivities(radius);
    }
    private void arch() {
        int z=3;
        for(int side:new int[]{-1,1}) {
            int x=cx+side*5;
            box(x-1,0,z-1,x+1,1,z+1,EDGE);
            box(x,2,z,x,6,z,LOG);
            p(x-side,5,z,LOG);
            p(x,7,z,SNOW);
            p(x-side,4,z,LIGHT);
            p(x,2,z-1,"red_wool");
            p(x,3,z-1,"white_wool");
        }
        box(cx-4,6,z,cx+4,6,z,LOG);
        box(cx-4,7,z,cx+4,7,z,SNOW);
        box(cx-2,8,z,cx+2,8,z,"spruce_leaves[persistent=true]");
        p(cx,9,z,GOLD);
        p(cx,6,z-1,LIGHT);
        // Evergreen wreath on the front of the arch with a red bow and golden centre.
        for(int dx=-2;dx<=2;dx++)for(int y=6;y<=10;y++){
            int q=dx*dx+(y-8)*(y-8);
            if(q>=3&&q<=5)p(cx+dx,y,z-1,"spruce_leaves[persistent=true]");
        }
        p(cx,6,z-1,"red_wool");
        p(cx,8,z-1,"gold_block");
        p(cx,9,z-1,"spruce_leaves[persistent=true]");
    }
    private void tree() {
        int top=h-5, base=3, foliage=Math.min(full?12:8,Math.max(6,(h-10)/3));
        int tiers=full?7:5;
        for(int y=1;y<=top;y++) {
            int stem=y<top/3?1:0;
            box(cx-stem,y,cz-stem,cx+stem,y,cz+stem,LOG);
            if(y<base) continue;
            double t=(double)(y-base)/(top-base);
            double phase=t*tiers-Math.floor(t*tiers);
            int r=(int)Math.round(foliage*(1-t)*(.96-.34*phase));
            for(int x=-r;x<=r;x++) for(int z=-r;z<=r;z++) {
                if(Math.abs(x)<=stem&&Math.abs(z)<=stem) continue;
                int k=x*x+z*z;
                if(k>r*r) continue;
                int hash=Math.floorMod(x*31+z*17+y*43,101);
                boolean surface=k>=(r-1)*(r-1);
                if(!surface && r>4 && k<(r-2)*(r-2)) continue;
                String block="spruce_leaves[persistent=true]";
                if(surface && Math.floorMod(y+Math.floorMod(x-z,8),6)==0) block=(hash%4==0)?LIGHT:"yellow_wool";
                else if(surface && hash<9) block=LIGHT;
                else if(surface && hash<27) block=COLORS[hash%COLORS.length]+"_wool";
                p(cx+x,y,cz+z,block);
            }
        }
        String[] star={"...#...","...#...","#######",".#####.","..###..",".##.##.",".#...#."};
        for(int row=0;row<star.length;row++)for(int i=0;i<7;i++){
            if(star[row].charAt(i)!='#')continue;
            String block=(row==3&&i==3)?LIGHT:GOLD;
            p(cx+i-3,h-1-row,cz,block);
            p(cx,h-1-row,cz+i-3,block);
        }
        for(int i=0;i<8;i++) {
            int x=cx+new int[]{-5,-4,-2,2,5,5,3,-5}[i];
            int z=cz+new int[]{-4,3,4,5,-4,3,-5,0}[i];
            p(x,1,z,COLORS[i]+"_concrete"); p(x+1,1,z,"white_concrete");
            p(x,2,z,"white_wool");
        }
    }
    private void market() {
        // Face the two rows onto one walk: a shopper can turn around to see the
        // opposite counter. The full village retains sixteen full-size stalls.
        int lane=full?15:8;
        for(int side:new int[]{-1,1})trail(cx+side*lane,7,cx+side*lane,marketEnd,1);
        trail(cx-lane,7,cx+lane,7,1);
        trail(cx-lane,marketEnd,cx+lane,marketEnd,1);
        int[] rows=full?new int[]{-19,-11,11,19}:new int[]{-12,12};
        int slots=full?4:2;
        for(int row=0;row<rows.length;row++) {
            int face=(row%2==0)?1:-1, x=cx+rows[row];
            for(int i=0;i<slots;i++) {
                int z=full?10+6*i:10+(marketEnd-13)*i;
                stall(x,z,face,row*slots+i);
                p(x+4*face,0,z,LIGHT);
            }
        }
        // Lighting is over the boulevard; the counter walks keep full headroom.
        if(full){festoon(17);festoon(29);}else festoon(15);
        for(int side:new int[]{-1,1})nutcracker(cx+side*4,13);
    }
    private void festoon(int z){
        for(int side:new int[]{-1,1}){
            int x=cx+side*5;
            p(x,0,z,"chiseled_stone_bricks");
            box(x,1,z,x,5,z,"stripped_spruce_log");
            p(x,6,z,"spruce_leaves[persistent=true]");
            p(x,7,z,"red_wool");
        }
        // A timber beam joins the posts; a garland sags below it, with
        // a gilt clasp and a working hanging lantern above the centre aisle.
        box(cx-5,6,z,cx+5,6,z,"stripped_spruce_log[axis=x]");
        for(int dx=-4;dx<=4;dx++){
            int y=Math.abs(dx)>=3?6:5;
            p(cx+dx,y,z-1,dx==0?GOLD:Math.abs(dx)==2?"red_wool":"spruce_leaves[persistent=true]");
        }
        p(cx,5,z,"shroomlight");
        p(cx,4,z,"lantern[hanging=true]");
    }
    private void nutcracker(int x,int z){
        // A pair of red-coated toy soldiers flank the main avenue, behind its kerb.
        p(x,0,z,"chiseled_stone_bricks");
        p(x,1,z,"polished_blackstone_bricks");
        p(x,2,z,"red_concrete");
        p(x,3,z,"red_concrete");
        p(x,3,z-1,"polished_blackstone_button[face=wall,facing=north]");
        for(int dx:new int[]{-1,1}){
            p(x+dx,2,z,"white_wool");p(x+dx,3,z,"yellow_wool");
        }
        p(x,4,z,"smooth_sandstone");
        p(x,4,z-1,"birch_button[face=wall,facing=north]");
        p(x,5,z,"black_concrete");
        p(x,6,z,"yellow_carpet");
    }
    private void stall(int x,int z,int face,int id) {
        String cloth=(id%2==0?"red":"green")+"_wool";
        box(x-2,0,z-2,x+2,0,z+2,PLANK);
        for(int dx:new int[]{-2,2}) for(int dz:new int[]{-2,2}) box(x+dx,1,z+dz,x+dx,3,z+dz,LOG);
        for(int dz=-2;dz<=2;dz++) {
            p(x-2*face,1,z+dz,PLANK);
            p(x-2*face,2,z+dz,(dz==0)?LIGHT:PLANK);
            p(x+2*face,1,z+dz,dz==0?cloth:PLANK);
            for(int dx=-3;dx<=3;dx++) p(x+dx,4,z+dz,(dz+id)%2==0?cloth:"white_wool");
        }
        box(x,5,z-2,x,5,z+2,SNOW);
        p(x+3*face,3,z,"lantern[hanging=true]");
        for(int dz:new int[]{-2,2})p(x+3*face,3,z+dz,"spruce_leaves[persistent=true]");
        String[] displays={"cake","red_candle[candles=3,lit=true]","flowering_azalea","gold_block",
            "jack_o_lantern[facing=north]","honeycomb_block","bookshelf","light_blue_stained_glass"};
        p(x+2*face,2,z-1,displays[id%displays.length]);
        p(x+2*face,2,z+1,id%2==0?"white_candle[candles=2,lit=true]":"yellow_candle[candles=2,lit=true]");
        p(x,1,z,(id<8?"quartz_block":"hay_block"));
        p(x-face,1,z-1,"spruce_stairs[facing="+(face>0?"west":"east")+"]");
        // Crown each striped canopy with a berry-trimmed shop crest. The
        // side opening and existing counters, merchandise and stools stay intact.
        int front=x+2*face;
        p(front,5,z-1,"spruce_leaves[persistent=true]");
        p(front,5,z,"smooth_quartz");
        p(front,5,z+1,"spruce_leaves[persistent=true]");
        Vendor vendor=VENDORS[id%VENDORS.length];
        p(front,6,z,vendor.sign());
        p(front,7,z,"white_carpet");
        // Lit shop windows and a second display distinguish bakeries, candle
        // makers, florists and jewellers without entities or block inventories.
        p(x-2*face,3,z,"orange_stained_glass");
        for(int dz:new int[]{-1,1})p(x-2*face,3,z+dz,"spruce_planks");
        p(x-face,1,z+1,vendor.worktop());
        p(x-face,2,z+1,vendor.stock());

    }
    private void festivities(int radius) {
        for(int side:new int[]{-1,1}){
            candyCane(cx+side*8,5,side);
            candyCane(cx+side*(radius+3),cz+4,side);
            snowman(cx+side*(radius+4),cz-2);
            snowman(cx+side*(grand?30:village?18:22),rinkZ+3);
            int x=cx+side*(radius-4),z=cz+6;
            gift(x,z,side,"red");
            gift(x-side*2,z+2,side,"green");
            gift(x+side,z-2,side,"blue");
            // Seats at the plaza edge beside inset lights, not across the through route.
            p(cx+side*(radius-2),1,cz+1,"spruce_stairs[facing="+(side>0?"west":"east")+"]");
            p(cx+side*(radius-2),1,cz+2,"spruce_stairs[facing="+(side>0?"west":"east")+"]");
            p(cx+side*(radius-2),0,cz+3,"shroomlight");
        }
    }
    private void candyCane(int x,int z,int side) {
        for(int y=1;y<=5;y++)p(x,y,z,y%2==1?"red_wool":"white_wool");
        p(x-side,5,z,"white_wool");
        p(x-side*2,5,z,"red_wool");
        p(x-side*2,4,z,"white_wool");
    }
    private void snowman(int x,int z) {
        p(x,1,z,SNOW);p(x,2,z,SNOW);
        p(x,3,z,"carved_pumpkin[facing=north]");
        p(x-1,2,z,"spruce_fence[east=true]");
        p(x+1,2,z,"spruce_fence[west=true]");
        p(x,2,z-1,"red_wool");
        p(x,1,z-1,"black_carpet");
    }
    private void gift(int x,int z,int side,String wrap) {
        p(x,1,z,wrap+"_concrete");
        p(x+side,1,z,wrap+"_concrete");
        p(x,2,z,"yellow_carpet");
        p(x+side,2,z,"white_carpet");
    }
    private void rink() {
        int rx=full?11:7, rz=full?8:5;
        for(int x=-rx;x<=rx;x++) for(int z=-rz;z<=rz;z++) {
            double e=(double)x*x/(rx*rx)+(double)z*z/(rz*rz);
            if(e<=1.02) {
                if(e<.78) p(cx+x,0,rinkZ+z,Math.floorMod(x*7+z*13,10)==0?"blue_ice":"packed_ice");
                else p(cx+x,0,rinkZ+z,Math.floorMod(x+z,5)==0?LIGHT:SNOW);
            }
        }
        for(int side:new int[]{-1,1}) for(int dz:new int[]{-2,2}) {
            int x=cx+side*(rx+1), z=rinkZ+dz;
            box(x,0,z,x,2,z,LOG);
            p(x,3,z,LIGHT);
            p(x,4,z,SNOW);
        }
    }
    private void homes() {
        int rows=full?3:1;
        int first=grand?cz+14:village?rinkZ-18:rinkZ;
        for(int side:new int[]{-1,1}) {
            int x=cx+side*(grand?24:village?27:17), walkway=x-side*6;
            int junction=grand?cz+12:village?marketEnd:rinkZ-7;
            int from=village?cx+side*15:cx;
            trail(from,junction,walkway,junction,1);
            trail(walkway,junction,walkway,first+(rows-1)*10,1);
            for(int i=0;i<rows;i++) {
                int z=first+10*i;
                trail(walkway,z,x,z,0);
                igloo(x,z,-side,i+(side>0?3:0));
            }
        }
    }
    private void igloo(int x,int z,int face,int id) {
        int[] radii={4,4,4,3,2,1};
        for(int dx=-4;dx<=4;dx++) for(int dz=-4;dz<=4;dz++) {
            int q=dx*dx+dz*dz;
            if(q<=17) p(x+dx,0,z+dz,PLANK);
            for(int y=1;y<radii.length;y++) {
                int r=radii[y];
                if(q>r*r+1 || (y<4&&q<(r-1)*(r-1))) continue;
                if(y<=2&&dx*face>=2&&Math.abs(dz)<=1) continue;
                if(y==2&&Math.abs(dz)>=3&&Math.abs(dx)<=1) p(x+dx,y,z+dz,"light_blue_stained_glass");
                else p(x+dx,y,z+dz,SNOW);
            }
        }
        for(int dx=4;dx<=5;dx++) {
            p(x+dx*face,0,z,PLANK);
            p(x+dx*face,3,z,SNOW);
            p(x+dx*face,1,z-1,SNOW);
            p(x+dx*face,2,z-1,SNOW);
            p(x+dx*face,1,z+1,SNOW);
            p(x+dx*face,2,z+1,SNOW);
        }
        p(x,0,z,LIGHT);
        p(x-face,1,z+2,COLORS[id]+"_carpet");
        p(x-face,1,z-2,"spruce_stairs[facing=south]");
        p(x-face,1,z-1,"spruce_stairs[facing=south]");
        p(x-2*face,1,z+1,"crafting_table");
        p(x,3,z,LIGHT);
    }
}
