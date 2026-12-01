package io.github.kriskreemurr.quasarmc.unbound.offgrid.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.kriskreemurr.quasarmc.unbound.offgrid.OffGridCarpet;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The carpet's block model turned around its centre, lit like terrain (the falling-block path): face shading, smooth
 * light and ambient occlusion from the real blocks around it, so it matches a normal carpet next to it. (The item-style
 * path we used first lit the sides too bright, with one light value for the whole carpet.) The preview copy gets a
 * green/red outline.
 */
public class OffGridCarpetRenderer extends EntityRenderer<OffGridCarpet, OffGridCarpetRenderer.State> {
    static final int VALID = 0xFF60FF60, INVALID = 0xFFFF5050;

    public OffGridCarpetRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    /** the moving-block state, but its neighbours are the real world (for ambient occlusion), not air */
    static class InWorld extends MovingBlockRenderState {
        ClientLevel level;

        @Override
        public BlockState getBlockState(BlockPos pos) {
            if (pos.equals(this.blockPos)) return this.blockState;
            return this.level != null ? this.level.getBlockState(pos) : super.getBlockState(pos);
        }
    }

    public static class State extends EntityRenderState {
        final InWorld block = new InWorld();
        public float yaw;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(OffGridCarpet e, State s, float partialTick) {
        super.extractRenderState(e, s, partialTick);
        BlockPos pos = BlockPos.containing(e.getX(), e.getY() + 1e-3, e.getZ());
        s.block.randomSeedPos = pos;
        s.block.blockPos = pos;
        s.block.blockState = e.carpet();
        if (e.level() instanceof ClientLevel level) {
            s.block.level = level;
            s.block.biome = level.getBiome(pos);
            s.block.cardinalLighting = level.cardinalLighting();
            s.block.lightEngine = level.getLightEngine();
        }
        s.yaw = e.yaw();
        if (e.ghost) s.outlineColor = e.ghostValid ? VALID : INVALID;
    }

    @Override
    public void submit(State s, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        pose.pushPose();
        pose.rotate(Axis.YP.rotationDegrees(s.yaw));
        pose.translate(-0.5f, 0f, -0.5f);
        out.submitMovingBlock(pose, s.block, s.outlineColor);
        pose.popPose();
        super.submit(s, pose, out, camera);
    }
}
