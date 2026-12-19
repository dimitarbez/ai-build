package com.example.aibuild.architect;

import java.util.ArrayList;
import java.util.List;

/** World-independent geometry and a bounded sample of the actual preflight differences. */
final class SitePreview {
    static final int LIFETIME_SECONDS = 60;
    static final int FRAME_TICKS = 10;
    static final int POINTS_PER_TICK = 8;
    static final int MAX_FRAME_POINTS = 72;
    private static final double RADIUS_SQUARED = 36 * 36;
    private static final int BINS = 8;
    private static final int SAMPLE_BANDS = 2;
    private static final int FRAME_OUTLINE = 48;
    private static final int FRAME_PER_EFFECT = 8;

    enum Effect { OUTLINE, PLACE, REPLACE, CLEAR }

    record Bounds(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        static Bounds enclosing(int[] a, int[] b) {
            return new Bounds(Math.min(a[0], b[0]), Math.min(a[1], b[1]), Math.min(a[2], b[2]),
                Math.max(a[0], b[0]), Math.max(a[1], b[1]), Math.max(a[2], b[2]));
        }
        String coordinates() {
            return minX + ", " + minY + ", " + minZ + " → " + maxX + ", " + maxY + ", " + maxZ;
        }
    }

    record Dot(double x, double y, double z, Effect effect) {
        boolean isNear(double px, double py, double pz) {
            double dx = x - px, dy = y - py, dz = z - pz;
            return dx * dx + dy * dy + dz * dz <= RADIUS_SQUARED;
        }
    }

    static Effect difference(boolean wasAir, boolean willBeAir, boolean sameState) {
        if (sameState || wasAir && willBeAir) return null;
        if (willBeAir) return Effect.CLEAR;
        return wasAir ? Effect.PLACE : Effect.REPLACE;
    }

    private final Bounds bounds;
    private final List<Dot> corners;
    private final List<Dot> outline;
    private final Dot[][] samples = new Dot[Effect.values().length][BINS * BINS * SAMPLE_BANDS];
    private final int[] counts = new int[Effect.values().length];
    private int tiles;
    private final int[] fluids = new int[PlacementPolicy.Fluid.values().length];

    SitePreview(Bounds bounds, boolean replacesGround) {
        this.bounds = bounds;
        // In replace mode the base is one block below the player's original feet.
        // Keep the floor outline just above that layer so it isn't buried in existing grass.
        double floor = bounds.minY + (replacesGround ? 1.10 : 0.10);
        double top = bounds.maxY + 1.10;
        double minX = bounds.minX, minZ = bounds.minZ, maxX = bounds.maxX + 1.0, maxZ = bounds.maxZ + 1.0;
        var points = new ArrayList<Dot>();
        ring(points, minX, maxX, floor, minZ, maxZ, 1.6);
        ring(points, minX, maxX, top, minZ, maxZ, 2.6);
        var vertices = new ArrayList<Dot>(8);
        for (double x : new double[]{minX, maxX}) {
            for (double z : new double[]{minZ, maxZ}) {
                vertices.add(new Dot(x, floor, z, Effect.OUTLINE));
                vertices.add(new Dot(x, top, z, Effect.OUTLINE));
                line(points, x, floor, z, x, top, z, 2.2);
            }
        }
        corners = List.copyOf(vertices);
        outline = List.copyOf(points);
    }

    Bounds bounds() { return bounds; }
    int count(Effect effect) { return counts[effect.ordinal()]; }
    int fluidCount(PlacementPolicy.Fluid fluid) { return fluids[fluid.ordinal()]; }
    boolean changesFluid() {
        for (int count : fluids) if (count != 0) return true;
        return false;
    }
    int tileCount() { return tiles; }
    void recordTile() { tiles++; }
    void recordFluid(PlacementPolicy.Fluid fluid) {
        if (fluid != null) fluids[fluid.ordinal()]++;
    }

    void record(Effect effect, int x, int y, int z) {
        if (effect == null) return;
        int bx = (x - bounds.minX) * BINS / (bounds.maxX - bounds.minX + 1);
        int bz = (z - bounds.minZ) * BINS / (bounds.maxZ - bounds.minZ + 1);
        int band = y - bounds.minY <= 2 ? 0 : 1;
        int i = (band * BINS + bz) * BINS + bx;
        int kind = effect.ordinal();
        counts[kind]++;
        Dot prior = samples[kind][i];
        // Show top-facing markers rather than burying every marker at the center of solid terrain.
        if (prior == null || y + 1.12 > prior.y)
            samples[kind][i] = new Dot(x + 0.5, y + 1.12, z + 0.5, effect);
    }

    List<Dot> frame(double x, double y, double z, boolean includeEffects) {
        var frame = new ArrayList<Dot>(MAX_FRAME_POINTS);
        var nearby = new ArrayList<Dot>();
        for (Dot dot : corners) if (dot.isNear(x, y, z)) frame.add(dot);
        for (Dot dot : outline) if (dot.isNear(x, y, z)) nearby.add(dot);
        addSpaced(nearby, FRAME_OUTLINE - frame.size(), frame);
        if (includeEffects) {
            for (Effect effect : Effect.values()) {
                if (effect == Effect.OUTLINE) continue;
                nearby.clear();
                for (Dot dot : samples[effect.ordinal()])
                    if (dot != null && dot.isNear(x, y, z)) nearby.add(dot);
                addSpaced(nearby, FRAME_PER_EFFECT, frame);
            }
        }
        return frame;
    }

    private static void addSpaced(List<Dot> source, int limit, List<Dot> out) {
        if (source.size() <= limit) out.addAll(source);
        else for (int i = 0; i < limit; i++) out.add(source.get((int) ((i + 0.5) * source.size() / limit)));
    }

    private static void ring(List<Dot> dots, double minX, double maxX, double y, double minZ, double maxZ, double step) {
        line(dots, minX, y, minZ, maxX, y, minZ, step);
        line(dots, maxX, y, minZ, maxX, y, maxZ, step);
        line(dots, maxX, y, maxZ, minX, y, maxZ, step);
        line(dots, minX, y, maxZ, minX, y, minZ, step);
    }

    private static void line(List<Dot> dots, double x1, double y1, double z1, double x2, double y2, double z2,
                             double step) {
        int intervals = (int) Math.ceil(Math.max(Math.max(Math.abs(x1 - x2), Math.abs(y1 - y2)), Math.abs(z1 - z2)) / step);
        for (int i = 1; i < intervals; i++) {
            double t = i / (double) intervals;
            dots.add(new Dot(x1 + (x2 - x1) * t, y1 + (y2 - y1) * t, z1 + (z2 - z1) * t, Effect.OUTLINE));
        }
    }
}
