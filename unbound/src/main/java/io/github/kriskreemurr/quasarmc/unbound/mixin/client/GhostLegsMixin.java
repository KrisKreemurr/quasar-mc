package io.github.kriskreemurr.quasarmc.unbound.mixin.client;

import io.github.kriskreemurr.quasarmc.unbound.ghost.client.GhostClient;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Ghosts have no legs (the pants hang off the legs, so they go too). */
@Mixin(PlayerModel.class)
public abstract class GhostLegsMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
    private void quasar$ghostLegs(AvatarRenderState state, CallbackInfo ci) {
        boolean legs = !GhostClient.isGhostId(state.id);
        PlayerModel m = (PlayerModel) (Object) this;
        m.leftLeg.visible = legs;
        m.rightLeg.visible = legs;
    }
}
