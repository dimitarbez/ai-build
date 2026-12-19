package com.example.aibuild.architect;

import java.util.AbstractList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.RandomAccess;
import org.bukkit.Material;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Waterlogged;

/** Deliberate full-volume replacement; the caller still checks state and protection hooks. */
final class PlacementPolicy {
    static boolean isReplacement(String prompt) {
        return prompt.equalsIgnoreCase("replace") || prompt.toLowerCase(Locale.ROOT).startsWith("replace ");
    }
    static boolean canPlace(Material material, boolean replace) {
        return replace || material.isAir();
    }
    enum Fluid { WATER, LAVA, WATERLOGGED }
    static Fluid fluid(BlockData data) {
        Material type = data.getMaterial();
        if (type == Material.WATER || type == Material.BUBBLE_COLUMN) return Fluid.WATER;
        if (type == Material.LAVA) return Fluid.LAVA;
        return data instanceof Waterlogged wet && wet.isWaterlogged() ? Fluid.WATERLOGGED : null;
    }
    private static boolean fluidOrAir(BlockData data) {
        return switch (data.getMaterial()) {
            case WATER, LAVA, BUBBLE_COLUMN -> true;
            default -> data.getMaterial().isAir();
        };
    }
    /** Fluid level/refill changes need not abort a confirmed edit. Never ignore a changed solid state. */
    static boolean matchesChecked(BlockData checked, BlockData actual) {
        return checked.equals(actual) || fluidOrAir(checked) && fluidOrAir(actual);
    }
    static final int MAX_REPLACE_VOLUME=500_000;
    static List<Blueprint.Cell> volume(Design d,List<Blueprint.Cell> blueprint) {
        return volume(d.width(),d.depth(),d.height(),blueprint);
    }
    static List<Blueprint.Cell> volume(int w,int depth,int h,List<Blueprint.Cell> blueprint) {
        long size=(long)w*depth*h;
        if(w<=0||depth<=0||h<=0||size>MAX_REPLACE_VOLUME)throw new IllegalArgumentException(
            "Replace can check up to 500,000 cells; this volume is "+size+". Use a smaller site.");
        return new FullVolume(w,depth,(int)size,blueprint);
    }
    /** Indexed bottom-up volume. Unplanned air coordinates are derived instead of retained as objects. */
    private static final class FullVolume extends AbstractList<Blueprint.Cell> implements RandomAccess {
        private final int width, depth;
        private final Blueprint.Cell[] planned;
        FullVolume(int width,int depth,int size,List<Blueprint.Cell> cells) {
            this.width=width;this.depth=depth;this.planned=new Blueprint.Cell[size];
            for(var c:cells)planned[(c.y()*depth+c.z())*width+c.x()]=c;
        }
        @Override public int size(){return planned.length;}
        @Override public Blueprint.Cell get(int i){
            var cell=planned[Objects.checkIndex(i,planned.length)];
            if(cell!=null)return cell;
            int row=i/width;
            return new Blueprint.Cell(i%width,row/depth,row%depth,"air");
        }
    }
    private PlacementPolicy() {}
}
