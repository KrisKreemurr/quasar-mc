package io.github.kriskreemurr.quasarmc.unbound.mixin.client;

import io.github.kriskreemurr.quasarmc.unbound.twohand.client.TwoHandedClient;
import net.minecraft.client.player.FirstPersonHandsAndItems;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Two-handed blocks, first person: only the main hand is drawn, and the block gets its plain model. */
@Mixin(FirstPersonHandsAndItems.class)
public class TwoHandFirstPersonStateMixin {
    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void quasarmc$twoHand(LocalPlayer player, float partialTicks, FirstPersonHandsAndItemsRenderState state, CallbackInfo ci) {
        TwoHandedClient.firstPersonExtract(player, state.mainHandItem, state.mainHandRenderState);
        if (TwoHandedClient.firstPerson) {
            state.handRenderSelection = FirstPersonHandsAndItemsRenderState.HandRenderSelection.RENDER_MAIN_HAND_ONLY;
        }
    }
}
