package io.github.kriskreemurr.quasarmc.unbound.offgrid.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.kriskreemurr.quasarmc.unbound.offgrid.OffGridCarpet;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.entity.DisplayRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;

/** The carpet's own block model, turned around its centre. The preview copy gets a green/red outline. */
public class OffGridCarpetRenderer extends EntityRenderer<OffGridCarpet, OffGridCarpetRenderer.State> {
    static final int VALID = 0xFF60FF60, INVALID = 0xFFFF5050;

    private final BlockModelResolver blocks;

    public OffGridCarpetRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.blocks = ctx.getBlockModelResolver();
    }

    public static class State extends EntityRenderState {
        public final BlockModelRenderState block = new BlockModelRenderState();
        public float yaw;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(OffGridCarpet e, State s, float partialTick) {
        super.extractRenderState(e, s, partialTick);
        blocks.update(s.block, e.carpet(), DisplayRenderer.BLOCK_DISPLAY_CONTEXT);
        s.yaw = e.yaw();
        if (e.ghost) s.outlineColor = e.ghostValid ? VALID : INVALID;
    }

    @Override
    public void submit(State s, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        pose.pushPose();
        pose.rotate(Axis.YP.rotationDegrees(s.yaw));
        pose.translate(-0.5f, 0f, -0.5f);
        s.block.submit(pose, out, s.lightCoords, OverlayTexture.NO_OVERLAY, s.outlineColor);
        pose.popPose();
        super.submit(s, pose, out, camera);
    }
}
