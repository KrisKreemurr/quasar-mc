package io.github.kriskreemurr.quasarmc.unbound.mixin;

import io.github.kriskreemurr.quasarmc.unbound.ghost.Ghosts;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Ghosts pass through players and mobs: nobody pushes them and they push nobody. */
@Mixin(LivingEntity.class)
public abstract class GhostNoPushMixin {
    @Inject(method = "isPushable", at = @At("HEAD"), cancellable = true)
    private void quasar$ghostNotPushable(CallbackInfoReturnable<Boolean> cir) {
        if (Ghosts.isGhost((LivingEntity) (Object) this)) cir.setReturnValue(false);
    }

    @Inject(method = "pushEntities", at = @At("HEAD"), cancellable = true)
    private void quasar$ghostPushesNobody(org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        if (Ghosts.isGhost((LivingEntity) (Object) this)) ci.cancel();
    }
}
