package io.github.kriskreemurr.quasarmc.quasium.entity;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import net.minecraft.client.renderer.StagedVertexBuffer;
import net.minecraft.client.renderer.feature.FeatureFrameContext;
import net.minecraft.client.renderer.feature.FeatureRenderer;
import net.minecraft.client.renderer.feature.FeatureRendererType;
import net.minecraft.client.renderer.feature.submit.SubmitNode;
import net.minecraft.client.renderer.oit.OitStage;
import net.minecraft.client.renderer.rendertype.PreparedRenderType;
import org.joml.Matrix4f;

import java.util.List;

/** Quasium mob-mesh-1: draws a mob's kept GPU mesh, moved by its pose delta (see {@link MobMeshes}). */
public final class MobMeshRenderer implements FeatureRenderer<MobMeshRenderer.Submit> {
    public static final FeatureRendererType<Submit> TYPE = FeatureRendererType.create("quasium_mob_mesh");

    public record Submit(Matrix4f delta, MobMeshes.Mesh mesh) implements SubmitNode {
        @Override
        public FeatureRendererType<Submit> featureType() {
            return TYPE;
        }
    }

    @Override
    public void prepareGroup(FeatureFrameContext context, List<Submit> submits, boolean strictlyOrdered) {
        // 26.4: a texture's first use uploads it, and uploads are refused while a render pass is open.
        // prepareGroup runs before the pass, so touch every batch's render type (and its textures) here.
        for (Submit submit : submits) {
            MobMeshes.Mesh mesh = submit.mesh();
            try {
                for (int i = 0; i < mesh.used; i++) {
                    MobMeshes.Batch b = mesh.batches.get(i);
                    if (b.buffer != null && b.indexCount != 0) b.type.prepare();
                }
            } catch (Throwable t) {
                MobMeshes.fail("preparing a kept mob mesh", t);
                return;
            }
        }
    }

    @Override
    public void executeGroup(FeatureFrameContext context, OitStage oitStage, RenderPass pass, int groupIndex,
                             List<Submit> submits, boolean strictlyOrdered) {
        for (Submit submit : submits) {
            MobMeshes.Mesh mesh = submit.mesh();
            try {
                GpuBufferSlice transforms = RenderSystem.getDynamicUniforms()
                        .writeTransform(RenderSystem.getModelViewMatrixCopy().mul(submit.delta()));
                for (int i = 0; i < mesh.used; i++) {
                    MobMeshes.Batch b = mesh.batches.get(i);
                    if (b.buffer == null || b.indexCount == 0) continue;
                    PreparedRenderType prepared = b.type.prepare();
                    PreparedRenderType ours = new PreparedRenderType(prepared.name(), prepared.pipelineProvider(),
                            transforms, prepared.textures());
                    RenderSystem.AutoStorageIndexBuffer quads = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
                    GpuBuffer indices = quads.getBuffer(b.indexCount);
                    StagedVertexBuffer.ExecuteInfo info = new StagedVertexBuffer.ExecuteInfo(b.buffer, indices,
                            quads.type(), 0, 0, b.indexCount, PrimitiveTopology.QUADS);
                    if (oitStage != null) ours.drawFromBufferOit(info, oitStage, pass);
                    else ours.drawFromBuffer(info, pass);
                }
            } catch (Throwable t) {
                MobMeshes.fail("drawing a kept mob mesh", t);
                return;
            }
        }
    }
}
