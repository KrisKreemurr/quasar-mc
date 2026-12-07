package io.github.kriskreemurr.quasarmc.quasium.light;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.Level;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Light colours that depend on the spot, not on the block: other mods say "the light at this block is this colour"
 * (Quasar Fairy Lights: every bulb on a string, every placed lamp). Round light asks here first and falls back to
 * {@link LightColors}' table. Client side only; nothing is saved or sent.
 *
 * <p>Other mods call it by reflection (no compile dependency on Quasium):
 * {@code set(String dimension, long blockPos, int rgb)} / {@code clear(String dimension, long blockPos)}, where
 * dimension is {@code level.dimension().toString()}, blockPos is {@code BlockPos.asLong()} and rgb is 0xRRGGBB.
 * Call them on the client thread; a change redraws the chunk sections the light can reach.
 */
public final class LightColorHooks {
    private static final Map<String, Map<Long, float[]>> BY_DIMENSION = new ConcurrentHashMap<>();
    private static volatile boolean any;
    // F3: what arrived and what the light builds found
    private static final java.util.concurrent.atomic.LongAdder SETS = new java.util.concurrent.atomic.LongAdder(),
            HITS = new java.util.concurrent.atomic.LongAdder(), MISSES = new java.util.concurrent.atomic.LongAdder();
    private static long statTime;
    private static String line = "Spot colours: none";

    private LightColorHooks() {}

    /** Sets the colour of the light at a block. Unchanged colours cost nothing. */
    public static void set(String dimension, long pos, int rgb) {
        float r = ((rgb >> 16) & 255) / 255f, g = ((rgb >> 8) & 255) / 255f, b = (rgb & 255) / 255f;
        float m = Math.max(r, Math.max(g, b));
        if (m <= 0f) { // black: no colour of its own, the table decides
            clear(dimension, pos);
            return;
        }
        float[] c = {r / m, g / m, b / m};
        SETS.increment();
        Map<Long, float[]> map = BY_DIMENSION.computeIfAbsent(dimension, k -> new ConcurrentHashMap<>());
        float[] old = map.put(pos, c);
        any = true;
        if (old == null || Math.abs(old[0] - c[0]) + Math.abs(old[1] - c[1]) + Math.abs(old[2] - c[2]) > 1e-3f) {
            redraw(dimension, pos);
        }
    }

    /** Forgets the light at a block (the table's colour applies again). */
    public static void clear(String dimension, long pos) {
        Map<Long, float[]> map = BY_DIMENSION.get(dimension);
        if (map != null && map.remove(pos) != null) redraw(dimension, pos);
    }

    /** Forgets everything in a dimension (or all, with null): leaving a world. */
    public static void clearAll(String dimension) {
        if (dimension == null) BY_DIMENSION.clear();
        else BY_DIMENSION.remove(dimension);
    }

    /** The colour set for this spot (r, g, b with max = 1), or null. Any thread. */
    static float[] get(Level level, BlockPos pos) {
        if (!any) return null;
        Level l = level != null ? level : Minecraft.getInstance().level;
        if (l == null) return null;
        Map<Long, float[]> map = BY_DIMENSION.get(l.dimension().toString());
        float[] c = map == null ? null : map.get(pos.asLong());
        if (c != null) HITS.increment();
        else MISSES.increment();
        return c;
    }

    /** F3: spots known here, and in the last seconds: colours received, light builds that used / missed one. */
    public static String f3Line() {
        long now = System.nanoTime();
        if (now - statTime > 2_000_000_000L) {
            int spots = 0;
            ClientLevel level = Minecraft.getInstance().level;
            Map<Long, float[]> map = level == null ? null : BY_DIMENSION.get(level.dimension().toString());
            if (map != null) spots = map.size();
            line = "Spot colours: " + spots + " spots here; last 2 s: " + SETS.sumThenReset() + " set, light builds "
                    + HITS.sumThenReset() + " used, " + MISSES.sumThenReset() + " missed";
            statTime = now;
        }
        return line;
    }

    private static void redraw(String dimension, long pos) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || !level.dimension().toString().equals(dimension)) return;
        level.setSectionDirtyWithNeighbors(SectionPos.blockToSectionCoord(BlockPos.getX(pos)),
                SectionPos.blockToSectionCoord(BlockPos.getY(pos)), SectionPos.blockToSectionCoord(BlockPos.getZ(pos)));
    }
}
