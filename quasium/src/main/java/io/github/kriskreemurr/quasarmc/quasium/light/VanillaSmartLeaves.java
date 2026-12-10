package io.github.kriskreemurr.quasarmc.quasium.light;

import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.vertex.VertexFormat;
import com.mojang.renderpearl.api.vertex.VertexFormatElement;
import io.github.kriskreemurr.quasarmc.quasium.Quasium;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Quasar Meshelium's "Smart Leaves Beyond" for GPUs where Meshelium can't draw terrain: past the slider's distance,
 * new section builds drop both faces of every back-to-back pair of cutout faces (the leaf-against-leaf faces inside
 * tree canopies, the ones Fast graphics never draws). The outer leaf faces keep their see-through look.
 *
 * <p>Vanilla's built mesh has a fixed vertex count, so dropped quads are collapsed to a point (zero area: the GPU
 * skips them before any pixel work, which is where interior leaves cost). Sections trimmed this way are rebuilt with
 * full detail when the camera comes back within the ring, a few per tick. The slider is Meshelium's own setting.</p>
 */
public final class VanillaSmartLeaves {
    private static volatile int ring;
    private static volatile int camX = Integer.MIN_VALUE, camZ;
    private static final Set<Long> TRIMMED = ConcurrentHashMap.newKeySet();
    private static java.lang.reflect.Method ringGetter;
    private static boolean looked, warned;

    private VanillaSmartLeaves() {}

    /** Client tick (only while vanilla draws terrain): camera, slider, restore trimmed sections close by. */
    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) {
            TRIMMED.clear();
            camX = Integer.MIN_VALUE;
            return;
        }
        ring = readRing();
        Vec3 cam = mc.gameRenderer.mainCamera().position();
        int cx = Mth.floor(cam.x) >> 4, cz = Mth.floor(cam.z) >> 4;
        camX = cx;
        camZ = cz;
        if (TRIMMED.isEmpty()) return;
        int r = ring;
        int restored = 0;
        for (Iterator<Long> it = TRIMMED.iterator(); it.hasNext() && restored < 16; ) {
            long k = it.next();
            // restore at the ring, trim only past ring + 1: a dead band so the two never chase each other
            if (r <= 0 || Math.max(Math.abs(SectionPos.x(k) - cx), Math.abs(SectionPos.z(k) - cz)) <= r) {
                it.remove();
                level.setSectionDirtyWithNeighbors(SectionPos.x(k), SectionPos.y(k), SectionPos.z(k));
                restored++;
            }
        }
    }

    /** One built layer of a section (worker thread). Only the cutout layer is looked at. */
    public static void apply(SectionPos section, net.minecraft.client.renderer.chunk.ChunkSectionLayer layer, MeshData mesh) {
        if (layer != net.minecraft.client.renderer.chunk.ChunkSectionLayer.CUTOUT || mesh == null) return;
        int r = ring;
        int cx = camX;
        long key = section.asLong();
        if (r <= 0 || cx == Integer.MIN_VALUE
                || Math.max(Math.abs(section.x() - cx), Math.abs(section.z() - camZ)) <= r + 1) {
            TRIMMED.remove(key);
            return;
        }
        if (ColorBridge.isForeignBuild()) return;
        try {
            if (trim(mesh)) TRIMMED.add(key);
            else TRIMMED.remove(key);
        } catch (Throwable t) {
            if (!warned) {
                warned = true;
                Quasium.LOGGER.error("Quasium smart leaves failed; this section keeps full detail", t);
            }
        }
    }

    /** Collapses both quads of each coincident opposite-facing pair. True if any were collapsed. */
    private static boolean trim(MeshData mesh) {
        MeshData.DrawState state = mesh.drawState();
        if (state.primitiveTopology() != PrimitiveTopology.QUADS) return false;
        VertexFormat format = state.format();
        VertexFormatElement pos = format.getElement("Position");
        if (pos == null || pos.format() != GpuFormat.RGB32_FLOAT) return false;
        int n = state.vertexCount();
        if (n < 8 || n % 4 != 0) return false;
        int stride = format.getVertexSize();
        ByteBuffer vb = mesh.vertexBuffer().duplicate().order(ByteOrder.nativeOrder());
        int base = vb.position();
        if (vb.remaining() < n * stride) return false;
        int quads = n / 4;
        Map<Key, Integer> open = new HashMap<>();
        boolean any = false;
        long[] corners = new long[4];
        for (int q = 0; q < quads; q++) {
            int at = base + q * 4 * stride + pos.offset();
            for (int v = 0; v < 4; v++) {
                int p = at + v * stride;
                corners[v] = pack(vb.getFloat(p), vb.getFloat(p + 4), vb.getFloat(p + 8));
            }
            java.util.Arrays.sort(corners);
            Key k = new Key(corners[0], corners[1], corners[2], corners[3]);
            Integer other = open.remove(k);
            if (other == null) {
                open.put(k, q);
                continue;
            }
            if (!opposite(vb, base, stride, pos.offset(), other, q)) {
                open.put(k, q); // same square, same facing (e.g. a duplicate overlay): keep both
                continue;
            }
            collapse(vb, base, stride, pos.offset(), other);
            collapse(vb, base, stride, pos.offset(), q);
            any = true;
        }
        return any;
    }

    private record Key(long a, long b, long c, long d) {}

    /** Corner position in 1/64 blocks (section-relative, -16..48 fits easily). */
    private static long pack(float x, float y, float z) {
        long ix = Math.round(x * 64f) + 2048, iy = Math.round(y * 64f) + 2048, iz = Math.round(z * 64f) + 2048;
        return (ix & 0xFFFFF) << 40 | (iy & 0xFFFFF) << 20 | (iz & 0xFFFFF);
    }

    /** Face normals (from the winding) point opposite ways. */
    private static boolean opposite(ByteBuffer vb, int base, int stride, int off, int qa, int qb) {
        float[] na = normal(vb, base, stride, off, qa), nb = normal(vb, base, stride, off, qb);
        return na[0] * nb[0] + na[1] * nb[1] + na[2] * nb[2] < 0f;
    }

    private static float[] normal(ByteBuffer vb, int base, int stride, int off, int q) {
        int p0 = base + q * 4 * stride + off, p1 = p0 + stride, p2 = p0 + 2 * stride;
        float ax = vb.getFloat(p1) - vb.getFloat(p0), ay = vb.getFloat(p1 + 4) - vb.getFloat(p0 + 4), az = vb.getFloat(p1 + 8) - vb.getFloat(p0 + 8);
        float bx = vb.getFloat(p2) - vb.getFloat(p0), by = vb.getFloat(p2 + 4) - vb.getFloat(p0 + 4), bz = vb.getFloat(p2 + 8) - vb.getFloat(p0 + 8);
        return new float[]{ay * bz - az * by, az * bx - ax * bz, ax * by - ay * bx};
    }

    private static void collapse(ByteBuffer vb, int base, int stride, int off, int q) {
        int p0 = base + q * 4 * stride + off;
        float x = vb.getFloat(p0), y = vb.getFloat(p0 + 4), z = vb.getFloat(p0 + 8);
        for (int v = 1; v < 4; v++) {
            int p = p0 + v * stride;
            vb.putFloat(p, x);
            vb.putFloat(p + 4, y);
            vb.putFloat(p + 8, z);
        }
    }

    private static int readRing() {
        if (!looked) {
            looked = true;
            try {
                Class<?> c = Class.forName("com.deds.meshelium.MesheliumConfig", true, VanillaSmartLeaves.class.getClassLoader());
                ringGetter = c.getMethod("smartLeavesChunks");
            } catch (Throwable t) {
                ringGetter = null;
            }
        }
        if (ringGetter == null) return 0;
        try {
            return (int) ringGetter.invoke(null);
        } catch (Throwable t) {
            return 0;
        }
    }
}
