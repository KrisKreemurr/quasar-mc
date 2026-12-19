package io.github.kriskreemurr.quasarmc.quasium.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import io.github.kriskreemurr.quasarmc.quasium.firstperson.QuasarFirstPerson;
import net.minecraft.client.Camera;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * quasar-fp-2: in our first person the eye sits on your avatar's cam_face part (Quasar Figura works out where it is
 * each build), so it moves with the neck, head animations and your size. The view direction stays your mouse look.
 */
@Mixin(Camera.class)
public abstract class FirstPersonCameraMixin {
    @Shadow private boolean detached;
    @Shadow private Entity entity;

    @Shadow protected abstract void setPosition(Vec3 position);

    @Inject(method = "alignWithEntity", at = @At("TAIL"))
    private void quasium$fpEye(float partialTicks, CallbackInfo ci) {
        if (detached || entity == null || !QuasarFirstPerson.active()) {
            QuasarFirstPerson.resetEye();
            return;
        }
        double[] o = QuasarFirstPerson.eyeOffset();
        Vec3 eye;
        if (o == null) {
            // quasar-fp-3: no cam_face on the avatar: the built-in vanilla eye point (exact every frame, no smoothing)
            QuasarFirstPerson.resetEye();
            eye = QuasarFirstPerson.defaultEye(entity.getViewXRot(partialTicks), entity.getViewYRot(partialTicks));
        } else {
            eye = QuasarFirstPerson.limitTilt(o, entity.getViewXRot(partialTicks), entity.getViewYRot(partialTicks));
            eye = QuasarFirstPerson.smoothEye(eye);
        }
        QuasarFirstPerson.cameraOnEye = true;
        Vec3 feet = new Vec3(Mth.lerp(partialTicks, entity.xo, entity.getX()),
                Mth.lerp(partialTicks, entity.yo, entity.getY()), Mth.lerp(partialTicks, entity.zo, entity.getZ()));
        // quasar-fp-2f: the eye point can sit outside the hitbox (head leaning out), so check the way out from the
        // vanilla eye (always inside the hitbox) and stop short of any block, like vanilla's third-person camera
        Vec3 safe = feet.add(0, entity.getEyeHeight(), 0);
        Vec3 want = feet.add(eye);
        setPosition(QuasarFirstPerson.unblocked(entity, safe, want));
    }
}
