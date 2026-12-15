package io.github.kriskreemurr.quasarmc.quasium.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.kriskreemurr.quasarmc.quasium.particle.ParticleCulling;
import net.minecraft.client.particle.FallingLeavesParticle;
import net.minecraft.client.particle.QuadParticleGroup;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.culling.Frustum;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Quasium particle-cull-1: in the view cone and not behind terrain (see {@link ParticleCulling}).
 * leaf-cull-1: a falling leaf hidden behind terrain is removed (leaves spawn all the time; one out of sight is pure
 * upkeep). Other particles only skip drawing and keep ticking.
 */
@Mixin(QuadParticleGroup.class)
public abstract class QuadParticleGroupCullMixin {
    @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/culling/Frustum;pointInFrustum(DDD)Z"))
    private boolean quasium$notBehindTerrain(Frustum frustum, double x, double y, double z, Operation<Boolean> original,
                                             @Local SingleQuadParticle particle) {
        if (!original.call(frustum, x, y, z)) return false;
        if (ParticleCulling.visible(x, y, z)) return true;
        if (particle instanceof FallingLeavesParticle) {
            particle.remove();
            ParticleCulling.leafRemoved();
        }
        return false;
    }
}
