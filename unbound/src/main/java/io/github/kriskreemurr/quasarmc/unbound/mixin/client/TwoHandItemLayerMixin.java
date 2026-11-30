package io.github.kriskreemurr.quasarmc.unbound.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.kriskreemurr.quasarmc.unbound.twohand.client.TwoHandedClient;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.PlayerItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Two-handed blocks, third person: the carried block sits in front of the chest instead of in one hand. */
@Mixin(PlayerItemInHandLayer.class)
public class TwoHandItemLayerMixin {
    @Inject(method = "submitArmWithItem(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lnet/minecraft/client/renderer/item/ItemStackRenderState;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/HumanoidArm;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;I)V",
        at = @At("HEAD"), cancellable = true)
    private void quasarmc$twoHand(AvatarRenderState state, ItemStackRenderState item, ItemStack stack, HumanoidArm arm,
            PoseStack ps, SubmitNodeCollector out, int light, CallbackInfo ci) {
        if (item.isEmpty() || !TwoHandedClient.carriedBlock(state, arm)) return;
        if (!(((RenderLayer<?, ?>) (Object) this).getParentModel() instanceof HumanoidModel<?> model)) return;
        TwoHandedClient.thirdPersonBlock(model, state, item, ps, out, light);
        ci.cancel();
    }
}
