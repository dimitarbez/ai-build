package com.example.aibuild.architect;

/** Casa del Limone. Local north is the waterfront: entry court, loggia and dining pergola.
 * The fixed composition is authored in block coordinates, not scaled cottage geometry. */
final class SeasideVilla {
    @FunctionalInterface interface Writer { void put(int x,int y,int z,String state); }
    private static final String LIME="smooth_sandstone", STONE="cut_sandstone", PINK="white_terracotta",
        TIMBER="stripped_spruce_log", OLIVE="azalea_leaves[persistent=true,distance=7]", CYPRESS="spruce_leaves[persistent=true]",
        GRAPE="flowering_azalea_leaves[persistent=true,distance=7]";
    private final Writer w;
    private SeasideVilla(Writer w){this.w=w;}
    static void build(Writer w){
        var v=new SeasideVilla(w); v.court();v.house();v.roof();v.loggia();v.pergola();v.furnish();v.garden();
    }
    private void p(int x,int y,int z,String state){w.put(x,y,z,state);}
    private void column(int x,int z,int y0,int y1,String state){for(int y=y0;y<=y1;y++)p(x,y,z,state);}
    private void lineX(int x0,int x1,int y,int z,String state){for(int x=x0;x<=x1;x++)p(x,y,z,state);}
    private void lineZ(int x,int y,int z0,int z1,String state){for(int z=z0;z<=z1;z++)p(x,y,z,state);}
    private void box(int x0,int x1,int y,int z0,int z1,String state){for(int z=z0;z<=z1;z++)lineX(x0,x1,y,z,state);}
    // Empty ceramic pots are valid placement items. A potted-flower block is not.
    private void pottery(int x,int y,int z){p(x,y,z,"flower_pot");}
    private void plantedBox(int x,int y,int z,String plant){p(x,y,z,"rooted_dirt");p(x,y+1,z,plant);}
    private void uprightPots(int x,int z,String plant){p(x,1,z,"decorated_pot");p(x,2,z,plant.startsWith("flowering")?GRAPE:OLIVE);}
    private void door(int x,int y,int z,String wood,String facing,String hinge){
        String block=wood+"_door[facing="+facing+",hinge="+hinge+",half=";
        p(x,y,z,block+"lower]");p(x,y+1,z,block+"upper]");
    }
    private void court(){
        for(int x=0;x<20;x++)for(int z=0;z<20;z++){
            boolean garden=x<2||x>17||z>17;
            String tile=garden?"moss_block":(x+2*z)%7==0?"smooth_sandstone":"cut_sandstone";
            if(z<=8&&x>=7&&x<=10)
                tile=x==7||x==10?"polished_andesite":z%4==1?"chiseled_sandstone":"smooth_sandstone";
            if(x>=12&&x<=18&&z>=2&&z<=7)tile=((x+z)%2==0)?"terracotta":"orange_terracotta";
            p(x,0,z,tile);
        }
        // The low sea wall is open to the approach. Clipped stone pilasters mark the gateway.
        for(int x=0;x<20;x++)if(x<7||x>10)p(x,1,0,"smooth_sandstone_slab");
        for(int z=1;z<19;z++)for(int x:new int[]{0,19})
            p(x,1,z,"sandstone_wall[north=low,south=low,up="+(z%5==0)+"]");
        p(0,1,19,"sandstone_wall[north=low,east=low,up=true]");
        p(19,1,19,"sandstone_wall[north=low,west=low,up=true]");
        for(int x=1;x<19;x++)p(x,1,19,"sandstone_wall[east=low,west=low,up="+(x%5==0)+"]");
        for(int x:new int[]{0,6,11,19}){p(x,1,0,STONE);p(x,2,0,"sandstone_slab");}
        // A turquoise glass-tiled reflecting basin; no fluid escapes into the build or neighboring plots.
        box(2,4,0,2,4,"light_blue_terracotta");p(3,0,3,"cyan_glazed_terracotta[facing=north]");
        for(int x=2;x<=4;x++)for(int z=2;z<=4;z++)
            p(x,1,z,x==3&&z==3?"light_blue_stained_glass":"smooth_sandstone_slab[type=top]");
    }
    private void house(){
        for(int x=3;x<=14;x++)for(int z=8;z<=17;z++){
            boolean wall=x==3||x==14||z==8||z==17;
            boolean corner=(x==3||x==14)&&(z==8||z==17);
            p(x,0,z,wall?STONE:(x+z)%2==0?"terracotta":"orange_terracotta");
            if(!(x>=12&&x<=13&&z>=11&&z<=14))p(x,5,z,wall?STONE:"spruce_planks");
            if(!wall)continue;
            for(int y=1;y<=9;y++)
                p(x,y,z,corner?(y%2==0?STONE:LIME):y==5?"cut_sandstone":y==9?"smooth_sandstone":y<5?LIME:PINK);
        }
        door(9,1,8,"spruce","north","left");door(6,6,8,"birch","north","right");
        // Each bay has a stone sill, tinted glazing and faded green timber shutters.
        for(int x:new int[]{5,12})window(x,2,8,0,-1);
        for(int x:new int[]{10,13})window(x,7,8,0,-1);
        for(int x:new int[]{5,9,12})for(int y:new int[]{2,7})window(x,y,17,0,1);
        for(int z:new int[]{10,14})for(int y:new int[]{2,7})window(3,y,z,-1,0);
        for(int z:new int[]{10,15})for(int y:new int[]{2,7})window(14,y,z,1,0);
        // Two private upper rooms. Use doors instead of solid divisions in the circulation path.
        for(int z=9;z<=16;z++)for(int y=6;y<=9;y++)p(8,y,z,y==9?TIMBER+"[axis=z]":"white_terracotta");
        door(8,6,12,"birch","west","left");
        // Straight oak stair climbs south with two blocks of head clearance all the way.
        for(int i=0;i<5;i++)for(int x=12;x<=13;x++){
            int z=10+i;column(x,z,1,i,"spruce_planks");p(x,i+1,z,"spruce_stairs[facing=south]");
        }
        for(int z=11;z<=14;z++)p(11,6,z,"spruce_fence[north="+(z>11)+",south="+(z<14)+"]");
        for(int x=4;x<=13;x++)for(int z:new int[]{10,15})p(x,9,z,TIMBER+"[axis=x]");
    }
    private void window(int x,int y,int z,int dx,int dz){
        String direction=dx<0?"west":dx>0?"east":dz<0?"north":"south";
        for(int h=0;h<2;h++){
            p(x,y+h,z,dx==0?"light_blue_stained_glass_pane[east=true,west=true]":"light_blue_stained_glass_pane[north=true,south=true]");
            for(int side:new int[]{-1,1})
                p(x+dx+side*Math.abs(dz),y+h,z+dz+side*Math.abs(dx),
                    "warped_trapdoor[open=true,half=bottom,facing="+direction+"]");
        }
        p(x+dx,y-1,z+dz,"smooth_sandstone_slab[type=top]");
    }
    private void roof(){
        // Low-pitched Roman pantiles: alternate full stair rises and half-height courses.
        for(int z=7;z<=18;z++){
            int rise=Math.min(z-7,18-z),y=10+rise/2;
            for(int x=2;x<=15;x++)p(x,y,z,rise%2==0?"brick_slab":"bricks");
            if(z>=8&&z<=17)for(int x:new int[]{3,14})
                for(int k=10;k<y;k++)p(x,k,z,LIME);
        }
        // A tiny zinc-green attic dormer breaks the broad roof plane and borrows the shutter colour.
        for(int z=9;z<=11;z++){
            p(10,11,z,LIME);p(12,11,z,LIME);
            p(10,12,z,"waxed_weathered_cut_copper_stairs[facing=east]");
            p(11,12,z,"waxed_weathered_cut_copper");p(12,12,z,"waxed_weathered_cut_copper_stairs[facing=west]");
        }
        p(11,11,9,"light_blue_stained_glass_pane[east=true,west=true]");
        // End caps and raised terracotta ridge. A single flue heats the kitchen.
        for(int z:new int[]{12,13})lineX(2,15,13,z,"brick_slab");
        column(5,15,9,12,"bricks");p(5,13,15,"brick_wall");
        
    }
    private void loggia(){
        for(int x=3;x<=8;x++)for(int z=5;z<=7;z++)p(x,5,z,"smooth_sandstone");
        for(int x:new int[]{3,8}){
            p(x,1,5,STONE);column(x,5,2,3,"sandstone_wall");p(x,4,5,"chiseled_sandstone");
            p(x,6,5,"chiseled_sandstone");
        }
        p(4,4,5,"smooth_sandstone_stairs[facing=west,half=top]");
        p(7,4,5,"smooth_sandstone_stairs[facing=east,half=top]");
        lineX(4,7,6,5,"birch_fence[east=true,west=true]");lineZ(3,6,6,7,"birch_fence[north=true,south=true]");lineZ(8,6,6,7,"birch_fence[north=true,south=true]");
        plantedBox(4,6,6,"cornflower");p(7,6,6,"spruce_stairs[facing=east]");
        p(5,4,6,"lantern[hanging=true]");
        p(4,1,7,"spruce_stairs[facing=south]");p(5,1,7,"spruce_stairs[facing=south]");
        // A lit entry niche and a glazed address tile beside the front door.
        p(10,3,8,"light_blue_glazed_terracotta[facing=north]");p(9,4,7,TIMBER+"[axis=z]");
        p(9,3,7,"lantern[hanging=true]");
    }
    private void pergola(){
        for(int x:new int[]{12,18})for(int z:new int[]{2,6}){
            p(x,1,z,"chiseled_sandstone");column(x,z,2,3,"spruce_fence");
        }
        for(int x:new int[]{12,18})lineZ(x,4,1,7,TIMBER+"[axis=z]");
        for(int z:new int[]{2,4,6})lineX(12,18,5,z,TIMBER+"[axis=x]");
        // Vines are trained along the rafters, leaving visible strips of sky over the table.
        for(int z=2;z<=6;z++)p(18,5,z,z==3||z==5?GRAPE:OLIVE);
        for(int x:new int[]{13,14,16,17})p(x,5,6,x%2==0?GRAPE:OLIVE);
        p(12,5,2,GRAPE);p(13,5,2,OLIVE);p(14,4,2,"lantern[hanging=true]");
        p(15,4,6,"lantern[hanging=true]");
        p(14,1,4,"dark_oak_stairs[facing=west,half=top]");p(15,1,4,"dark_oak_slab[type=top]");
        p(16,1,4,"dark_oak_stairs[facing=east,half=top]");
        p(15,2,4,"white_candle[candles=2,lit=true]");pottery(16,2,4);
        for(int x:new int[]{14,16}){p(x,1,3,"birch_stairs[facing=north]");p(x,1,5,"birch_stairs[facing=south]");}
    }
    private void furnish(){
        // A working galley: sink, oven, pantry, food prep and crockery facing the room.
        p(4,1,16,"barrel[facing=north]");p(5,1,16,"smoker[facing=north]");
        p(6,1,16,"cauldron");p(7,1,16,"crafting_table");
        p(4,2,16,"cake");p(5,2,16,"brick_stairs[facing=south,half=top]");
        lineX(4,7,3,16,"spruce_slab[type=top]");pottery(4,4,16);p(7,4,16,"flower_pot");
        p(10,1,16,"barrel[facing=north]");p(10,2,16,"lantern");
        // Woven lounge runner, reading bench and small writing desk.
        for(int z=10;z<=13;z++)for(int x=6;x<=8;x++)p(x,1,z,x==7?"white_carpet":"cyan_carpet");
        for(int z=10;z<=12;z++)p(4,1,z,"spruce_stairs[facing=west]");
        p(4,1,13,"bookshelf");p(4,2,13,"lantern");
        p(5,1,14,"dark_oak_slab[type=top]");pottery(5,2,14);
        p(4,1,9,"bookshelf");p(4,2,9,"flower_pot");
        // Double bed, linen cupboard, lamp, reading chair and writing corner on the landing.
        for(int x:new int[]{5,6}){p(x,6,15,"white_bed[part=foot,facing=south]");p(x,6,16,"white_bed[part=head,facing=south]");}
        p(4,6,16,"barrel[facing=east]");p(4,7,16,"lantern");p(7,6,16,"chiseled_bookshelf[facing=north,slot_1_occupied=true,slot_4_occupied=true]");
        p(4,6,10,"birch_stairs[facing=west]");p(4,6,11,"dark_oak_slab[type=top]");pottery(4,7,11);
        for(int z=11;z<=13;z++)p(6,6,z,"light_blue_carpet");
        p(9,6,9,"bookshelf");p(9,7,9,"lantern");p(10,6,9,"lectern[facing=south]");
        p(9,6,16,"barrel[facing=north]");pottery(9,7,16);
        p(10,6,16,"dark_oak_slab[type=top]");p(10,7,16,"white_candle[lit=true]");
        p(10,6,14,"spruce_stairs[facing=north]");
    }
    private void garden(){
        // Cypress windbreak and a hand-shaped olive tree. Keep the east passage walkable.
        cypress(1,16,6);cypress(17,16,7);cypress(18,11,5);
        p(2,1,6,"stripped_oak_log");p(2,2,6,"stripped_oak_log");p(2,3,6,"stripped_oak_log");
        for(int[] v:new int[][]{{-1,0,0},{-1,1,0},{0,1,0},{0,2,0},{0,1,1},{1,1,0},{0,0,-1}})
            p(2+v[0],3+v[1],6+v[2],OLIVE);
        for(int z:new int[]{10,12,14}){p(16,0,z,"rooted_dirt");p(16,1,z,z==12?GRAPE:OLIVE);}
        for(int x:new int[]{5,7,11,13}){p(x,0,18,"rooted_dirt");p(x,1,18,x%3==1?"azure_bluet":"allium");}
        uprightPots(6,3,"azalea");uprightPots(11,7,"flowering_azalea");
        p(15,1,8,"barrel[facing=up]");pottery(15,2,8);
        p(17,1,8,"composter[level=3]");plantedBox(11,1,6,"fern");
    }
    private void cypress(int x,int z,int height){
        column(x,z,1,2,"spruce_log");column(x,z,3,height,CYPRESS);
        for(int y:new int[]{3,4}){p(x-1,y,z,CYPRESS);p(x,y,z-1,CYPRESS);}
        p(x+1,3,z,CYPRESS);p(x,3,z+1,CYPRESS);
    }
}
