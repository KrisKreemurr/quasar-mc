package io.github.kriskreemurr.quasarmc.unbound.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.kriskreemurr.quasarmc.unbound.ghost.client.GhostClient;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.UvMapping;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Ghost look (user, 2026-12-20, "like the mock"): the player's own skin, see-through and pulled toward pale icy
 * blue, plus an additive glow pass of the same skin (light pixels glow more, so hair and eyes stay darker), a
 * slight emission and a slow bob. Legs and layers are hidden by GhostLegsMixin / GhostLayersMixin.
 */
@Mixin(LivingEntityRenderer.class)
public abstract class GhostRenderMixin {
    @WrapOperation(
            method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitModel(Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/rendertype/RenderType;IIILnet/minecraft/client/renderer/texture/UvMapping;I)V"))
    private void quasar$ghost(SubmitNodeCollector collector, Model<?> model, Object state, PoseStack pose, RenderType type,
                              int light, int overlay, int color, UvMapping uv, int outline, Operation<Void> original) {
        if (!(state instanceof AvatarRenderState a) || !GhostClient.isGhostId(a.id)) {
            original.call(collector, model, state, pose, type, light, overlay, color, uv, outline);
            return;
        }
        Identifier skin = a.skin.body().texturePath();
        int lit = LightCoordsUtil.pack(Math.max(LightCoordsUtil.block(light), 9), LightCoordsUtil.sky(light));
        pose.pushPose();
        pose.translate(0f, (float) (-0.08 * Math.sin(a.ageInTicks * 0.09)) - 0.05f, 0f);
        original.call(collector, model, state, pose, RenderTypes.entityTranslucent(skin), lit, overlay, ARGB.color(150, 205, 228, 255), uv, outline);
        original.call(collector, model, state, pose, RenderTypes.eyes(skin), LightCoordsUtil.FULL_BRIGHT, overlay, ARGB.color(255, 78, 104, 130), uv, outline);
        pose.popPose();
    }
}
