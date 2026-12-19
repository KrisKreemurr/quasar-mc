package io.github.kriskreemurr.quasarmc.quasium.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import io.github.kriskreemurr.quasarmc.quasium.firstperson.QuasarFirstPerson;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;

/**
 * quasar-fp-3: in our first person, your own vanilla head and hat layer aren't drawn in your view (the camera is inside
 * them). Only for this frame's main-view state; shadows, mirrors and other players set the head visible again.
 */
@Mixin(PlayerModel.class)
public class FirstPersonHeadMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
    private void quasium$fpHideHead(AvatarRenderState state, CallbackInfo ci) {
        PlayerModel self = (PlayerModel) (Object) this;
        boolean hide = state != null && state == QuasarFirstPerson.mainViewState && QuasarFirstPerson.active();
        self.head.visible = !hide;
        if (hide) self.hat.visible = false;
        // quasar-fp-3b: also zero the size, in case another mod (Figura's vanilla-model handling) sets visibility again
        float sc = hide ? 0f : 1f;
        if (hide || self.head.xScale == 0f) {
            self.head.xScale = sc; self.head.yScale = sc; self.head.zScale = sc;
        }
    }
}
