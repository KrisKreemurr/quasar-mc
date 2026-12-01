package net.neoforged.neoforge.client.gui.widget;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.gui.components.Button.CreateNarration;
import net.minecraft.client.gui.components.Button.OnPress;
import net.minecraft.client.gui.components.SpriteIconButton.CenteredIcon;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.gui.modlist.ModListScreen;
import net.neoforged.neoforge.client.loading.ClientModLoader;
import net.neoforged.neoforge.common.VersionChecker;
import org.jetbrains.annotations.ApiStatus.Internal;
import org.jspecify.annotations.Nullable;

@Internal
public class ModsButton extends CenteredIcon {
   private static final Identifier UPDATE_INDICATOR_ICON = Identifier.fromNamespaceAndPath("neoforge", "update_indicator");
   @Nullable
   private VersionChecker.Status showNotification;
   private boolean hasCheckedForUpdates = false;

   public ModsButton(
      int width,
      int height,
      Component message,
      int spriteWidth,
      int spriteHeight,
      int spriteOffsetX,
      int spriteOffsetY,
      WidgetSprites sprite,
      OnPress onPress,
      @Nullable Component tooltip,
      @Nullable CreateNarration narration,
      boolean switchToLoadingAfterPress
   ) {
      super(width, height, message, spriteWidth, spriteHeight, spriteOffsetX, spriteOffsetY, sprite, onPress, tooltip, narration, switchToLoadingAfterPress);
   }

   public void extractContents(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
      super.extractContents(guiGraphics, mouseX, mouseY, partialTick);
      if (!this.hasCheckedForUpdates) {
         this.showNotification = ClientModLoader.checkForUpdates();
         this.hasCheckedForUpdates = true;
      }

      if (this.showNotification != null && this.showNotification.shouldDraw() && VersionChecker.isEnabled()) {
         int x = this.getX();
         int y = this.getY();
         int w = this.getWidth();
         int h = this.getHeight();
         guiGraphics.blitSprite(RenderPipelines.GUI_TEXTURED, UPDATE_INDICATOR_ICON, x + w / 2 + 5, y + h / 2 - 13, 8, 8, this.alpha);
      }
   }

   public static ModsButton create(Screen parentScreen) {
      return new ModsButton(
         20,
         20,
         Component.translatable("fml.menu.mods"),
         15,
         15,
         0,
         -1,
         new WidgetSprites(Identifier.fromNamespaceAndPath("neoforge", "icon/neo_logo")),
         var1 -> Minecraft.getInstance().gui.setScreen(ModListScreen.create(parentScreen)),
         Component.translatable("fml.menu.mods"),
         null,
         false
      );
   }
}
