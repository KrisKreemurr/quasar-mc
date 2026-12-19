package io.github.kriskreemurr.quasarmc.quasium.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import io.github.kriskreemurr.quasarmc.quasium.firstperson.QuasarFirstPerson;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** quasar-fp-2e: while the crosshair target is picked, your eye is where the first-person camera is. */
@Mixin(Entity.class)
public class FirstPersonEyeMixin {
    @Inject(method = "getEyePosition(F)Lnet/minecraft/world/phys/Vec3;", at = @At("HEAD"), cancellable = true)
    private void quasium$aimFromCamera(float partialTicks, CallbackInfoReturnable<Vec3> cir) {
        if (!QuasarFirstPerson.picking) return;
        Minecraft mc = Minecraft.getInstance();
        if ((Object) this != mc.player || !QuasarFirstPerson.cameraOnEye) return;
        cir.setReturnValue(mc.gameRenderer.mainCamera().position());
    }
}
