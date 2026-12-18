package com.example.aibuild;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BlockPlacerTest {

    @Test
    void testAdaptiveRateAtHealthyTpsUsesBaseRate() {
        int rate = BlockPlacer.calculateAdaptiveRate(300, 80, 600, 19.2, 20.0);
        assertEquals(300, rate);
    }

    @Test
    void testAdaptiveRateDropsWhenTpsDrops() {
        int rate = BlockPlacer.calculateAdaptiveRate(300, 80, 600, 19.2, 12.0);
        assertEquals(188, rate); // round(300 * (12/19.2))
    }

    @Test
    void testAdaptiveRateRespectsMinimum() {
        int rate = BlockPlacer.calculateAdaptiveRate(300, 80, 600, 19.2, 2.0);
        assertEquals(80, rate);
    }

    @Test
    void testAdaptiveRateRespectsMaximum() {
        int rate = BlockPlacer.calculateAdaptiveRate(700, 80, 600, 19.2, 20.0);
        assertEquals(600, rate);
    }
}
