package io.github.kriskreemurr.quasarmc.unbound.mixin;

import io.github.kriskreemurr.quasarmc.unbound.offgrid.OffGridBeds;
import io.github.kriskreemurr.quasarmc.unbound.offgrid.OffGridPiece;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.AbstractBedBlock;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Vanilla's sleeping code looks the bed up by block position. For off-grid beds there is no block: the sleeping
 * position is the cell under the bed's head, and these hooks find the bed piece there instead (a real bed block in
 * that cell always wins).
 */
@Mixin(LivingEntity.class)
public abstract class OffGridBedSleepMixin {
    @Unique
    private OffGridPiece quasar$offGridBed(BlockPos pos) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (!self.level().hasChunkAt(pos)) return null;
        if (self.level().getBlockState(pos).getBlock() instanceof AbstractBedBlock) return null;
        return OffGridBeds.bedAt(self.level(), pos);
    }

    @Inject(method = "startSleeping", at = @At("HEAD"), cancellable = true)
    private void quasar$startSleepingOffGrid(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        OffGridPiece bed = quasar$offGridBed(pos);
        if (bed == null) return;
        OffGridBeds.lieDown((LivingEntity) (Object) this, bed, pos);
        cir.setReturnValue(true);
    }

    @Inject(method = "setPosToBed(Lnet/minecraft/core/BlockPos;)Z", at = @At("HEAD"), cancellable = true)
    private void quasar$setPosToOffGridBed(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        OffGridPiece bed = quasar$offGridBed(pos);
        if (bed == null) return;
        Vec3 p = OffGridBeds.sleepPos(bed);
        ((LivingEntity) (Object) this).setPos(p.x, p.y, p.z);
        cir.setReturnValue(true);
    }

    @Inject(method = "checkBedExists", at = @At("HEAD"), cancellable = true)
    private void quasar$offGridBedExists(CallbackInfoReturnable<Boolean> cir) {
        LivingEntity self = (LivingEntity) (Object) this;
        BlockPos pos = self.getSleepingPos().orElse(null);
        if (pos == null || quasar$offGridBed(pos) == null) return;
        cir.setReturnValue(EventHooks.canEntityContinueSleeping(self, null));
    }

    /** stand up beside the off-grid bed; vanilla then finishes (pose, clearing the sleeping position) */
    @Inject(method = "stopSleeping", at = @At("HEAD"))
    private void quasar$getUpFromOffGridBed(CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        BlockPos pos = self.getSleepingPos().orElse(null);
        if (pos == null) return;
        OffGridPiece bed = quasar$offGridBed(pos);
        if (bed != null) OffGridBeds.getUp(self, bed);
    }
}
