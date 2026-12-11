package io.github.kriskreemurr.quasarmc.quasium.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.kriskreemurr.quasarmc.quasium.entity.MobMeshes;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Quasium mob-mesh-1: tags states with their entity; main-view mobs drawn from kept meshes (see {@link MobMeshes}). */
@Mixin(EntityRenderDispatcher.class)
public abstract class EntityRenderDispatcherMeshMixin {
    @Inject(method = "extractEntity", at = @At("RETURN"))
    private void quasium$tagState(Entity entity, float partialTick, CallbackInfoReturnable<EntityRenderState> cir) {
        if (cir.getReturnValue() instanceof MobMeshes.StateRef r) r.quasium$setEntity(entity);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    @WrapOperation(method = "submit", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;submit(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V"))
    private void quasium$keptMesh(EntityRenderer renderer, EntityRenderState state, PoseStack pose,
                                  SubmitNodeCollector collector, CameraRenderState camera, Operation<Void> original) {
        if (MobMeshes.mainPass && MobMeshes.submit(state, pose, collector,
                into -> original.call(renderer, state, pose, into, camera))) return;
        original.call(renderer, state, pose, collector, camera);
    }
}
