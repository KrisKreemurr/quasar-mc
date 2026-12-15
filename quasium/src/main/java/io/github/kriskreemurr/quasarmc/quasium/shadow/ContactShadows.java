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
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.PolygonMode;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.renderpearl.api.textures.AddressMode;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import io.github.kriskreemurr.quasarmc.quasium.Quasium;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.lwjgl.system.MemoryStack;

import java.nio.ByteBuffer;
import java.util.Optional;
import java.util.OptionalDouble;

/**
 * lit-shadows-3: screen-space contact shadows on nearby players (see contact_shadow.fsh). Runs after the entities, in
 * Lit mode, where the old body-shade pass used to run.
 */
final class ContactShadows {
    private ContactShadows() {}

    private static final float MAX_DIST = 24f;   // blocks from the camera
    private static final float RAY_LENGTH = 0.4f; // blocks towards the sun
    private static RenderPipeline pipeline;
    private static GpuSampler sampler;
    private static boolean failed;

    static void apply(CameraRenderState main, float strength, double sunX, double sunY, float tintR, float tintG, float tintB) {
        if (failed || main == null || main.pos == null || strength <= 0.01f) return;
        try {
            Minecraft mc = Minecraft.getInstance();
            ClientLevel level = mc.level;
            if (level == null) return;
            Vec3 cam = main.pos;
            // nearby players' boxes, camera-relative and grown a little (hair, held items, feet on the ground)
            float[] boxes = new float[8 * 8];
            int n = 0;
            for (Player p : level.players()) {
                if (n >= 8) break;
                if (p.isRemoved() || p.isSpectator() || p.isInvisible()) continue;
                if (p.distanceToSqr(cam) > MAX_DIST * MAX_DIST) continue;
                AABB b = p.getBoundingBox().inflate(0.35, 0.25, 0.35);
                int o = n * 4;
                boxes[o] = (float) (b.minX - cam.x); boxes[o + 1] = (float) (b.minY - cam.y); boxes[o + 2] = (float) (b.minZ - cam.z);
                boxes[32 + o] = (float) (b.maxX - cam.x); boxes[32 + o + 1] = (float) (b.maxY - cam.y); boxes[32 + o + 2] = (float) (b.maxZ - cam.z);
                n++;
            }
            if (n == 0) return;
            RenderTarget target = mc.gameRenderer.mainRenderTarget();
            GpuTextureView color = target.getColorTextureView(), depth = target.getDepthTextureView();
            int w = target.width, h = target.height;
            if (color == null || depth == null || w <= 0 || h <= 0) return;
            GpuDevice device = RenderSystem.getDevice();
            ensurePipeline(device);
            CommandEncoder encoder = device.createCommandEncoder();
            Matrix4f viewProj = new Matrix4f(main.projectionMatrix).mul(main.viewRotationMatrix);
            Matrix4f inv = new Matrix4f(viewProj).invert();
            try (MemoryStack stack = MemoryStack.stackPush()) {
                ByteBuffer vb = stack.malloc(6 * 3 * 4);
                float[][] quad = {{-1, -1}, {1, -1}, {1, 1}, {-1, -1}, {1, 1}, {-1, 1}};
                for (float[] v : quad) vb.putFloat(v[0]).putFloat(v[1]).putFloat(0f);
                vb.flip();
                ByteBuffer ub = stack.calloc(512);
                inv.get(0, ub);
                viewProj.get(64, ub);
                ub.putFloat(128, (float) sunX).putFloat(132, (float) sunY).putFloat(136, 0f).putFloat(140, strength);
                ub.putFloat(144, tintR).putFloat(148, tintG).putFloat(152, tintB).putFloat(156, 0f);
                ub.putFloat(160, w).putFloat(164, h).putFloat(168, MAX_DIST).putFloat(172, RAY_LENGTH);
                ub.putFloat(176, n);
                for (int i = 0; i < 8; i++) {
                    ub.putFloat(192 + 16 * i, boxes[i * 4]).putFloat(196 + 16 * i, boxes[i * 4 + 1]).putFloat(200 + 16 * i, boxes[i * 4 + 2]);
                    ub.putFloat(320 + 16 * i, boxes[32 + i * 4]).putFloat(324 + 16 * i, boxes[32 + i * 4 + 1]).putFloat(328 + 16 * i, boxes[32 + i * 4 + 2]);
                }
                GpuBufferSlice vertices = encoder.transientMemory().uploadGpu(vb, 16, GpuBuffer.USAGE_VERTEX);
                GpuBufferSlice uniforms = encoder.transientMemory().uploadGpu(ub, 256, GpuBuffer.USAGE_UNIFORM);
                try (RenderPass pass = encoder.createRenderPass(() -> "Quasium contact shadows",
                        io.github.kriskreemurr.quasarmc.core.render.PassLayouts.of(color), color, Optional.empty())) {
                    pass.setPipeline(RenderSystem.getCompiledPipeline(pipeline, pass.activeSubpass()));
                    pass.setUniform("MainDepth", depth, sampler);
                    pass.setUniform("ContactUniforms", uniforms);
                    pass.setVertexBuffer(0, vertices);
                    pass.draw(6, 1, 0, 0);
                }
            }
        } catch (Throwable t) {
            failed = true;
            Quasium.LOGGER.error("[Quasium] contact shadows failed; turned off until restart", t);
        }
    }

    private static void ensurePipeline(GpuDevice device) {
        if (pipeline != null) return;
        pipeline = RenderPipeline.builder()
                .withLocation(Identifier.parse("quasarmc_quasium:pipeline/contact_shadow"))
                .withVertexShader(Identifier.parse("quasarmc_quasium:player_shadow"))
                .withFragmentShader(Identifier.parse("quasarmc_quasium:contact_shadow"))
                .withBindGroupLayout(BindGroupLayout.builder()
                        .withUniform("MainDepth", UniformType.COMBINED_IMAGE_SAMPLER)
                        .withUniform("ContactUniforms", UniformType.UNIFORM_BUFFER)
                        .build())
                .withCull(false)
                .withPolygonMode(PolygonMode.FILL)
                // multiply, like the shadow pass; alpha untouched
                .withColorTargetState(new ColorTargetState(Optional.of(new BlendFunction(
                        com.mojang.renderpearl.api.pipeline.BlendFactor.DST_COLOR, com.mojang.renderpearl.api.pipeline.BlendFactor.ZERO,
                        com.mojang.renderpearl.api.pipeline.BlendFactor.ZERO, com.mojang.renderpearl.api.pipeline.BlendFactor.ONE)), ColorTargetState.WRITE_ALL))
                .withVertexBinding(0, VertexFormat.builder(0).addAttribute("Position", GpuFormat.RGB32_FLOAT).build())
                .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
                .build();
        sampler = device.createSampler(AddressMode.CLAMP_TO_EDGE, AddressMode.CLAMP_TO_EDGE,
                FilterMode.NEAREST, FilterMode.NEAREST, 1, OptionalDouble.empty());
    }
}
