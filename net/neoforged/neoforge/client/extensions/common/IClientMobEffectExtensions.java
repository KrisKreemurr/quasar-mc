package net.neoforged.neoforge.client.extensions.common;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;

public interface IClientMobEffectExtensions {
   IClientMobEffectExtensions DEFAULT = new IClientMobEffectExtensions() {};

   static IClientMobEffectExtensions of(MobEffectInstance instance) {
      return of((MobEffect)instance.getEffect().value());
   }

   static IClientMobEffectExtensions of(MobEffect effect) {
      return ClientExtensionsManager.MOB_EFFECT_EXTENSIONS.getOrDefault(effect, DEFAULT);
   }

   default boolean isVisibleInInventory(MobEffectInstance instance) {
      return true;
   }

   default boolean isVisibleInGui(MobEffectInstance instance) {
      return true;
   }

   default boolean extractInventoryIcon(
      MobEffectInstance instance, AbstractContainerScreen<?> screen, GuiGraphicsExtractor graphics, int x, int y, int width, int height, int color
   ) {
      return false;
   }

   default boolean extractInventoryText(
      MobEffectInstance instance, AbstractContainerScreen<?> screen, GuiGraphicsExtractor graphics, int x, int y, int canvasWidth, int color
   ) {
      return false;
   }

   default boolean extractHudIcon(MobEffectInstance instance, Hud hud, GuiGraphicsExtractor graphics, int x, int y, int width, int height, int color) {
      return false;
   }
}
