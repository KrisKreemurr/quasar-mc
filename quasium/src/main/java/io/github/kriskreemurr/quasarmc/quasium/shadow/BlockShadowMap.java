package io.github.kriskreemurr.quasarmc.quasium.shadow;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * Quasium block shadows, stage 1: a 64x64x64-block map around the camera, 1 bit per block, in two layers:
 * <b>solid</b> (full collision cube that blocks light) and <b>leaves</b>. No longer what casts the shadows (the
 * terrain meshes drawn from the sun do, see PlayerShadows): it tells the terrain maps when blocks changed
 * ({@link #editVersion}) and fades the shadow out by sky light in caves and indoors.
 *
 * <p>Built per chunk section (16x16x16). The map's origin moves in whole sections as the camera moves; sections still
 * inside the map are kept and new ones are read first. Block and light changes: Minecraft marks a section dirty to
 * re-mesh it ({@code LevelExtractor.setSectionDirty}); that mark re-reads it here too ({@link #markDirty}), so a
 * section is only read again when something in it changed. A slow time-based sweep (one section per
 * {@link #SWEEP_NANOS}) catches anything changed without a mark.</p>
 *
 * <p>Quasar MC shadow-cache-1: before, one section (4096 blocks, plus a sky-light lookup per open block) was re-read
 * every frame round-robin: ~450 sections/s at 450 FPS, ~7 % of the render thread in the 2026-12-10 profile.</p>
 */
final class BlockShadowMap {
    static final int SIZE = 64;
    static final int WORDS = SIZE * SIZE * SIZE / 32;       // 8192 ints = 32 KB per layer
    private static final int S = SIZE / 16;                  // sections per axis
    /** at most this many sections read per frame (new or changed); the rest wait for later frames */
    private static final int SECTIONS_PER_FRAME = 2;
    /** safety sweep: one section re-read this often even without a change mark (full map every ~6 s) */
    private static final long SWEEP_NANOS = 100_000_000L;
    private long lastSweep;
    /** sections Minecraft marked dirty (world section coords packed), from any thread; drained in update() */
    private static final it.unimi.dsi.fastutil.longs.LongOpenHashSet MARKED = new it.unimi.dsi.fastutil.longs.LongOpenHashSet();
    private boolean[] stale = new boolean[(SIZE / 16) * (SIZE / 16) * (SIZE / 16)];
    /** sections read, for F3 */
    static int reads;

    /** Minecraft marked section sx/sy/sz (section coordinates) dirty: re-read it if it's in the map. Any thread. */
    static void markDirty(int sx, int sy, int sz) {
        synchronized (MARKED) {
            MARKED.add(net.minecraft.core.SectionPos.asLong(sx, sy, sz));
        }
    }
    /** per block state: full light-blocking cube (position-independent for almost every block) */
    private final java.util.IdentityHashMap<BlockState, Boolean> fullCube = new java.util.IdentityHashMap<>();

    private int[] solid = new int[WORDS], leaves = new int[WORDS];
    /**
     * Sky light of open blocks in 4 steps (2 bits: lo + hi): 0 = 13-15, 1 = 10-12, 2 = 6-9, 3 = below 6. The shadow
     * fades with it (vanilla already darkens caves and deep indoors), so there is no hard edge at cave mouths.
     */
    private int[] skyLo = new int[WORDS], skyHi = new int[WORDS];
    private final ByteBuffer skyHiBytes = ByteBuffer.allocateDirect(WORDS * 4).order(ByteOrder.LITTLE_ENDIAN);

    private static int skyStep(int sky) {
        return sky >= 13 ? 0 : sky >= 10 ? 1 : sky >= 6 ? 2 : 3;
    }
    private boolean[] ready = new boolean[S * S * S];
    private int ox = Integer.MIN_VALUE, oy, oz;
    private ClientLevel level;
    private int cursor;
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
    private final ByteBuffer solidBytes = ByteBuffer.allocateDirect(WORDS * 4).order(ByteOrder.LITTLE_ENDIAN);
    private final ByteBuffer leavesBytes = ByteBuffer.allocateDirect(WORDS * 4).order(ByteOrder.LITTLE_ENDIAN);
    private boolean dirty = true;
    /** bumped whenever the map's contents change (block changes, loading, moving) */
    private long version;

    long version() { return version; }
    /**
     * Bumped only by real changes (block edits, chunks arriving, world change), not by the map sliding along with
     * the camera or reading sections that just slid in: those were already in the terrain maps, so moving around
     * must not redraw them.
     */
    long editVersion() { return editVersion; }
    private long editVersion;

    int originX() { return ox; }
    int originY() { return oy; }
    int originZ() { return oz; }

    /** Keep the map around {@code cam} and read a few sections. Cheap: at most a few sections per frame. */
    void update(ClientLevel lvl, Vec3 cam) {
        int nox = ((int) Math.floor(cam.x) + 8 >> 4 << 4) - SIZE / 2;
        int noy = ((int) Math.floor(cam.y) + 8 >> 4 << 4) - SIZE / 2;
        int noz = ((int) Math.floor(cam.z) + 8 >> 4 << 4) - SIZE / 2;
        if (lvl != level) {
            level = lvl;
            java.util.Arrays.fill(solid, 0);
            java.util.Arrays.fill(leaves, 0);
            java.util.Arrays.fill(skyLo, 0);
            java.util.Arrays.fill(skyHi, 0);
            java.util.Arrays.fill(ready, false);
            java.util.Arrays.fill(stale, false);
            ox = nox; oy = noy; oz = noz;
            dirty = true; version++; editVersion++;
        } else if (nox != ox || noy != oy || noz != oz) {
            shift(nox, noy, noz);
        }
        drainMarks();
        // sections not read yet first, then changed ones, then a slow sweep
        int done = 0;
        for (int i = 0; i < ready.length && done < SECTIONS_PER_FRAME; i++) {
            if (!ready[i]) { read(i); done++; }
        }
        for (int i = 0; i < stale.length && done < SECTIONS_PER_FRAME; i++) {
            if (stale[i]) { read(i); done++; }
        }
        long now = System.nanoTime();
        if (done < SECTIONS_PER_FRAME && now - lastSweep >= SWEEP_NANOS) {
            lastSweep = now;
            read(cursor);
            cursor = (cursor + 1) % ready.length;
        }
    }

    private void drainMarks() {
        long[] keys;
        synchronized (MARKED) {
            if (MARKED.isEmpty()) return;
            keys = MARKED.toLongArray();
            MARKED.clear();
        }
        if (ox == Integer.MIN_VALUE) return;
        for (long k : keys) {
            int sx = (net.minecraft.core.SectionPos.x(k) << 4) - ox >> 4;
            int sy = (net.minecraft.core.SectionPos.y(k) << 4) - oy >> 4;
            int sz = (net.minecraft.core.SectionPos.z(k) << 4) - oz >> 4;
            if (sx < 0 || sy < 0 || sz < 0 || sx >= S || sy >= S || sz >= S) continue;
            stale[sectionIndex(sx, sy, sz)] = true;
        }
    }

    /** Uploadable copies (only rebuilt when something changed). */
    ByteBuffer blockingBytes() { refreshBytes(); return solidBytes.position(0).limit(WORDS * 4); }
    ByteBuffer skyHiBytes() { refreshBytes(); return skyHiBytes.position(0).limit(WORDS * 4); }
    ByteBuffer roofBytes() { refreshBytes(); return leavesBytes.position(0).limit(WORDS * 4); }

    /** highest map row (y) holding anything that blocks sunlight, -1 = none */
    int maxY() { refreshBytes(); return maxY; }
    private int maxY = -1;

    private void refreshBytes() {
        if (!dirty) return;
        // layer 1 ("solidBytes"): anything that blocks sunlight (solid or leaves) - one lookup per ray step
        // layer 2 ("leavesBytes"): open blocks with little sky light - the cave / deep-indoors test
        java.nio.IntBuffer a = solidBytes.clear().asIntBuffer();
        java.nio.IntBuffer b = leavesBytes.clear().asIntBuffer();
        java.nio.IntBuffer c = skyHiBytes.clear().asIntBuffer();
        int top = -1;
        int perRow = SIZE * SIZE / 32;
        for (int w = 0; w < WORDS; w++) {
            int any = solid[w] | leaves[w];
            a.put(any);
            b.put(skyLo[w]);
            c.put(skyHi[w]);
            if (any != 0) top = Math.max(top, w / perRow);
        }
        maxY = top;
        solidBytes.position(0).limit(WORDS * 4);
        leavesBytes.position(0).limit(WORDS * 4);
        dirty = false;
    }

    private void shift(int nox, int noy, int noz) {
        int[] ns = new int[WORDS], nl = new int[WORDS], nd = new int[WORDS], nh = new int[WORDS];
        boolean[] nr = new boolean[ready.length];
        boolean[] nst = new boolean[stale.length];
        for (int sy = 0; sy < S; sy++) for (int sz = 0; sz < S; sz++) for (int sx = 0; sx < S; sx++) {
            // where this new section sits in the old map
            int osx = sx + (nox - ox) / 16, osy = sy + (noy - oy) / 16, osz = sz + (noz - oz) / 16;
            if (osx < 0 || osy < 0 || osz < 0 || osx >= S || osy >= S || osz >= S) continue;
            if (!ready[sectionIndex(osx, osy, osz)]) continue;
            for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
                int from = index(osx * 16 + x, osy * 16 + y, osz * 16 + z);
                int to = index(sx * 16 + x, sy * 16 + y, sz * 16 + z);
                if (get(solid, from)) set(ns, to);
                if (get(leaves, from)) set(nl, to);
                if (get(skyLo, from)) set(nd, to);
                if (get(skyHi, from)) set(nh, to);
            }
            nr[sectionIndex(sx, sy, sz)] = true;
            nst[sectionIndex(sx, sy, sz)] = stale[sectionIndex(osx, osy, osz)];
        }
        solid = ns; leaves = nl; skyLo = nd; skyHi = nh; ready = nr; stale = nst;
        ox = nox; oy = noy; oz = noz;
        dirty = true; version++;
    }

    private void read(int si) {
        int sx = si % S, sz = (si / S) % S, sy = si / (S * S);
        int wx = ox + sx * 16, wy = oy + sy * 16, wz = oz + sz * 16;
        boolean changed = false, refresh = ready[si];
        LevelChunk chunk = level.getChunkSource().getChunk(wx >> 4, wz >> 4, false);
        LevelChunkSection section = null;
        if (chunk != null) {
            int idx = level.getSectionIndexFromSectionY(wy >> 4);
            if (idx >= 0 && idx < chunk.getSections().length) section = chunk.getSections()[idx];
        }
        for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
            boolean isSolid = false, isLeaf = false;
            if (section != null && !section.hasOnlyAir()) {
                BlockState s = section.getBlockState(x, y, z);
                if (!s.isAir()) {
                    if (s.is(BlockTags.LEAVES)) {
                        isLeaf = true;
                    } else if (s.canOcclude()) {
                        Boolean full = fullCube.get(s);
                        if (full == null) {
                            pos.set(wx + x, wy + y, wz + z);
                            full = s.isCollisionShapeFullBlock(level, pos);
                            fullCube.put(s, full);
                        }
                        isSolid = full;
                    }
                }
            }
            int step = 0;
            if (!isSolid && !isLeaf) {
                pos.set(wx + x, wy + y, wz + z);
                step = skyStep(level.getBrightness(net.minecraft.world.level.LightLayer.SKY, pos));
            }
            int i = index(sx * 16 + x, sy * 16 + y, sz * 16 + z);
            changed |= put(solid, i, isSolid);
            changed |= put(leaves, i, isLeaf);
            // sky light changes don't move shadows: only the upload needs refreshing
            if (put(skyLo, i, (step & 1) != 0)) dirty = true;
            if (put(skyHi, i, (step & 2) != 0)) dirty = true;
        }
        ready[si] = true;
        stale[si] = false;
        reads++;
        if (changed) { dirty = true; version++; if (refresh) editVersion++; }
    }

    private static int sectionIndex(int sx, int sy, int sz) { return sx + S * (sz + S * sy); }
    /** must match the shader: x + 64 * (z + 64 * y) */
    private static int index(int x, int y, int z) { return x + SIZE * (z + SIZE * y); }
    private static boolean get(int[] a, int i) { return (a[i >> 5] & (1 << (i & 31))) != 0; }
    private static void set(int[] a, int i) { a[i >> 5] |= 1 << (i & 31); }
    private static boolean put(int[] a, int i, boolean v) {
        int bit = 1 << (i & 31);
        int old = a[i >> 5];
        int now = v ? old | bit : old & ~bit;
        a[i >> 5] = now;
        return now != old;
    }
}
