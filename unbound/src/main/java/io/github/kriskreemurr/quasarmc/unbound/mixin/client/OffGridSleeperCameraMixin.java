package io.github.kriskreemurr.quasarmc.unbound.mixin.client;

import io.github.kriskreemurr.quasarmc.unbound.offgrid.OffGridBeds;
import io.github.kriskreemurr.quasarmc.unbound.offgrid.OffGridPiece;
import net.minecraft.client.Camera;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.AbstractBedBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** First person in an off-grid bed: look down the bed at its real angle (vanilla only knows four directions). */
@Mixin(Camera.class)
public abstract class OffGridSleeperCameraMixin {
    @Shadow private Entity entity;

    @Shadow protected abstract void setRotation(float yRot, float xRot);

    @Inject(method = "alignWithEntity", at = @At("TAIL"))
    private void quasar$offGridBedCamera(float partialTicks, CallbackInfo ci) {
        if (!(this.entity instanceof LivingEntity living) || !living.isSleeping()) return;
        BlockPos pos = living.getSleepingPos().orElse(null);
        if (pos == null || !living.level().hasChunkAt(pos)
                || living.level().getBlockState(pos).getBlock() instanceof AbstractBedBlock) return;
        OffGridPiece bed = OffGridBeds.bedAt(living.level(), pos);
        if (bed != null) setRotation(OffGridBeds.cameraYaw(bed), 0f);
    }
}
