package io.github.kriskreemurr.quasarmc.quasium.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import io.github.kriskreemurr.quasarmc.quasium.firstperson.QuasarFirstPerson;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** quasar-fp-1b: with your body drawn in first person, looking down moves the eye forward over your chest. */
@Mixin(Camera.class)
public abstract class FirstPersonCameraMixin {
    @Shadow private Vec3 position;
    @Shadow private boolean detached;
    @Shadow private float yRot;
    @Shadow private float xRot;
    @Shadow private Entity entity;

    @Shadow protected abstract void setPosition(Vec3 position);

    @Inject(method = "alignWithEntity", at = @At("TAIL"))
    private void quasium$fpLookDown(float partialTicks, CallbackInfo ci) {
        if (detached || entity == null || !QuasarFirstPerson.active()) return;
        double off = QuasarFirstPerson.lookDownForward(xRot);
        if (off <= 0) return;
        double yaw = Math.toRadians(yRot);
        setPosition(new Vec3(position.x - Math.sin(yaw) * off, position.y, position.z + Math.cos(yaw) * off));
    }
}
