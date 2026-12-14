package io.github.kriskreemurr.quasarmc.quasium.entity;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import io.github.kriskreemurr.quasarmc.quasium.QuasiumConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.RenderBuffers;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.client.submit.RenderPhaseKeys;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Quasium mob-mesh-1: mobs in the main view are built once per game tick and drawn from a copy on the GPU in between.
 *
 * <p>Vanilla rebuilds every mob's triangles every frame (pose the model, walk its parts, write every vertex) though a
 * mob only changes 20 times a second. Here, when a mob is due (near: 120/s or 60/s by distance; far: when it has ticked), its renderer runs into a
 * private queue and a private feature pass whose vertex writes are caught per render type
 * ({@code RenderTypeFeatureRendererRecordMixin}); those vertices go into GPU buffers kept with the mob. Every other
 * frame the mob is one {@link MobMeshRenderer} submit: the same buffers, moved by how far the mob and camera moved
 * since the build (pose delta), so movement stays smooth; far mobs animate at the tick rate.</p>
 *
 * <p>Only what can be kept exactly: living, non-player mobs without a name tag, leash or outline, whose every part is
 * opaque/cutout quads written through the render-type renderers. Anything else (glints, translucent layers, eyes,
 * modded custom renderers) is drawn the vanilla way, and such a mob is left alone for a couple of seconds.</p>
 */
public final class MobMeshes {
    private MobMeshes() {}

    /** set while the main view submits its entities (LevelRenderer.submitEntities) */
    public static boolean mainPass;
    /** non-null while a mob is being recorded: the vertex catcher */
    public static Recorder recording;
    private static boolean failed;

    private static final Map<Entity, Mesh> MESHES = new IdentityHashMap<>();
    private static FeatureRenderDispatcher privateDispatcher;
    private static long frame;

    // stats (render thread), shown per 2 s
    private static int replays, builds, refused;
    private static long buildNs, windowStart = System.nanoTime();
    private static String line = "Mob meshes: (none yet)";

    /** what a state belongs to (set when it is extracted) */
    public interface StateRef {
        Entity quasium$entity();
        void quasium$setEntity(Entity e);
    }

    static final class Batch {
        RenderType type;
        GpuBuffer buffer;
        long capacity;
        int indexCount;
    }

    static final class Mesh {
        final List<Batch> batches = new ArrayList<>();
        int used;
        int tick = Integer.MIN_VALUE;
        long builtNs;
        long key;
        Level level;
        final Matrix4f recordedPose = new Matrix4f();
        final Matrix4f inverse = new Matrix4f();
        int refusedUntilTick = Integer.MIN_VALUE;
        long usedFrame;
        boolean ok;
    }

    /** catches one mob's vertex writes, one builder per render type */
    public static final class Recorder {
        final List<RenderType> types = new ArrayList<>();
        final List<BufferBuilder> builders = new ArrayList<>();
        final List<ByteBufferBuilder> bytes = new ArrayList<>();
        int used;
        public boolean unsupported;

        void reset() {
            used = 0;
            types.clear();
            builders.clear();
            unsupported = false;
        }

        public com.mojang.blaze3d.vertex.VertexConsumer builderFor(RenderType type) {
            for (int i = 0; i < types.size(); i++) if (types.get(i) == type) return builders.get(i);
            if (type.hasBlending() || type.sortOnUpload() || type.primitiveTopology() != PrimitiveTopology.QUADS)
                unsupported = true;
            if (used == bytes.size()) bytes.add(new ByteBufferBuilder(4096));
            ByteBufferBuilder b = bytes.get(used++);
            BufferBuilder builder = new BufferBuilder(b, type.primitiveTopology(), type.format());
            types.add(type);
            builders.add(builder);
            return builder;
        }
    }
    private static final Recorder RECORDER = new Recorder();

    private static long key(EntityRenderState state) {
        return ((long) state.lightCoords << 32) ^ (state.outlineColor * 31L);
    }

    /** Nanoseconds between rebuilds by distance; 0 = once per game tick. */
    private static long rebuildInterval(Entity e) {
        double d2 = net.minecraft.client.Minecraft.getInstance().getEntityRenderDispatcher().distanceToSqr(e);
        if (d2 <= 32 * 32) return 8_333_333L;
        if (d2 <= 64 * 64) return 16_666_667L;
        return 0L;
    }

    private static boolean eligible(EntityRenderState state, Entity e) {
        if (!(state instanceof LivingEntityRenderState)) return false;
        if (state instanceof net.minecraft.client.renderer.entity.state.AvatarRenderState) return false; // players (Figura)
        if (e == null || e.isRemoved()) return false;
        if (state.nameTag != null || state.leashStates != null || state.outlineColor != 0) return false;
        return true;
    }

    /**
     * EntityRenderDispatcher.submit, around the renderer's own submit (the dispatcher still adds flames and the blob
     * shadow itself). @return false = let vanilla submit it
     */
    public static boolean submit(EntityRenderState state, PoseStack pose, SubmitNodeCollector out,
                                 java.util.function.Consumer<SubmitNodeCollector> renderInto) {
        if (failed || !mainPass || !QuasiumConfig.mobMeshes) return false;
        Entity e = state instanceof StateRef r ? r.quasium$entity() : null;
        if (!eligible(state, e)) return false;
        Mesh m = MESHES.get(e);
        if (m == null) {
            m = new Mesh();
            MESHES.put(e, m);
        }
        m.usedFrame = frame;
        int tick = e.tickCount;
        if (tick < m.refusedUntilTick) return false;
        long now = System.nanoTime();
        long k = key(state);
        Matrix4f current = pose.last().pose();
        try {
            // Vanilla smooths limb swing and head/body turning between ticks, so a mob rebuilt only when it ticks
            // animates at 20 fps. Near mobs are rebuilt by time instead (120/s within 32 blocks, 60/s to 64);
            // farther ones keep the tick rate, where the steps are too small to see.
            long rate = rebuildInterval(e);
            boolean fresh = rate > 0 ? now - m.builtNs < rate : m.tick == tick;
            if (!(m.ok && fresh && m.level == e.level() && m.key == k && now - m.builtNs < 60_000_000L)) {
                if (!record(m, pose, renderInto)) {
                    m.ok = false;
                    m.refusedUntilTick = tick + 40;
                    refused++;
                    return false;
                }
                m.tick = tick;
                m.level = e.level();
                m.key = k;
                m.builtNs = now;
                builds++;
                buildNs += System.nanoTime() - now;
            } else {
                replays++;
            }
            Matrix4f delta = new Matrix4f(current).mul(m.inverse);
            for (int i = 0; i < m.used; i++) {
                RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS).requestIndexCount(m.batches.get(i).indexCount);
            }
            out.submitSpecial(RenderPhaseKeys.SOLID, new MobMeshRenderer.Submit(delta, m));
            return true;
        } catch (Throwable t) {
            fail("drawing a mob from its kept mesh", t);
            return false;
        }
    }

    /** runs the mob's renderer into a private pass and keeps its vertices on the GPU */
    private static boolean record(Mesh m, PoseStack pose, java.util.function.Consumer<SubmitNodeCollector> renderInto) {
        Minecraft mc = Minecraft.getInstance();
        if (privateDispatcher == null) {
            privateDispatcher = new FeatureRenderDispatcher(new RenderBuffers(1), mc.getModelManager(), mc.getAtlasManager(),
                    mc.font, mc.gameRenderer.gameRenderState());
        }
        SubmitNodeStorage storage = new SubmitNodeStorage();
        renderInto.accept(storage);
        RECORDER.reset();
        recording = RECORDER;
        try {
            FeatureRenderDispatcher.PreparedFrame f = privateDispatcher.prepareFrame(storage);
            f.close();
        } finally {
            recording = null;
        }
        if (RECORDER.unsupported || RECORDER.types.isEmpty()) {
            for (BufferBuilder b : RECORDER.builders) {
                MeshData d = b.build();
                if (d != null) d.close();
            }
            return false;
        }
        m.used = 0;
        var encoder = RenderSystem.getDevice().createCommandEncoder();
        for (int i = 0; i < RECORDER.types.size(); i++) {
            MeshData d = RECORDER.builders.get(i).build();
            if (d == null) continue;
            try {
                java.nio.ByteBuffer vb = d.vertexBuffer();
                int bytes = vb.remaining();
                if (m.used == m.batches.size()) m.batches.add(new Batch());
                Batch b = m.batches.get(m.used++);
                b.type = RECORDER.types.get(i);
                b.indexCount = d.drawState().indexCount();
                if (b.buffer == null || b.capacity < bytes) {
                    if (b.buffer != null) {
                        GpuBuffer old = b.buffer;
                        RenderSystem.queueFencedTask(old::close);
                    }
                    long cap = Math.max(4096, (long) (bytes * 1.5));
                    b.buffer = RenderSystem.getDevice().createBuffer(() -> "Quasium mob mesh",
                            GpuBuffer.USAGE_VERTEX | GpuBuffer.USAGE_COPY_DST, cap);
                    b.capacity = cap;
                }
                encoder.writeToBuffer(b.buffer.slice(0, bytes), vb);
            } finally {
                d.close();
            }
        }
        if (m.used == 0) return false;
        m.recordedPose.set(pose.last().pose());
        m.recordedPose.invert(m.inverse);
        m.ok = true;
        return true;
    }

    /** Once per frame (main view): stats and forgetting mobs no longer drawn. */
    public static void beginMain() {
        mainPass = true;
        frame++;
        if ((frame & 255) == 0) {
            MESHES.entrySet().removeIf(en -> {
                boolean gone = en.getKey().isRemoved() || frame - en.getValue().usedFrame > 600;
                if (gone) for (Batch b : en.getValue().batches) if (b.buffer != null) {
                    GpuBuffer old = b.buffer;
                    RenderSystem.queueFencedTask(old::close);
                }
                return gone;
            });
        }
        long now = System.nanoTime();
        if (now - windowStart >= 2_000_000_000L) {
            double s = (now - windowStart) / 1e9;
            line = failed ? "Mob meshes: turned off after an error (see log)"
                    : !QuasiumConfig.mobMeshes ? "Mob meshes: off"
                    : String.format(Locale.ROOT, "Mob meshes: %.0f builds/s (%.3f ms each), %.0f reused/s, %.0f left to vanilla/s, %d kept",
                    builds / s, builds > 0 ? buildNs / 1e6 / builds : 0.0, replays / s, refused / s, MESHES.size());
            builds = replays = refused = 0;
            buildNs = 0;
            windowStart = now;
        }
    }

    public static void endMain() {
        mainPass = false;
    }

    public static String f3Line() {
        return line;
    }

    static void fail(String what, Throwable t) {
        if (failed) return;
        failed = true;
        io.github.kriskreemurr.quasarmc.quasium.Quasium.LOGGER.error("[Quasium] mob meshes turned off after an error while {}", what, t);
    }

    public static void register(net.neoforged.neoforge.client.event.RegisterFeatureRenderersEvent event) {
        event.register(MobMeshRenderer.TYPE, new MobMeshRenderer());
    }
}
