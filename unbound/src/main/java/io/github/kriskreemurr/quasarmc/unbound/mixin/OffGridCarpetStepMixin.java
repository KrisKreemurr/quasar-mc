package io.github.kriskreemurr.quasarmc.unbound.mixin;

import io.github.kriskreemurr.quasarmc.unbound.offgrid.OffGrid;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Walking on an off-grid carpet sounds like the carpet (wool), not the block under it. */
@Mixin(Entity.class)
public class OffGridCarpetStepMixin {
    @ModifyVariable(method = "walkingStepSound", at = @At("HEAD"), argsOnly = true)
    private BlockState quasarmc$carpetStep(BlockState onState) {
        BlockState carpet = OffGrid.carpetUnder((Entity) (Object) this);
        return carpet != null ? carpet : onState;
    }
}
