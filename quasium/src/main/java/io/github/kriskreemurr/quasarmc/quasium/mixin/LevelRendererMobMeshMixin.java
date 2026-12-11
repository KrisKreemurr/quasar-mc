package io.github.kriskreemurr.quasarmc.quasium.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.kriskreemurr.quasarmc.quasium.entity.MobMeshes;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Quasium mob-mesh-1: only the main view's entities use kept meshes. */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererMobMeshMixin {
    @Inject(method = "submitEntities", at = @At("HEAD"))
    private void quasium$mobMeshesBegin(PoseStack poseStack, LevelRenderState state, SubmitNodeCollector output, CallbackInfo ci) {
        MobMeshes.beginMain();
    }

    @Inject(method = "submitEntities", at = @At("RETURN"))
    private void quasium$mobMeshesEnd(PoseStack poseStack, LevelRenderState state, SubmitNodeCollector output, CallbackInfo ci) {
        MobMeshes.endMain();
    }
}
