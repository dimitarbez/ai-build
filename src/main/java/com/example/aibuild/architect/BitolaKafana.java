package com.example.aibuild.architect;

/**
 * A north-front, Bitola-inspired courtyard tavern. Coordinates and craft patterns are authored;
 * functional furnishings are vanilla blocks, without custom entities, loot, or continual ticks.
 */
final class BitolaKafana {
    @FunctionalInterface interface Writer { void put(int x, int y, int z, String state); }
    final Writer w;
    private BitolaKafana(Writer writer){w=writer;}
    static void build(Writer writer){
        var k=new BitolaKafana(writer);
        k.ground(); k.shell(); k.roof(); k.porch(); k.dining(); k.kitchen(); k.yard();
    }
    void p(int x,int y,int z,String b){w.put(x,y,z,b);}
    void box(int x,int y,int z,int X,int Y,int Z,String b){
        for(int i=x;i<=X;i++)for(int j=y;j<=Y;j++)for(int k=z;k<=Z;k++)p(i,j,k,b);
    }
    static final String TIMBER="stripped_dark_oak_log", OAK="spruce_planks", MASON="stone_bricks", WHITE="calcite";
    void pillar(int x,int z,int top){box(x,1,z,x,top,z,TIMBER);}
    void stairs(int x,int y,int z,String wood,String face){p(x,y,z,wood+"_stairs[facing="+face+"]");}
    void door(int x,int z,String face,String hinge){
        for(int y=1;y<=2;y++)p(x,y,z,"spruce_door[facing="+face+",hinge="+hinge+",half="+(y==1?"lower":"upper")+"]");
    }
    void shutter(int x,int y,int z,String facing){
        p(x,y,z,"dark_oak_trapdoor[facing="+facing+",open=true,half=bottom]");
    }
    void lamp(int x,int y,int z){p(x,y,z,"lantern[hanging=true]");}
    void ground(){
        String[] lane={"cobblestone","andesite","stone","andesite","cobblestone","stone_bricks","cobblestone"};
        for(int x=0;x<28;x++)for(int z=0;z<24;z++){
            boolean indoor=x>=2&&x<=21&&z>=9&&z<=21;
            boolean edge=x==0||x==27||z==23;
            String b=indoor?OAK:edge?"andesite":lane[Math.floorMod((x/2)*3+z*2+x/6,7)];
            if(!indoor&&((x==10||x==13)&&z<=9))b="polished_andesite";
            if(x>=3&&x<=20&&z>=5&&z<=8)b="dark_oak_planks";
            p(x,0,z,b);
        }
    }
    boolean post(int x,int z){return (x==2||x==21)?(z==9||z==14||z==18||z==21)
        :(x==2||x==4||x==9||x==14||x==19||x==21);}
    void shell(){
        for(int x=2;x<=21;x++)for(int z=9;z<=21;z++){
            if(x!=2&&x!=21&&z!=9&&z!=21)continue;
            boolean frontBack=z==9||z==21, post=post(x,z);
            for(int y=1;y<=5;y++){
                boolean window=frontBack?((x>=6&&x<=7)||(x>=16&&x<=17))
                    :(z==11||z==12||z==16||z==19);
                if(y==1)p(x,y,z,(x+2*z)%7==0?"cobblestone":MASON);
                else if(post)p(x,y,z,TIMBER);
                else if(y==5)p(x,y,z,TIMBER+"[axis="+(frontBack?"x":"z")+"]");
                else if((y==2||y==3)&&window)p(x,y,z,"glass_pane["+(frontBack?"east=true,west=true":"north=true,south=true")+"]");
                else p(x,y,z,WHITE);
            }
        }
        door(11,9,"north","left"); door(12,9,"north","right"); door(21,19,"east","left");
        for(int x:new int[]{5,8,15,18})for(int y=2;y<=3;y++){
            shutter(x,y,8,"north"); shutter(x,y,22,"south");
        }
        for(int z:new int[]{10,13,15,17})for(int y=2;y<=3;y++){
            shutter(1,y,z,"west"); shutter(22,y,z,"east");
        }
        for(int x:new int[]{6,16}){
            box(x,1,22,x+1,1,22,"dark_oak_slab[type=top]");
            p(x,2,22,"flower_pot"); p(x+1,2,22,"decorated_pot");
        }
        // Visible ceiling joists and central pendant lamps; ridge is deliberately hollow.
        for(int x:new int[]{4,9,14,19})box(x,5,10,x,5,20,TIMBER+"[axis=z]");
        for(int[] pt:new int[][]{{4,14},{9,12},{14,16},{19,13}})lamp(pt[0],4,pt[1]);
    }
    void roof(){
        // A shallow clay-tiled hipped roof. Each second course rises half a block.
        for(int x=1;x<=22;x++)for(int z=8;z<=22;z++){
            int r=Math.min(Math.min(x-1,22-x),Math.min(z-8,22-z)), y=6+r/2;
            String tile=r%2==0?"brick_slab":"bricks";
            if(r==7)tile="bricks";
            p(x,y,z,tile);
        }
        box(8,10,15,15,10,15,"brick_slab");
        // Tall flue from the masonry cooking hearth and its overhanging chimney pot.
        box(18,3,20,18,9,20,"bricks"); p(18,10,20,"chiseled_tuff_bricks");p(18,11,20,"brick_wall");
    }
    void porch(){
        for(int x:new int[]{3,9,14,20}){
            pillar(x,5,3);
            for(int dx:new int[]{-1,1})p(x+dx,3,5,"dark_oak_stairs[facing="+(dx<0?"east":"west")+",half=top]");
        }
        box(2,4,5,21,4,5,TIMBER+"[axis=x]");
        for(int x=2;x<=21;x++)for(int z=4;z<=8;z++){
            int course=z-4; p(x,5+course/3,z,course%3==0?"brick_slab":"bricks");
        }
        for(int x:new int[]{6,17})lamp(x,3,5);
        // Cooper's trade sign: a cask end faces the street from a hand-bracketed beam.
        box(14,4,3,14,4,5,TIMBER+"[axis=z]"); p(14,3,3,"barrel[facing=north]");
        p(13,4,4,"dark_oak_planks");lamp(13,3,4);
        p(10,4,4,"dark_oak_planks");lamp(10,3,4);
        // Raised gallery balustrades flank the open central approach; no obstruction at threshold.
        for(int x=3;x<=19;x++)if(x<9||x>14)p(x,1,5,"spruce_fence[east=true,west=true]");
        p(3,1,7,"decorated_pot");p(20,1,7,"decorated_pot");
    }
    void table(int x,int z,int length){
        box(x,1,z,x+length-1,1,z,"dark_oak_slab[type=top]");
        p(x,2,z,"flower_pot");p(x+length-1,2,z,"white_candle[candles=2,lit=true]");
        for(int i=1;i<length-1;i++)p(x+i,2,z,i%2==1?"red_carpet":"white_carpet");
        for(int i=0;i<length;i++){
            stairs(x+i,1,z-1,"spruce","north");stairs(x+i,1,z+1,"spruce","south");
        }
    }
    void dining(){
        // Stylised carved wooden ceiling medallion, tied back into the joists, not floating trim.
        box(4,5,15,19,5,15,TIMBER+"[axis=x]");
        for(int x=10;x<=12;x++)for(int z=14;z<=16;z++)p(x,5,z,(x==11||z==15)?"stripped_spruce_log[axis=y]":"dark_oak_trapdoor[half=top]");
        p(11,5,15,"stripped_birch_log[axis=y]");lamp(11,4,15);
        // A cut-and-border kilim: ash-white diamonds mirrored inside madder-red and black bands.
        for(int z=10;z<=19;z++)for(int x=10;x<=13;x++){
            int dx=Math.min(x-10,13-x),r=(z-10)%5;
            String colour=dx==0?(r==2?"white":"black"):(r==0||r==4?"red":r==2?"black":"orange");
            p(x,0,z,colour+"_wool");
        }
        table(4,12,4);table(4,16,4);table(14,12,3);
        // Folk ensemble niche: tapan-like horizontal barrel with pale heads, note block + usable jukebox.
        box(3,0,18,8,0,20,"dark_oak_planks");p(4,1,20,"barrel[facing=north]");
        p(5,1,20,"note_block");p(6,1,20,"jukebox");stairs(4,1,18,"spruce","west");
        box(6,0,18,7,0,19,"red_wool");p(7,1,20,"decorated_pot");p(3,3,21,"red_wool");
        // Glazed-ceramic dresser against the rear with a pair of matching tobacco-red textile panels.
        for(int x=9;x<=13;x++)p(x,1,20,x%2==0?"barrel[facing=north]":"spruce_planks");
        p(9,2,20,"decorated_pot");p(11,2,20,"flower_pot");p(13,2,20,"decorated_pot");
        for(int x:new int[]{10,12})p(x,3,21,"red_wool");
    }
    void kitchen(){
        // Dog-legged counter: a broad open north entrance and side service door meet behind the bar.
        box(16,1,15,16,1,18,"polished_andesite");box(16,1,18,19,1,18,"dark_oak_planks");
        p(16,1,15,"barrel[facing=west]");p(16,1,17,"barrel[facing=west]");
        p(16,2,16,"flower_pot");p(18,2,18,"decorated_pot");
        p(17,1,20,"furnace[facing=north]");p(18,1,20,"smoker[facing=north]");
        p(19,1,20,"crafting_table");p(20,1,20,"barrel[facing=west]");
        box(17,3,20,19,3,20,"brick_slab[type=top]");p(18,3,20,"bricks");
        for(int z:new int[]{12,14,16})p(20,1,z,"barrel[facing=west]");
        p(20,2,12,"decorated_pot");p(20,2,16,"flower_pot");
    }
    void yard(){
        // Front česma: stone backing, aged stone shoulder, spout and usable empty cauldron basin.
        box(2,1,3,5,1,3,MASON);box(3,2,3,4,2,3,"tuff_bricks");
        p(3,3,3,"chiseled_stone_bricks");p(3,4,3,"stone_brick_slab");
        p(3,2,2,"tripwire_hook[facing=north]");p(3,1,2,"cauldron");
        p(5,1,2,"decorated_pot"); p(2,1,2,"andesite_wall");
        // Grape arbour: porous leaf canopy, cross-members, uninterrupted aisle from gate to doorway.
        for(int x:new int[]{22,26})for(int z:new int[]{1,7})pillar(x,z,4);
        for(int x:new int[]{22,26})box(x,4,1,x,4,7,TIMBER+"[axis=z]");
        for(int z:new int[]{1,3,5,7})box(22,5,z,26,5,z,"stripped_spruce_log[axis=x]");
        for(int x=22;x<=26;x++)for(int z=1;z<=7;z++)
            if((x==22||x>=25||z==1||z==7)&&(x+2*z)%7!=0)
                p(x,6,z,(x+z)%4==0?"azalea_leaves[persistent=true]":"oak_leaves[persistent=true]");
        lamp(24,4,3);table(23,4,2);
        for(int[] v:new int[][]{{25,10},{26,10},{25,11},{26,16},{25,16},{26,17},{26,20}}){
            p(v[0],0,v[1],"coarse_dirt");
            p(v[0],1,v[1],v[1]%2==0?"poppy":"allium");
        }
        for(int z=9;z<=22;z++)if(z!=13&&z!=14)p(27,1,z,z%5==0?"chiseled_stone_bricks":"stone_brick_wall[north=low,south=low]");
        for(int x=0;x<=27;x++)p(x,1,23,x%6==0?"chiseled_stone_bricks":"stone_brick_wall[east=low,west=low]");
        p(25,1,19,"barrel[facing=north]");p(26,1,19,"barrel[facing=north]");
        p(25,2,19,"decorated_pot");p(26,2,19,"flower_pot");
    }
}
