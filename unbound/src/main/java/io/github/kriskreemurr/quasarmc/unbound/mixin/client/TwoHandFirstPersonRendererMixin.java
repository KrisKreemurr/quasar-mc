package io.github.kriskreemurr.quasarmc.unbound.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.kriskreemurr.quasarmc.unbound.twohand.client.TwoHandedClient;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Two-handed blocks, first person: both hands (vanilla's two-handed map hands) under a bigger block, locked in front
 * of you. The offhand isn't drawn at all.
 */
@Mixin(FirstPersonHandsAndItemsRenderer.class)
public abstract class TwoHandFirstPersonRendererMixin {
    @Shadow
    private void renderMapHand(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, HumanoidArm arm,
            PlayerRenderState playerState) {}

    @Inject(method = "submitArmWithItem", at = @At("HEAD"), cancellable = true)
    private void quasarmc$twoHand(PlayerRenderState playerState, FirstPersonHandsAndItemsRenderState state, float partialTicks,
            float xRot, InteractionHand hand, float attack, ItemStack itemStack, float inverseArmHeight, PoseStack ps,
            SubmitNodeCollector out, int light, CallbackInfo ci) {
        if (!TwoHandedClient.firstPerson) return;
        ci.cancel();
        if (hand != InteractionHand.MAIN_HAND || state.isScoping || playerState.avatarRenderState == null) return;
        ps.pushPose();
        TwoHandedClient.firstPersonSwing(ps, attack, inverseArmHeight);
        ps.translate(0f, TwoHandedClient.fpY(), TwoHandedClient.fpZ());
        if (!playerState.avatarRenderState.isInvisible) {
            ps.pushPose();
            ps.rotateDegrees(Axis.XP, TwoHandedClient.fpHandsTilt());
            ps.rotateDegrees(Axis.YP, 90f);
            this.renderMapHand(ps, out, light, HumanoidArm.RIGHT, playerState);
            this.renderMapHand(ps, out, light, HumanoidArm.LEFT, playerState);
            ps.popPose();
        }
        TwoHandedClient.firstPersonBlock(ps, out, light, state.mainHandRenderState);
        ps.popPose();
    }
}
