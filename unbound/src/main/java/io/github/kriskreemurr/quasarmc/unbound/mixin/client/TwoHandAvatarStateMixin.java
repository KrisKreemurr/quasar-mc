package io.github.kriskreemurr.quasarmc.unbound.mixin.client;

import io.github.kriskreemurr.quasarmc.unbound.twohand.client.TwoHandedClient;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Two-handed blocks, third person: both arms carry the block, the offhand item is put away (not the shield). */
@Mixin(AvatarRenderer.class)
public class TwoHandAvatarStateMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
        at = @At("TAIL"))
    private void quasarmc$twoHand(Avatar avatar, AvatarRenderState state, float partialTicks, CallbackInfo ci) {
        TwoHandedClient.thirdPersonExtract(avatar, state);
    }
}
