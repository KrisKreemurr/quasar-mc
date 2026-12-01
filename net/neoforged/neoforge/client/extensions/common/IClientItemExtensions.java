package net.neoforged.neoforge.client.extensions.common;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.HumanoidModel.ArmPose;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.client.resources.model.EquipmentClientInfo.Layer;
import net.minecraft.client.resources.model.EquipmentClientInfo.LayerType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.neoforged.neoforge.client.ClientHooks;
import org.jspecify.annotations.Nullable;

public interface IClientItemExtensions {
   IClientItemExtensions DEFAULT = new IClientItemExtensions() {};

   static IClientItemExtensions of(ItemStack stack) {
      return of(stack.getItem());
   }

   static IClientItemExtensions of(Item item) {
      return ClientExtensionsManager.ITEM_EXTENSIONS.getOrDefault(item, DEFAULT);
   }

   @Nullable
   default Font getFont(ItemStack stack, IClientItemExtensions.FontContext context) {
      return null;
   }

   @Nullable
   default ArmPose getArmPose(LivingEntity entityLiving, InteractionHand hand, ItemStack itemStack) {
      return null;
   }

   default boolean applyForgeHandTransform(
      PoseStack poseStack,
      PlayerRenderState playerRenderState,
      HumanoidArm arm,
      ItemStack itemInHand,
      float partialTick,
      float equipProcess,
      float swingProcess
   ) {
      return false;
   }

   default Model getHumanoidArmorModel(ItemStack itemStack, LayerType layerType, Model original) {
      return original;
   }

   default Model getGenericArmorModel(ItemStack itemStack, LayerType layerType, Model original) {
      Model replacement = this.getHumanoidArmorModel(itemStack, layerType, original);
      if (replacement != original) {
         if (original instanceof HumanoidModel<?> originalHumanoid && replacement instanceof HumanoidModel<?> replacementHumanoid) {
            ClientHooks.copyModelProperties(originalHumanoid, replacementHumanoid);
         }

         return replacement;
      } else {
         return original;
      }
   }

   default void setupModelAnimations(
      LivingEntity livingEntity,
      ItemStack itemStack,
      EquipmentSlot equipmentSlot,
      Model model,
      float limbSwing,
      float limbSwingAmount,
      float partialTick,
      float ageInTicks,
      float netHeadYaw,
      float headPitch
   ) {
   }

   default void renderFirstPersonOverlay(
      ItemStack stack, EquipmentSlot equipmentSlot, Player player, GuiGraphicsExtractor guiGraphics, DeltaTracker deltaTracker
   ) {
   }

   default boolean shouldBobAsEntity(ItemStack stack) {
      return true;
   }

   default boolean shouldSpreadAsEntity(ItemStack stack) {
      return true;
   }

   default int getArmorLayerTintColor(ItemStack stack, Layer layer, int layerIdx, int fallbackColor) {
      return EquipmentLayerRenderer.getColorForLayer(layer, fallbackColor);
   }

   default int getDefaultDyeColor(ItemStack stack) {
      return DyedItemColor.getOrDefault(stack, 0);
   }

   @Nullable
   default Identifier getArmorTexture(ItemStack stack, LayerType type, Layer layer, Identifier _default) {
      return null;
   }

   default Identifier getScopeOverlayTexture(ItemStack stack) {
      return Hud.SPYGLASS_SCOPE_LOCATION;
   }

   public static enum FontContext {
      ITEM_COUNT,
      TOOLTIP,
      SELECTED_ITEM_NAME;
   }
}
