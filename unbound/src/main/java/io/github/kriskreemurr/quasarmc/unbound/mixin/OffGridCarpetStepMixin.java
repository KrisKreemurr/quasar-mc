package io.github.kriskreemurr.quasarmc.unbound.mixin;

import io.github.kriskreemurr.quasarmc.unbound.offgrid.OffGrid;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Walking on an off-grid carpet sounds like the carpet (wool), not the block under it. Takes over the whole step
 * (players otherwise re-pick the sound from the block above the ground, e.g. plants or vanilla carpets).
 */
@Mixin(Entity.class)
public class OffGridCarpetStepMixin {
    @Inject(method = "walkingStepSound", at = @At("HEAD"), cancellable = true)
    private void quasarmc$carpetStep(BlockPos onPos, BlockState onState, CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        BlockState carpet = OffGrid.carpetUnder(self);
        if (carpet == null) return;
        carpet.playStepSound(self.level(), onPos, self, 0.15F, 1.0F);
        ci.cancel();
    }
}
