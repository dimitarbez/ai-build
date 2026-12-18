package com.example.aibuild.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents a Minecraft building plan with size and block specifications
 */
public class BuildPlan {
    public String name;
    public Size size;
    public List<BlockSpec> blocks;
    
    // Compact format parsing
    public List<Number> s;        // [x, y, z]
    public List<List<Object>> b;  // [[x,y,z,m], [x,y,z,m,layer], [x,y,z,m,st,layer], ...]
    public List<String> st;       // Optional state table for compact v2
    
    /**
     * Convert compact format to expanded format
     * Compact format: s=[x,y,z], b=[[x,y,z,m],...]
     * Expanded format: size={x,y,z}, blocks=[{dx,dy,dz,material},...]
     */
    public void expandCompact(String[] materialNames) {
        if (s != null && b != null) {
            if (s.size() < 3) {
                throw new IllegalArgumentException("Compact size array 's' must contain 3 values");
            }
            size = new Size();
            size.x = asInt(s.get(0), "s[0]");
            size.y = asInt(s.get(1), "s[1]");
            size.z = asInt(s.get(2), "s[2]");
            
            blocks = new ArrayList<>(b.size());
            for (int i = 0; i < b.size(); i++) {
                List<Object> block = b.get(i);
                if (block == null || block.size() < 4) {
                    throw new IllegalArgumentException("Invalid compact block at index " + i);
                }

                BlockSpec spec = new BlockSpec();
                spec.dx = asInt(block.get(0), "b[" + i + "][0]");
                spec.dy = asInt(block.get(1), "b[" + i + "][1]");
                spec.dz = asInt(block.get(2), "b[" + i + "][2]");
                int matId = asInt(block.get(3), "b[" + i + "][3]");
                spec.material = (matId >= 0 && matId < materialNames.length) 
                    ? materialNames[matId] : materialNames[0];

                // Compact v2: [x,y,z,m,st,layer]
                if (block.size() >= 6) {
                    int stateId = asInt(block.get(4), "b[" + i + "][4]");
                    if (stateId >= 0) {
                        if (st == null || stateId >= st.size()) {
                            throw new IllegalArgumentException("Invalid state ID " + stateId + " at block index " + i);
                        }
                        spec.blockData = st.get(stateId);
                    }
                    spec.layer = asInt(block.get(5), "b[" + i + "][5]");
                } else if (block.size() == 5) {
                    // Compatibility: optional layer in position 4 when no state table is used
                    spec.layer = asInt(block.get(4), "b[" + i + "][4]");
                }
                blocks.add(spec);
            }
        }
    }

    private int asInt(Object value, String path) {
        if (!(value instanceof Number n)) {
            throw new IllegalArgumentException("Expected number at " + path);
        }
        return n.intValue();
    }
}
