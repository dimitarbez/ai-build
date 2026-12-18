package com.example.aibuild.architect;

/** Deterministic winter village, using ordinary blocks and no block entities. */
final class WinterVillage {
    @FunctionalInterface interface Blocks { void put(int x,int y,int z,String data); }
    private static final String SNOW="snow_block", PATH="polished_andesite", EDGE="stone_bricks",
        LOG="spruce_log", PLANK="spruce_planks", LIGHT="glowstone", GOLD="gold_block";
    private static final String[] COLORS={"red","green","blue","purple","orange","cyan","magenta","lime"};
    private final int w, dep, h, cx, cz, marketEnd, rinkZ;
    private final boolean grand;
    private final Blocks b;

    static void build(Design d, Blocks out) { new WinterVillage(d,out).build(); }
    private WinterVillage(Design d, Blocks out) {
        w=d.width(); dep=d.depth(); h=d.height(); cx=w/2; cz=dep/2;
        grand=w>=85&&dep>=85; marketEnd=cz-(grand?13:7); rinkZ=dep-(grand?13:8); b=out;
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
        // Irregular snow apron cells at the edges, leaving the underlying terrain elsewhere intact.
        for(int x=1;x<w-1;x++) for(int z=1;z<dep-1;z++) {
            if ((x<5 || x>=w-5 || z<5 || z>=dep-5) && ((x*17+z*31)%11)<7) p(x,0,z,SNOW);
        }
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
    }
    private void tree() {
        int top=h-5, base=3, foliage=Math.min(grand?12:8,Math.max(6,(h-10)/3));
        int tiers=grand?7:5;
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
                if(surface && hash<8) block=LIGHT;
                else if(surface && hash<23) block=COLORS[hash%COLORS.length]+"_wool";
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
        int[] aisles=grand?new int[]{-25,-12,12,25}:new int[]{-14,14};
        for(int side:aisles) {
            int x=cx+side;
            trail(x,7,x,marketEnd,1);
        }
        trail(cx+aisles[0],7,cx+aisles[aisles.length-1],7,1);
        trail(cx+aisles[0],marketEnd,cx+aisles[aisles.length-1],marketEnd,1);
        int slots=grand?4:2, id=0;
        for(int offset:aisles) {
            int face=offset<0?1:-1;
            int x=cx+offset-4*face;
            for(int i=0;i<slots;i++) {
                int z=grand?11+(marketEnd-15)*i/(slots-1):10+(marketEnd-13)*i;
                stall(x,z,face,id++);
                p(cx+offset,0,z,LIGHT);
            }
        }
    }
    private void stall(int x,int z,int face,int id) {
        String cloth=COLORS[id%COLORS.length]+"_wool";
        box(x-2,0,z-2,x+2,0,z+2,PLANK);
        for(int dx:new int[]{-2,2}) for(int dz:new int[]{-2,2}) box(x+dx,1,z+dz,x+dx,3,z+dz,LOG);
        for(int dz=-2;dz<=2;dz++) {
            p(x-2*face,1,z+dz,PLANK);
            p(x-2*face,2,z+dz,(dz==0)?LIGHT:PLANK);
            p(x+2*face,1,z+dz,dz==0?cloth:PLANK);
            for(int dx=-3;dx<=3;dx++) p(x+dx,4,z+dz,(dz+id)%2==0?cloth:"white_wool");
        }
        box(x,5,z-2,x,5,z+2,SNOW);
        p(x+3*face,3,z,LIGHT);
        p(x,1,z,(id<8?"quartz_block":"hay_block"));
    }
    private void rink() {
        int rx=grand?11:7, rz=grand?8:5;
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
        int rows=grand?3:1;
        int first=grand?cz+14:rinkZ;
        for(int side:new int[]{-1,1}) {
            int x=cx+side*(grand?24:17), walkway=x-side*6;
            int junction=grand?cz+12:rinkZ-7;
            trail(cx,junction,walkway,junction,1);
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

