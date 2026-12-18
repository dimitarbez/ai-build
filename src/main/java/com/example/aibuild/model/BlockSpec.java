package com.example.aibuild.model;

/**
 * Represents a single block in a building plan with relative coordinates and material
 */
public class BlockSpec {
    public int dx, dy, dz;
    public String material;
    public String blockData; // Optional block state string, e.g. "[facing=north]"
    public Integer layer;    // Optional layer hint: 0=foundation/frame, 1=shell/roof, 2=detail/decor
    
    public BlockSpec() {}
    
    public BlockSpec(int dx, int dy, int dz, String material) {
        this.dx = dx;
        this.dy = dy;
        this.dz = dz;
        this.material = material;
    }

    public BlockSpec(int dx, int dy, int dz, String material, String blockData, Integer layer) {
        this.dx = dx;
        this.dy = dy;
        this.dz = dz;
        this.material = material;
        this.blockData = blockData;
        this.layer = layer;
    }
}
