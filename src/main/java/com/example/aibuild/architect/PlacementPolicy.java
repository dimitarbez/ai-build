package com.example.aibuild.architect;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.bukkit.Material;

/** Deliberate full-volume replacement; the caller still checks state and protection hooks. */
final class PlacementPolicy {
    private static final Set<Material> PROTECTED = Set.of(
        Material.BEDROCK, Material.BARRIER, Material.END_PORTAL, Material.NETHER_PORTAL,
        Material.END_PORTAL_FRAME, Material.END_GATEWAY, Material.MOVING_PISTON,
        Material.WATER, Material.LAVA, Material.BUBBLE_COLUMN
    );
    static boolean isReplacement(String prompt) {
        return prompt.equalsIgnoreCase("replace") || prompt.toLowerCase(Locale.ROOT).startsWith("replace ");
    }
    static boolean canPlace(Material material, boolean replace) {
        return material.isAir() || (replace && !PROTECTED.contains(material));
    }
    static final int MAX_REPLACE_VOLUME=100_000;
    static List<Blueprint.Cell> volume(Design d,List<Blueprint.Cell> blueprint) {
        return volume(d.width(),d.depth(),d.height(),blueprint);
    }
    static List<Blueprint.Cell> volume(int w,int depth,int h,List<Blueprint.Cell> blueprint) {
        int size=w*h*depth;
        if(size>MAX_REPLACE_VOLUME)throw new IllegalArgumentException(
            "Replace can check up to 100,000 blocks of volume; this is "+size+". Use a smaller footprint or build in a clear area without replace.");
        var cells=new Blueprint.Cell[size];
        for(var c:blueprint)cells[(c.y()*depth+c.z())*w+c.x()]=c;
        var out=new ArrayList<Blueprint.Cell>(cells.length);
        for(int y=0;y<h;y++)for(int z=0;z<depth;z++)for(int x=0;x<w;x++){
            var c=cells[(y*depth+z)*w+x];
            out.add(c==null?new Blueprint.Cell(x,y,z,"air"):c);
        }
        return List.copyOf(out);
    }
    private PlacementPolicy() {}
}
