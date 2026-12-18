package io.github.kriskreemurr.quasarmc.quasium.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import io.github.kriskreemurr.quasarmc.quasium.firstperson.QuasarFirstPerson;
import net.minecraft.client.renderer.GameRenderer;

/** quasar-fp-1: no floating vanilla hand while your own body is drawn; your model's arms hold the items. */
@Mixin(GameRenderer.class)
public class FirstPersonHandMixin {
    @Inject(method = "renderItemInHand", at = @At("HEAD"), cancellable = true)
    private void quasium$fpNoHand(CallbackInfo ci) {
        if (QuasarFirstPerson.active()) ci.cancel();
    }
}
