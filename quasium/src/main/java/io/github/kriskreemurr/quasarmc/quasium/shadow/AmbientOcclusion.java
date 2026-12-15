package io.github.kriskreemurr.quasarmc.quasium.shadow;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.BlendFactor;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.PolygonMode;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.renderpearl.api.textures.AddressMode;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import io.github.kriskreemurr.quasarmc.core.render.PassLayouts;
import io.github.kriskreemurr.quasarmc.quasium.Quasium;
import io.github.kriskreemurr.quasarmc.quasium.QuasiumConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.lwjgl.system.MemoryStack;

import java.nio.ByteBuffer;
import java.util.Optional;
import java.util.OptionalDouble;

/**
 * ambient-occlusion-1: screen-space ambient occlusion over the main view after the whole world is drawn (terrain,
 * avatars, mobs, block entities): creases, corners and tucked-in spots darken whatever the sun does. Half-resolution
 * horizon pass + full-resolution depth-aware blur multiplied into the picture. Main view only (portal views skip it).
 * Darkens the finished picture, so torch light in a crease dims too (a later stage could feed it to the lit shaders).
 */
public final class AmbientOcclusion {
    private static final float RADIUS = 1.0f;   // blocks
    private static final float FADE = 64f;     // blocks: Distant Horizons' own SSAO takes the far land
    private static final float STRENGTH = 0.85f;

    private static RenderPipeline aoPipeline, applyPipeline;
    private static GpuSampler sampler;
    private static GpuTexture half;
    private static GpuTextureView halfView;
    private static int halfW, halfH;
    private static boolean failed;

    // F3: CPU submit time only
    private static long sumNs, frames, windowStart;
    private static String line = "Ambient occlusion: off";

    private AmbientOcclusion() {}

    public static String debugLine() { return line; }

    public static void render(CameraRenderState main) {
        if (!QuasiumConfig.ambientOcclusion || failed) { stats(0, false); return; }
        long t0 = System.nanoTime();
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null || main == null || main.pos == null) return;
            RenderTarget target = mc.gameRenderer.mainRenderTarget();
            GpuTextureView color = target.getColorTextureView(), depth = target.getDepthTextureView();
            int w = target.width, h = target.height;
            if (color == null || depth == null || w <= 1 || h <= 1) return;
            GpuDevice device = RenderSystem.getDevice();
            CommandEncoder encoder = device.createCommandEncoder();
            ensure(device, (w + 1) / 2, (h + 1) / 2);

            Matrix4f inv = new Matrix4f(main.projectionMatrix).mul(main.viewRotationMatrix).invert();
            float focal = main.projectionMatrix.m11() * h * 0.5f;
            try (MemoryStack stack = MemoryStack.stackPush()) {
                ByteBuffer vb = stack.malloc(6 * 3 * 4);
                float[][] quad = {{-1, -1}, {1, -1}, {1, 1}, {-1, -1}, {1, 1}, {-1, 1}};
                for (float[] v : quad) vb.putFloat(v[0]).putFloat(v[1]).putFloat(0f);
                vb.flip();
                ByteBuffer ub = stack.calloc(256);
                inv.get(0, ub);
                ub.putFloat(64, w).putFloat(68, h).putFloat(72, halfW).putFloat(76, halfH);
                ub.putFloat(80, RADIUS).putFloat(84, focal).putFloat(88, FADE).putFloat(92, STRENGTH);
                GpuBufferSlice vertices = encoder.transientMemory().uploadGpu(vb, 16, GpuBuffer.USAGE_VERTEX);
                GpuBufferSlice uniforms = encoder.transientMemory().uploadGpu(ub, 256, GpuBuffer.USAGE_UNIFORM);

                try (RenderPass pass = encoder.createRenderPass(() -> "Quasium ambient occlusion",
                        PassLayouts.of(halfView), halfView, Optional.empty())) { // every pixel is written
                    pass.setPipeline(RenderSystem.getCompiledPipeline(aoPipeline, pass.activeSubpass()));
                    pass.setUniform("MainDepth", depth, sampler);
                    pass.setUniform("AoUniforms", uniforms);
                    pass.setVertexBuffer(0, vertices);
                    pass.draw(6, 1, 0, 0);
                }
                try (RenderPass pass = encoder.createRenderPass(() -> "Quasium ambient occlusion apply",
                        PassLayouts.of(color), color, Optional.empty())) {
                    pass.setPipeline(RenderSystem.getCompiledPipeline(applyPipeline, pass.activeSubpass()));
                    pass.setUniform("MainDepth", depth, sampler);
                    pass.setUniform("AoHalf", halfView, sampler);
                    pass.setUniform("AoUniforms", uniforms);
                    pass.setVertexBuffer(0, vertices);
                    pass.draw(6, 1, 0, 0);
                }
            }
            stats(System.nanoTime() - t0, true);
        } catch (Throwable t) {
            failed = true;
            line = "Ambient occlusion: failed (see log)";
            Quasium.LOGGER.error("[Quasium] ambient occlusion failed; turned off until restart", t);
        }
    }

    private static void ensure(GpuDevice device, int w, int h) {
        if (aoPipeline == null) {
            Identifier vsh = Identifier.parse("quasarmc_quasium:player_shadow");
            aoPipeline = RenderPipeline.builder()
                    .withLocation(Identifier.parse("quasarmc_quasium:pipeline/ambient_occlusion"))
                    .withVertexShader(vsh)
                    .withFragmentShader(Identifier.parse("quasarmc_quasium:ambient_occlusion"))
                    .withBindGroupLayout(BindGroupLayout.builder()
                            .withUniform("MainDepth", UniformType.COMBINED_IMAGE_SAMPLER)
                            .withUniform("AoUniforms", UniformType.UNIFORM_BUFFER)
                            .build())
                    .withCull(false)
                    .withPolygonMode(PolygonMode.FILL)
                    .withColorTargetState(new ColorTargetState(Optional.empty(), ColorTargetState.WRITE_ALL))
                    .withVertexBinding(0, VertexFormat.builder(0).addAttribute("Position", GpuFormat.RGB32_FLOAT).build())
                    .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
                    .build();
            applyPipeline = RenderPipeline.builder()
                    .withLocation(Identifier.parse("quasarmc_quasium:pipeline/ambient_occlusion_apply"))
                    .withVertexShader(vsh)
                    .withFragmentShader(Identifier.parse("quasarmc_quasium:ambient_occlusion_apply"))
                    .withBindGroupLayout(BindGroupLayout.builder()
                            .withUniform("MainDepth", UniformType.COMBINED_IMAGE_SAMPLER)
                            .withUniform("AoHalf", UniformType.COMBINED_IMAGE_SAMPLER)
                            .withUniform("AoUniforms", UniformType.UNIFORM_BUFFER)
                            .build())
                    .withCull(false)
                    .withPolygonMode(PolygonMode.FILL)
                    // multiply the picture (can only darken); keep its alpha (lit terrain's marker is read elsewhere)
                    .withColorTargetState(new ColorTargetState(Optional.of(new BlendFunction(
                            BlendFactor.DST_COLOR, BlendFactor.ZERO, BlendFactor.ZERO, BlendFactor.ONE)), ColorTargetState.WRITE_ALL))
                    .withVertexBinding(0, VertexFormat.builder(0).addAttribute("Position", GpuFormat.RGB32_FLOAT).build())
                    .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
                    .build();
            sampler = device.createSampler(AddressMode.CLAMP_TO_EDGE, AddressMode.CLAMP_TO_EDGE,
                    FilterMode.NEAREST, FilterMode.NEAREST, 1, OptionalDouble.empty());
        }
        if (half == null || halfW != w || halfH != h) {
            if (halfView != null) halfView.close();
            if (half != null) half.close();
            int usage = GpuTexture.USAGE_RENDER_ATTACHMENT | GpuTexture.USAGE_TEXTURE_BINDING;
            half = device.createTexture("quasium_ambient_occlusion", usage, GpuFormat.RG16_FLOAT, w, h, 1, 1);
            halfView = device.createTextureView(half);
            halfW = w;
            halfH = h;
        }
    }

    private static void stats(long ns, boolean ran) {
        sumNs += ns;
        if (ran) frames++;
        long now = System.nanoTime();
        if (now - windowStart < 500_000_000L) return;
        if (!failed) line = !QuasiumConfig.ambientOcclusion ? "Ambient occlusion: off"
                : String.format("Ambient occlusion: on (half res, %.1f block radius), CPU %.3f ms", RADIUS,
                        frames > 0 ? sumNs / 1e6 / frames : 0.0);
        sumNs = frames = 0;
        windowStart = now;
    }
}
