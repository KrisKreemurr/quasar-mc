package io.github.kriskreemurr.quasarmc.quasium.light;

import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.vertex.VertexFormat;
import com.mojang.renderpearl.api.vertex.VertexFormatElement;
import io.github.kriskreemurr.quasarmc.quasium.Quasium;
import io.github.kriskreemurr.quasarmc.quasium.QuasiumConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.SectionPos;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayDeque;

/**
 * Colored light for GPUs that can't run Quasar Meshelium (no mesh shaders, e.g. GTX 10-series): the light color is
 * baked into the terrain's vertex colors when a section is built, so vanilla's renderer draws it at no per-frame cost.
 *
 * <p>Same rule as the Meshelium shader and {@link EntityTint}: only the light that block light adds on top of
 * daylight takes its color, compared on vanilla's brightness curve. Daylight changes (dusk, dawn) can't reach baked
 * colors, so when the sky darkness level steps, the sections that hold colored light are rebuilt a few per tick.</p>
 *
 * <p>Does nothing while Meshelium draws the terrain (its shader colors the light; baking too would double it).</p>
 */
public final class VanillaColorLight {
    private static final String MESH_STATE = "VULKAN_MESH_SHADERS";

    /** 1 - skyDarken/15 when the current builds started (read on worker threads). */
    private static volatile float day = 1f;
    /** Meshelium decided: 0 unknown, 1 Meshelium draws terrain, 2 vanilla draws terrain. */
    private static volatile int backend;
    private static java.lang.reflect.Method gateState;
    private static boolean gateLooked;
    private static int lastDarken = -1;
    private static final ArrayDeque<Long> REBUILD = new ArrayDeque<>();
    private static boolean warned;

    private VanillaColorLight() {}

    /** True when section builds should bake light colors into vertex colors. */
    public static boolean active() {
        return QuasiumConfig.coloredLight && backend == 2;
    }

    /** For F3 / settings: true once we know vanilla (not Meshelium) draws the terrain. */
    public static boolean vanillaTerrain() {
        return backend == 2;
    }

    /** Client tick: find out who draws terrain, follow daylight. */
    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (backend == 0) {
            int b = decideBackend();
            if (b != 0) {
                backend = b;
                Quasium.LOGGER.info("Quasium colored light: {}", b == 2
                        ? "baked into terrain vertices (Quasar Meshelium isn't drawing terrain on this GPU)"
                        : "drawn by Quasar Meshelium");
                if (b == 2 && level != null && QuasiumConfig.coloredLight) mc.levelExtractor.allChanged();
            }
        }
        if (level == null) {
            lastDarken = -1;
            REBUILD.clear();
            return;
        }
        if (backend == 2) VanillaSmartLeaves.tick();
        int darken = level.getSkyDarken();
        day = 1f - darken / 15f;
        if (!active()) {
            lastDarken = darken;
            return;
        }
        if (lastDarken >= 0 && darken != lastDarken) {
            REBUILD.clear();
            REBUILD.addAll(ColorBridge.coloredSections());
        }
        lastDarken = darken;
        // a few per tick: a dusk step re-meshes lit sections over a second or two instead of in one hitch
        for (int i = 0; i < 12 && !REBUILD.isEmpty(); i++) {
            long k = REBUILD.poll();
            level.setSectionDirtyWithNeighbors(SectionPos.x(k), SectionPos.y(k), SectionPos.z(k));
        }
    }

    /** Colored Light switched on/off: rebuild so baked colors appear/disappear. */
    public static void applySetting() {
        if (backend != 2) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) mc.levelExtractor.allChanged();
    }

    private static int decideBackend() {
        if (!gateLooked) {
            gateLooked = true;
            try {
                Class<?> c = Class.forName("com.deds.meshelium.MesheliumGate", true, VanillaColorLight.class.getClassLoader());
                gateState = c.getMethod("state");
            } catch (Throwable t) {
                gateState = null; // no Meshelium installed
            }
        }
        if (gateState == null) return 2;
        try {
            Object s = gateState.invoke(null);
            String name = s == null ? "UNKNOWN" : ((Enum<?>) s).name();
            if (name.equals("UNKNOWN")) return 0;
            return name.equals(MESH_STATE) ? 1 : 2;
        } catch (Throwable t) {
            return 2;
        }
    }

    /**
     * Bakes light colors into one built layer of a section (worker thread, before upload). Vertex positions are
     * section-relative; light is read from the vertex itself (round light already applied).
     */
    public static void bake(SectionPos section, MeshData mesh) {
        if (mesh == null || ColorBridge.isForeignBuild()) return;
        try {
            MeshData.DrawState state = mesh.drawState();
            VertexFormat format = state.format();
            VertexFormatElement pos = format.getElement("Position");
            VertexFormatElement col = format.getElement("Color");
            VertexFormatElement uv2 = format.getElement("UV2");
            if (pos == null || col == null || uv2 == null || pos.format() != GpuFormat.RGB32_FLOAT
                    || col.format() != GpuFormat.RGBA8_UNORM) return;
            int stride = format.getVertexSize();
            int n = state.vertexCount();
            ByteBuffer vb = mesh.vertexBuffer().duplicate().order(ByteOrder.nativeOrder());
            int base = vb.position();
            if (vb.remaining() < n * stride) return;
            int ox = section.minBlockX(), oy = section.minBlockY(), oz = section.minBlockZ();
            float dayNow = day;
            for (int v = 0; v < n; v++) {
                int at = base + v * stride;
                int light = vb.getInt(at + uv2.offset()); // block in the low 16 bits, sky in the high (level * 16)
                float block = (light & 0xFFFF) / 16f;
                if (block < 0.5f) continue;
                float sky = ((light >>> 16) & 0xFFFF) / 16f;
                float blockB = brightness(block), skyB = brightness(sky * dayNow);
                if (blockB <= skyB + 0.02f) continue;
                float px = vb.getFloat(at + pos.offset()) + ox;
                float py = vb.getFloat(at + pos.offset() + 4) + oy;
                float pz = vb.getFloat(at + pos.offset() + 8) + oz;
                int rgb = colorAt(px, py, pz);
                if (rgb < 0) continue;
                float strength = (blockB - skyB) / blockB * 0.85f; // vanilla already warms block light (see EntityTint)
                int c = at + col.offset();
                scale(vb, c, ((rgb >> 16) & 0xFF) / 255f, strength);
                scale(vb, c + 1, ((rgb >> 8) & 0xFF) / 255f, strength);
                scale(vb, c + 2, (rgb & 0xFF) / 255f, strength);
            }
        } catch (Throwable t) {
            if (!warned) {
                warned = true;
                Quasium.LOGGER.error("Quasium baked colored light failed; this section stays uncolored", t);
            }
        }
    }

    private static void scale(ByteBuffer vb, int at, float channel, float strength) {
        int b = vb.get(at) & 0xFF;
        float f = 1f + (channel - 1f) * strength;
        vb.put(at, (byte) Math.round(b * f));
    }

    /**
     * Brightness-weighted light color of the 8 blocks around a point, as 0xRRGGBB with the brightest channel at
     * 255; -1 if no block there holds colored light.
     */
    private static int colorAt(float x, float y, float z) {
        double gx = x - 0.5, gy = y - 0.5, gz = z - 0.5;
        int bx = (int) Math.floor(gx), by = (int) Math.floor(gy), bz = (int) Math.floor(gz);
        float fx = (float) (gx - bx), fy = (float) (gy - by), fz = (float) (gz - bz);
        float r = 0, g = 0, b = 0, wsum = 0;
        for (int i = 0; i < 8; i++) {
            int dx = i & 1, dy = (i >> 1) & 1, dz = (i >> 2) & 1;
            float w = (dx == 1 ? fx : 1 - fx) * (dy == 1 ? fy : 1 - fy) * (dz == 1 ? fz : 1 - fz);
            int c = ColorBridge.cell(bx + dx, by + dy, bz + dz);
            float a = (c >>> 24) * w;
            if (a <= 0) continue;
            r += a * (c & 0xFF);
            g += a * ((c >> 8) & 0xFF);
            b += a * ((c >> 16) & 0xFF);
            wsum += a;
        }
        if (wsum <= 0) return -1;
        float m = Math.max(r, Math.max(g, b));
        if (m <= 0) return -1;
        return Math.round(r / m * 255) << 16 | Math.round(g / m * 255) << 8 | Math.round(b / m * 255);
    }

    private static float brightness(float level) {
        float f = Math.max(0f, Math.min(1f, level / 15f));
        return f / (4f - 3f * f);
    }
}
