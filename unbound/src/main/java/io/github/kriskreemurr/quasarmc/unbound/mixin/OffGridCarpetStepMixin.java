package io.github.kriskreemurr.quasarmc.unbound.mixin;

import io.github.kriskreemurr.quasarmc.unbound.offgrid.OffGrid;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.level.Level;

/**
 * Walking on an off-grid carpet sounds like the carpet (wool), not the block under it. Takes over the whole step
 * (players otherwise re-pick the sound from the block above the ground, e.g. plants or vanilla carpets).
 *
 * <p>Two parts: standing on a carpet you're held up by its 1-pixel collision box, not by a block, so the game's
 * "block under your feet" is the air cell your feet are in, and it plays no step at all on air. That lookup now sees
 * the carpet; then the step itself plays the carpet's sound.
 */
@Mixin(Entity.class)
public class OffGridCarpetStepMixin {
    @WrapOperation(method = "applyMovementEmissionAndPlaySound", at = @At(value = "INVOKE", ordinal = 0,
        target = "Lnet/minecraft/world/level/Level;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState quasarmc$carpetSupport(Level level, BlockPos pos, Operation<BlockState> original) {
        BlockState state = original.call(level, pos);
        if (!state.isAir()) return state;
        BlockState carpet = OffGrid.carpetUnder((Entity) (Object) this);
        return carpet != null ? carpet : state;
    }

    /**
     * Standing on something taller than a carpet (a bed), the "block under your feet" vanilla uses for step sounds,
     * fall damage and bouncing is the empty cell the bed sits in. Hand it the piece instead: footsteps play, beds halve
     * fall damage and bounce you like a vanilla bed. (Carpets are unchanged: that cell is the ground below them.)
     */
    @org.spongepowered.asm.mixin.injection.ModifyVariable(method = "move", at = @At("STORE"), ordinal = 0)
    private BlockState quasarmc$pieceUnderFeet(BlockState effectState) {
        if (!effectState.isAir()) return effectState;
        BlockState piece = OffGrid.carpetUnder((Entity) (Object) this);
        return piece != null ? piece : effectState;
    }

    @Inject(method = "walkingStepSound", at = @At("HEAD"), cancellable = true)
    private void quasarmc$carpetStep(BlockPos onPos, BlockState onState, CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        BlockState carpet = OffGrid.carpetUnder(self);
        if (carpet == null) return;
        carpet.playStepSound(self.level(), onPos, self, 0.15F, 1.0F);
        ci.cancel();
    }
}
