package io.github.kriskreemurr.quasarmc.quasium.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.kriskreemurr.quasarmc.quasium.entity.MobMeshes;
import io.github.kriskreemurr.quasarmc.quasium.shadow.AvatarImpostors;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Avatar impostors (stage 2): in the main view, a player shown as a card is one textured quad, not the full model. */
@Mixin(EntityRenderDispatcher.class)
public abstract class ImpostorSubmitMixin {
    @Inject(method = "submit", at = @At("HEAD"), cancellable = true)
    private <S extends EntityRenderState> void quasium$impostor(S state, CameraRenderState camera, double x, double y,
                                                                 double z, PoseStack pose, SubmitNodeCollector out,
                                                                 CallbackInfo ci) {
        if (!MobMeshes.mainPass || !(state instanceof AvatarRenderState avatar)) return;
        if (AvatarImpostors.submitCard(avatar.id, camera, x, y, z, pose, out)) ci.cancel();
    }
}
