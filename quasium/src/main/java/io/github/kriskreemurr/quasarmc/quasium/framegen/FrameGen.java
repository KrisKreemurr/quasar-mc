package io.github.kriskreemurr.quasarmc.quasium.framegen;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.PolygonMode;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.renderpearl.api.textures.AddressMode;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.renderpearl.backend.vulkan.VulkanCommandEncoder;
import com.mojang.renderpearl.backend.vulkan.VulkanConst;
import com.mojang.renderpearl.backend.vulkan.VulkanGpuTexture;
import com.mojang.renderpearl.backend.vulkan.VulkanGpuTextureView;
import com.mojang.renderpearl.frontend.FrontendCommandEncoder;
import io.github.kriskreemurr.quasarmc.quasium.Quasium;
import io.github.kriskreemurr.quasarmc.quasium.QuasiumConfig;
import io.github.kriskreemurr.quasarmc.quasium.mixin.framegen.VulkanGpuTextureAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.util.vma.Vma;
import org.lwjgl.util.vma.VmaAllocationInfo;
import org.lwjgl.vulkan.VK12;
import org.lwjgl.vulkan.VkCommandBuffer;

import java.nio.ByteBuffer;
import java.util.Optional;
import java.util.OptionalDouble;

/**
 * Quasium DLSS Frame Generation, phase 1: Streamline gets the frame's depth, camera motion vectors and HUD-less colour,
 * and generates frames between Minecraft's real ones. Camera motion only for now: anything that moves by itself
 * (mobs, players, the held item) smears a little until it gets its own motion vectors.
 *
 * <p>Per frame (render thread): {@link #frameStart} at the top of the game loop (Reflex sleep, the frame generation
 * state), {@link #afterLevel} once the world is drawn and before the hand (depth + motion vectors, before the hand
 * pass clears depth), {@link #beforeGui} after post effects and before the HUD (HUD-less colour, then everything is
 * handed to Streamline in one command buffer). Streamline presents the generated frames itself.
 *
 * <p>All inputs are written in the swapchain's orientation (Minecraft's picture is flipped when it is copied to the
 * window) at the window's size, and stay in VK_IMAGE_LAYOUT_GENERAL like all of Minecraft's Vulkan images.
 */
public final class FrameGen {
    private static final int MODE_MOTION = 0, MODE_DEPTH = 1, MODE_HUDLESS = 2;
    private static final int VK_IMAGE_LAYOUT_GENERAL = 1;

    private static RenderPipeline[] pipelines;
    private static GpuSampler sampler;
    private static GpuTexture motion, depth, hudless;
    private static GpuTextureView motionView, depthView, hudlessView;
    private static int texW, texH;
    private static final long[] res = new long[24];

    private static boolean armed, inputsReady, broken;
    private static boolean reset = true;
    private static int frame, lastInputFrame = -10;
    private static final Matrix4f levelProj = new Matrix4f();
    private static boolean levelProjSet;
    private static final Matrix4f curProj = new Matrix4f(), curRot = new Matrix4f();
    private static final Matrix4f prevProj = new Matrix4f(), prevRot = new Matrix4f();
    private static Vec3 prevPos = Vec3.ZERO;
    private static Object prevLevel;
    private static boolean havePrev;
    private static float far = 1024f;

    // F3
    private static long statWindow;
    private static int statGenerated, statFrames;
    private static String line = "Frame gen: off";

    private FrameGen() {}

    /** Top of the game loop, before input is read. */
    public static void frameStart(Minecraft mc) {
        frame++;
        inputsReady = false;
        levelProjSet = false;
        if (!FrameGenNative.running()) {
            armed = false;
            stats(mc);
            return;
        }
        FrameGenNative.drainLog();
        int frames = broken ? 0 : QuasiumConfig.frameGen;
        FrameGenNative.frameBegin(0, frames, mc.options.enableVsync().get());
        if (FrameGenNative.takeSwapchainRebuild()) mc.windowSurfaceNeedsReconfiguring = true;
        armed = !broken && frames > 0 && FrameGenNative.armed();
        statGenerated += FrameGenNative.takeGenerated();
        statFrames++;
        stats(mc);
    }

    /** GameRenderer.render, before anything is drawn. */
    public static void renderStart() {
        FrameGenNative.marker(0);
        FrameGenNative.marker(1);
    }

    /** The level's projection, as renderLevel sets it (view bobbing and nausea included). */
    public static void levelProjection(Matrix4f m) {
        levelProj.set(m);
        levelProjSet = true;
    }

    /** The world is drawn (post effects not yet), the hand not yet: depth and camera motion vectors. */
    public static void afterLevel(CameraRenderState camera) {
        if (!armed || broken) return;
        try {
            Minecraft mc = Minecraft.getInstance();
            // menus, inventory, chat: no inputs, so Streamline pauses generation (no swapchain rebuild for that)
            if (mc.gui.screen() != null) return;
            RenderTarget main = mc.gameRenderer.mainRenderTarget();
            GpuTextureView mainDepth = main.getDepthTextureView();
            if (mainDepth == null) return;
            int w = main.width, h = main.height;
            GpuDevice device = RenderSystem.getDevice();
            ensure(device, w, h);

            curProj.set(levelProjSet ? levelProj : camera.projectionMatrix);
            curRot.set(camera.viewRotationMatrix);
            Vec3 pos = camera.pos;
            far = Math.max(16f, camera.depthFar);
            Vec3 d = pos.subtract(prevPos);
            reset = !havePrev || prevLevel != mc.level || lastInputFrame != frame - 1 || d.lengthSqr() > 16.0 * 16.0;
            // current clip -> camera-relative world -> previous camera-relative world -> previous clip
            Matrix4f reproj = reset ? new Matrix4f()
                    : new Matrix4f(prevProj).mul(prevRot).translate((float) d.x, (float) d.y, (float) d.z)
                    .mul(new Matrix4f(curRot).invert()).mul(new Matrix4f(curProj).invert());

            CommandEncoder encoder = device.createCommandEncoder();
            GpuBufferSlice uniforms, vertices;
            try (MemoryStack stack = MemoryStack.stackPush()) {
                ByteBuffer ub = stack.calloc(80);
                reproj.get(0, ub);
                ub.putFloat(64, w).putFloat(68, h);
                uniforms = encoder.transientMemory().uploadGpu(ub, 256, GpuBuffer.USAGE_UNIFORM);
                vertices = encoder.transientMemory().uploadGpu(quad(stack), 16, GpuBuffer.USAGE_VERTEX);
            }
            reprojForTag.set(reproj);
            pass(encoder, MODE_MOTION, motionView, "MainDepth", mainDepth, uniforms, vertices);
            pass(encoder, MODE_DEPTH, depthView, "MainDepth", mainDepth, uniforms, vertices);

            prevProj.set(curProj);
            prevRot.set(curRot);
            prevPos = pos;
            prevLevel = mc.level;
            havePrev = true;
            lastInputFrame = frame;
            inputsReady = true;
        } catch (Throwable t) {
            disable("motion pass", t);
        }
    }

    /** Post effects done, HUD not drawn yet: HUD-less colour, then the frame goes to Streamline. */
    public static void beforeGui() {
        if (!inputsReady || broken) return;
        inputsReady = false;
        try {
            Minecraft mc = Minecraft.getInstance();
            RenderTarget main = mc.gameRenderer.mainRenderTarget();
            GpuTextureView mainColor = main.getColorTextureView();
            if (mainColor == null || main.width != texW || main.height != texH) return;
            GpuDevice device = RenderSystem.getDevice();
            CommandEncoder encoder = device.createCommandEncoder();
            GpuBufferSlice uniforms, vertices;
            try (MemoryStack stack = MemoryStack.stackPush()) {
                ByteBuffer ub = stack.calloc(80);
                new Matrix4f().get(0, ub);
                ub.putFloat(64, texW).putFloat(68, texH);
                uniforms = encoder.transientMemory().uploadGpu(ub, 256, GpuBuffer.USAGE_UNIFORM);
                vertices = encoder.transientMemory().uploadGpu(quad(stack), 16, GpuBuffer.USAGE_VERTEX);
            }
            pass(encoder, MODE_HUDLESS, hudlessView, "MainColor", mainColor, uniforms, vertices);

            if (!(encoder instanceof FrontendCommandEncoder fe) || !(fe.backend() instanceof VulkanCommandEncoder ve)) {
                disable("not on Vulkan", null);
                return;
            }
            float[] cam = new float[48];
            curRot.get(cam, 0);
            curProj.get(cam, 16);
            reprojForTag.get(cam, 32);
            VkCommandBuffer cmd = ve.allocateAndBeginTransientCommandBuffer();
            try (MemoryStack stack = MemoryStack.stackPush()) {
                VulkanCommandEncoder.memoryBarrier(cmd, stack);   // our passes' writes visible to Streamline's copies
            }
            FrameGenNative.tag(cmd.address(), res, cam, reset, 0.05f, far);
            try (MemoryStack stack = MemoryStack.stackPush()) {
                VulkanCommandEncoder.memoryBarrier(cmd, stack);
            }
            VK12.vkEndCommandBuffer(cmd);
            ve.execute(cmd);
        } catch (Throwable t) {
            disable("handing the frame to Streamline", t);
        }
    }

    // the reprojection afterLevel used, for Streamline's constants (prev* hold this frame's camera by then)
    private static final Matrix4f reprojForTag = new Matrix4f();

    private static void pass(CommandEncoder encoder, int mode, GpuTextureView target, String samplerName, GpuTextureView source,
                             GpuBufferSlice uniforms, GpuBufferSlice vertices) {
        try (RenderPass pass = encoder.createRenderPass(() -> "Quasium frame gen inputs " + mode, io.github.kriskreemurr.quasarmc.core.render.PassLayouts.of(target), target, Optional.empty())) {
            pass.setPipeline(RenderSystem.getCompiledPipeline(pipelines[mode], pass.activeSubpass()));
            pass.setUniform(samplerName, source, sampler);
            pass.setUniform("FgUniforms", uniforms);
            pass.setVertexBuffer(0, vertices);
            pass.draw(6, 1, 0, 0);
        }
    }

    private static ByteBuffer quad(MemoryStack stack) {
        ByteBuffer vb = stack.malloc(6 * 3 * 4);
        float[][] q = {{-1, -1}, {1, -1}, {1, 1}, {-1, -1}, {1, 1}, {-1, 1}};
        for (float[] v : q) vb.putFloat(v[0]).putFloat(v[1]).putFloat(0f);
        vb.flip();
        return vb;
    }

    private static void ensure(GpuDevice device, int w, int h) {
        if (pipelines == null) {
            pipelines = new RenderPipeline[3];
            GpuFormat[] formats = {GpuFormat.RG16_FLOAT, GpuFormat.R32_FLOAT, GpuFormat.RGBA8_UNORM};
            String[] samplers = {"MainDepth", "MainDepth", "MainColor"};
            for (int m = 0; m < 3; m++) {
                pipelines[m] = RenderPipeline.builder()
                        .withLocation(Identifier.parse("quasarmc_quasium:pipeline/fg_inputs_" + m))
                        .withVertexShader(Identifier.parse("quasarmc_quasium:fg_inputs"))
                        .withFragmentShader(Identifier.parse("quasarmc_quasium:fg_inputs"))
                        .withShaderDefine("FG_MODE", m)
                        .withBindGroupLayout(BindGroupLayout.builder()
                                .withUniform(samplers[m], UniformType.COMBINED_IMAGE_SAMPLER)
                                .withUniform("FgUniforms", UniformType.UNIFORM_BUFFER)
                                .build())
                        .withCull(false)
                        .withPolygonMode(PolygonMode.FILL)
                        .withColorTargetState(new ColorTargetState(Optional.empty(), ColorTargetState.WRITE_ALL))
                        .withVertexBinding(0, VertexFormat.builder(0).addAttribute("Position", GpuFormat.RGB32_FLOAT).build())
                        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
                        .build();
            }
            sampler = device.createSampler(AddressMode.CLAMP_TO_EDGE, AddressMode.CLAMP_TO_EDGE,
                    FilterMode.NEAREST, FilterMode.NEAREST, 1, OptionalDouble.empty());
        }
        if (motion != null && texW == w && texH == h) return;
        closeTextures();
        // COPY_SRC: Streamline copies them; COPY_DST: clears
        int usage = GpuTexture.USAGE_RENDER_ATTACHMENT | GpuTexture.USAGE_TEXTURE_BINDING
                | GpuTexture.USAGE_COPY_SRC | GpuTexture.USAGE_COPY_DST;
        motion = device.createTexture("quasium_fg_motion", usage, GpuFormat.RG16_FLOAT, w, h, 1, 1);
        depth = device.createTexture("quasium_fg_depth", usage, GpuFormat.R32_FLOAT, w, h, 1, 1);
        hudless = device.createTexture("quasium_fg_hudless", usage, GpuFormat.RGBA8_UNORM, w, h, 1, 1);
        motionView = device.createTextureView(motion);
        depthView = device.createTextureView(depth);
        hudlessView = device.createTextureView(hudless);
        texW = w;
        texH = h;
        describe(0, motion, motionView, usage);
        describe(8, depth, depthView, usage);
        describe(16, hudless, hudlessView, usage);
    }

    /** The raw Vulkan handles Streamline needs (see quasar_sl.cpp's resource()). */
    private static void describe(int at, GpuTexture texture, GpuTextureView view, int usage) {
        VulkanGpuTexture vt = (VulkanGpuTexture) texture;
        VulkanGpuTextureAccessor acc = (VulkanGpuTextureAccessor) vt;
        long memory = 0L;
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VmaAllocationInfo info = VmaAllocationInfo.malloc(stack);
            Vma.vmaGetAllocationInfo(acc.quasium$device().vma(), acc.quasium$vmaAllocation(), info);
            memory = info.deviceMemory();
        }
        res[at] = vt.vkImage();
        res[at + 1] = memory;
        res[at + 2] = ((VulkanGpuTextureView) view).vkImageView();
        res[at + 3] = texture.getWidth(0);
        res[at + 4] = texture.getHeight(0);
        res[at + 5] = VulkanConst.toVk(texture.getFormat());
        res[at + 6] = VulkanConst.textureUsageToVk(usage, texture.getFormat());
        res[at + 7] = VK_IMAGE_LAYOUT_GENERAL;
    }

    private static void closeTextures() {
        for (GpuTextureView v : new GpuTextureView[]{motionView, depthView, hudlessView}) if (v != null) v.close();
        for (GpuTexture t : new GpuTexture[]{motion, depth, hudless}) if (t != null) t.close();
        motion = depth = hudless = null;
        motionView = depthView = hudlessView = null;
        texW = texH = 0;
    }

    private static void disable(String what, Throwable t) {
        broken = true;
        armed = false;
        inputsReady = false;
        if (t != null) Quasium.LOGGER.error("Quasium frame generation: {} failed, frame generation off until restart", what, t);
        else Quasium.LOGGER.warn("Quasium frame generation: {}, frame generation off", what);
    }

    private static void stats(Minecraft mc) {
        long now = System.nanoTime();
        if (now - statWindow < 500_000_000L) return;
        double secs = Math.max(1e-3, (now - statWindow) / 1e9);
        int cfg = QuasiumConfig.frameGen;
        String want = cfg > 0 ? (cfg + 1) + "x" : "off";
        if (!FrameGenNative.running()) {
            String n = FrameGenNative.note();
            line = cfg <= 0 ? "Frame gen: off"
                    : "off".equals(n) ? "Frame gen: " + want + " after a restart"
                    : "Frame gen: not running (" + n + ")";
        } else if (broken) {
            line = "Frame gen: stopped after an error (see log)";
        } else if (FrameGenNative.frameGenMax() == 0) {
            line = "Frame gen: not available (" + FrameGenNative.note() + ")";
        } else if (cfg <= 0) {
            line = "Frame gen: off (Streamline loaded, Reflex off)";
        } else {
            int on = FrameGenNative.frameGenOn();
            if (on == 0) {
                line = "Frame gen: " + want + " waiting" + (mc.options.enableVsync().get() ? " - turn VSync off" : "");
            } else {
                int status = FrameGenNative.status();
                line = String.format("Frame gen: %dx (up to %dx), +%.0f generated fps, Reflex on%s", on + 1,
                        FrameGenNative.frameGenMax() + 1, statGenerated / secs,
                        status != 0 ? ", status " + status : "");
            }
        }
        statGenerated = 0;
        statFrames = 0;
        statWindow = now;
    }

    public static String f3Line() {
        return line;
    }
}
