package io.github.kriskreemurr.quasarmc.unbound.mixin.client;

import io.github.kriskreemurr.quasarmc.unbound.client.OffGridSleeperState;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.kriskreemurr.quasarmc.unbound.offgrid.OffGrid;
import io.github.kriskreemurr.quasarmc.unbound.offgrid.OffGridBeds;
import io.github.kriskreemurr.quasarmc.unbound.offgrid.OffGridPiece;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.block.AbstractBedBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Sleepers in off-grid beds lie at the bed's real angle. Vanilla only knows four bed directions: with none it uses the
 * body rotation and skips its pillow-to-feet shift, so we hand it the bed's rotation and do that shift along the bed.
 */
@Mixin(LivingEntityRenderer.class)
public abstract class OffGridSleeperRendererMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
            at = @At("TAIL"))
    private void quasar$offGridBedState(LivingEntity entity, LivingEntityRenderState state, float partialTicks, CallbackInfo ci) {
        OffGridSleeperState s = (OffGridSleeperState) state;
        BlockPos pos = entity.isSleeping() ? entity.getSleepingPos().orElse(null) : null;
        OffGridPiece bed = null;
        if (pos != null && entity.level().hasChunkAt(pos)
                && !(entity.level().getBlockState(pos).getBlock() instanceof AbstractBedBlock)) {
            bed = OffGridBeds.bedAt(entity.level(), pos);
        }
        if (bed == null) {
            s.quasar$setBed(Float.NaN, 0f, 0f);
            return;
        }
        double[] a = OffGrid.axes(bed.yaw());
        float off = entity.getEyeHeight(Pose.STANDING) - 0.1F;
        s.quasar$setBed(OffGridBeds.sleepRotation(bed), (float) (-a[2] * off), (float) (-a[3] * off));
    }

    @ModifyVariable(method = "setupRotations", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float quasar$offGridBedRotation(float bodyRot, LivingEntityRenderState state) {
        float rot = ((OffGridSleeperState) state).quasar$bedRot();
        return Float.isNaN(rot) || !state.hasPose(Pose.SLEEPING) ? bodyRot : rot;
    }

    @Inject(method = "setupRotations", at = @At("HEAD"))
    private void quasar$offGridBedShift(LivingEntityRenderState state, PoseStack poseStack, float bodyRot, float entityScale,
                                         CallbackInfo ci) {
        OffGridSleeperState s = (OffGridSleeperState) state;
        if (Float.isNaN(s.quasar$bedRot()) || !state.hasPose(Pose.SLEEPING) || entityScale == 0f) return;
        poseStack.translate(s.quasar$shiftX() / entityScale, 0f, s.quasar$shiftZ() / entityScale);
    }
}
