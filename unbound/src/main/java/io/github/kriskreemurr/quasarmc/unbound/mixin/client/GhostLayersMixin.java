package io.github.kriskreemurr.quasarmc.unbound.mixin.client;

import io.github.kriskreemurr.quasarmc.unbound.ghost.client.GhostClient;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Ghosts carry nothing: no armour, held items, cape, elytra or stuck arrows. */
@Mixin(AvatarRenderer.class)
public abstract class GhostLayersMixin {
    @Inject(method = "shouldRenderLayers(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)Z", at = @At("HEAD"), cancellable = true)
    private void quasar$ghostNoLayers(AvatarRenderState state, CallbackInfoReturnable<Boolean> cir) {
        if (GhostClient.isGhostId(state.id)) cir.setReturnValue(false);
    }
}
