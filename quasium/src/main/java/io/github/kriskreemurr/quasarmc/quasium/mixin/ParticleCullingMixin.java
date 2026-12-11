package io.github.kriskreemurr.quasarmc.quasium.mixin;

import io.github.kriskreemurr.quasarmc.quasium.particle.ParticleCulling;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.state.level.ParticlesRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Quasium particle-cull-1: marks the main view's particle extraction (see {@link ParticleCulling}). */
@Mixin(ParticleEngine.class)
public abstract class ParticleCullingMixin {
    @Inject(method = "extract", at = @At("HEAD"))
    private void quasium$particlesBegin(ParticlesRenderState state, Frustum frustum, Camera camera, float partialTick, CallbackInfo ci) {
        if (camera == Minecraft.getInstance().gameRenderer.mainCamera()) {
            var p = camera.position();
            ParticleCulling.beginMain(p.x, p.y, p.z);
        }
    }

    @Inject(method = "extract", at = @At("RETURN"))
    private void quasium$particlesEnd(ParticlesRenderState state, Frustum frustum, Camera camera, float partialTick, CallbackInfo ci) {
        if (ParticleCulling.mainPass) ParticleCulling.endMain();
    }
}
