package io.github.kriskreemurr.quasarmc.quasium.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import io.github.kriskreemurr.quasarmc.quasium.firstperson.QuasarFirstPerson;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.HitResult;

/**
 * quasar-fp-2e: in our first person the view comes from the avatar's cam_face, not the vanilla eye height, so the
 * crosshair target is picked from the camera too (otherwise you aim at the block next to the one under the crosshair).
 */
@Mixin(LocalPlayer.class)
public class FirstPersonAimMixin {
    @Inject(method = "raycastHitResult", at = @At("HEAD"))
    private void quasium$aimBegin(float a, Entity cameraEntity, CallbackInfoReturnable<HitResult> cir) {
        QuasarFirstPerson.picking = true;
    }

    @Inject(method = "raycastHitResult", at = @At("RETURN"))
    private void quasium$aimEnd(float a, Entity cameraEntity, CallbackInfoReturnable<HitResult> cir) {
        QuasarFirstPerson.picking = false;
    }
}
