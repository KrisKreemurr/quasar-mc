package io.github.kriskreemurr.quasarmc.quasium.light;

import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.blaze3d.vertex.SectionBufferBuilder;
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
 * <p>26.4 terrain stores one record per face plus a shared table of quad shapes, so dropped faces are removed outright:
 * the kept faces are packed to the front, the shape table follows them, and the mesh gets the smaller face count. Sections trimmed this way are rebuilt with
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
    /** Returns the mesh to keep for this layer (a trimmed copy, the same mesh, or null if nothing is left). */
    public static MeshData apply(SectionPos section, net.minecraft.client.renderer.chunk.ChunkSectionLayer layer, MeshData mesh) {
        if (layer != net.minecraft.client.renderer.chunk.ChunkSectionLayer.CUTOUT || mesh == null) return mesh;
        int r = ring;
        int cx = camX;
        long key = section.asLong();
        if (r <= 0 || cx == Integer.MIN_VALUE
                || Math.max(Math.abs(section.x() - cx), Math.abs(section.z() - camZ)) <= r + 1) {
            TRIMMED.remove(key);
            return mesh;
        }
        if (ColorBridge.isForeignBuild()) return mesh;
        try {
            MeshData trimmed = trim(mesh, layer);
            if (trimmed != mesh) TRIMMED.add(key);
            else TRIMMED.remove(key);
            return trimmed;
        } catch (Throwable t) {
            if (!warned) {
                warned = true;
                Quasium.LOGGER.error("Quasium smart leaves failed; this section keeps full detail", t);
            }
            return mesh;
        }
    }

    /**
     * Drops both faces of each coincident opposite-facing pair. Returns the same mesh if nothing was dropped.
     * Face record: packed block offset @0, baked-quad index @20; the baked-quad table (4 float corner positions per
     * shape) follows the faces, and the GPU finds it at {@code faceCount * faceSize}, so it moves down with the faces.
     */
    private static MeshData trim(MeshData mesh, net.minecraft.client.renderer.chunk.ChunkSectionLayer layer) {
        MeshData.DrawState state = mesh.drawState();
        if (state.primitiveTopology() != PrimitiveTopology.QUADS) return mesh;
        int n = state.vertexCount();
        if (n < 8 || n % 4 != 0) return mesh;
        int quads = n / 4;
        if (state.indexCount() != quads * 6) return mesh;
        int faceBytes = layer.vertexBufferFaceSize();
        int bakedBytes = layer.vertexBufferBakedFaceSize();
        int cornerBytes = bakedBytes / 4;
        ByteBuffer vb = mesh.vertexBuffer().duplicate().order(ByteOrder.nativeOrder());
        int base = vb.position();
        int tableBase = base + quads * faceBytes;
        if (vb.limit() < tableBase) return mesh;
        int tableQuads = (vb.limit() - tableBase) / bakedBytes;

        Map<Key, Integer> open = new HashMap<>();
        boolean[] drop = new boolean[quads];
        int dropped = 0;
        long[] corners = new long[4];
        float[][] normals = new float[quads][];
        for (int q = 0; q < quads; q++) {
            int fb = base + q * faceBytes;
            int packed = vb.getInt(fb);
            int quadIndex = vb.getInt(fb + 20);
            if (quadIndex < 0 || quadIndex >= tableQuads) return mesh; // not the layout we know
            float ox = SectionBufferBuilder.unpackPositionChannel(packed);
            float oy = SectionBufferBuilder.unpackPositionChannel(packed >>> 8);
            float oz = SectionBufferBuilder.unpackPositionChannel(packed >>> 16);
            int tb = tableBase + quadIndex * bakedBytes;
            for (int v = 0; v < 4; v++) {
                int p = tb + v * cornerBytes;
                corners[v] = pack(ox + vb.getFloat(p), oy + vb.getFloat(p + 4), oz + vb.getFloat(p + 8));
            }
            normals[q] = normal(vb, tb, cornerBytes);
            java.util.Arrays.sort(corners);
            Key k = new Key(corners[0], corners[1], corners[2], corners[3]);
            Integer other = open.remove(k);
            if (other == null) {
                open.put(k, q);
                continue;
            }
            float[] na = normals[other], nb = normals[q];
            if (na[0] * nb[0] + na[1] * nb[1] + na[2] * nb[2] >= 0f) {
                open.put(k, q); // same square, same facing (e.g. a duplicate overlay): keep both
                continue;
            }
            drop[other] = true;
            drop[q] = true;
            dropped += 2;
        }
        if (dropped == 0) return mesh;
        int kept = quads - dropped;
        if (kept == 0) {
            mesh.close();
            return null;
        }

        byte[] faces = new byte[quads * faceBytes];
        vb.get(base, faces);
        byte[] table = new byte[tableQuads * bakedBytes];
        vb.get(tableBase, table);
        int to = base;
        for (int q = 0; q < quads; q++) {
            if (drop[q]) continue;
            vb.put(to, faces, q * faceBytes, faceBytes);
            to += faceBytes;
        }
        vb.put(to, table);
        return new MeshData(mesh.vertexBufferSlice(), new MeshData.DrawState(kept * 4, kept * 6,
                state.primitiveTopology(), com.mojang.renderpearl.api.pipeline.IndexType.least(kept * 4)));
    }

    private record Key(long a, long b, long c, long d) {}

    /** Corner position in 1/64 blocks (section-relative, -16..48 fits easily). */
    private static long pack(float x, float y, float z) {
        long ix = Math.round(x * 64f) + 2048, iy = Math.round(y * 64f) + 2048, iz = Math.round(z * 64f) + 2048;
        return (ix & 0xFFFFF) << 40 | (iy & 0xFFFFF) << 20 | (iz & 0xFFFFF);
    }

    /** Face normal from the winding of the shape's first three corners. */
    private static float[] normal(ByteBuffer vb, int tb, int cornerBytes) {
        int p0 = tb, p1 = tb + cornerBytes, p2 = tb + 2 * cornerBytes;
        float ax = vb.getFloat(p1) - vb.getFloat(p0), ay = vb.getFloat(p1 + 4) - vb.getFloat(p0 + 4), az = vb.getFloat(p1 + 8) - vb.getFloat(p0 + 8);
        float bx = vb.getFloat(p2) - vb.getFloat(p0), by = vb.getFloat(p2 + 4) - vb.getFloat(p0 + 4), bz = vb.getFloat(p2 + 8) - vb.getFloat(p0 + 8);
        return new float[]{ay * bz - az * by, az * bx - ax * bz, ax * by - ay * bx};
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
