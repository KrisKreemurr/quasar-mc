package net.neoforged.neoforge.client.gui.widget;

import net.minecraft.client.gui.ComponentPath;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.LogoRenderer;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.navigation.FocusNavigationEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

public class ResizableTextureImageWidget extends AbstractWidget {
   @Nullable
   private LogoRenderer logoRenderer;
   private Identifier texture;
   private int textureWidth;
   private int textureHeight;

   public ResizableTextureImageWidget(int x, int y, int width, int height, Identifier texture, int textureWidth, int textureHeight) {
      super(x, y, width, height, CommonComponents.EMPTY);
      this.texture = texture;
      this.textureWidth = textureWidth;
      this.textureHeight = textureHeight;
   }

   protected void updateWidgetNarration(NarrationElementOutput output) {
   }

   public void playDownSound(SoundManager soundManager) {
   }

   public boolean isActive() {
      return false;
   }

   @Nullable
   public ComponentPath nextFocusPath(FocusNavigationEvent navigationEvent) {
      return null;
   }

   protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
      if (this.logoRenderer != null) {
         graphics.pose().pushMatrix();
         float adjust = 6.0F;
         graphics.pose().translate(this.getX() + adjust / 2.0F, this.getY());
         graphics.pose().scale((256.0F - adjust) / 256.0F);
         this.logoRenderer.extractRenderState(graphics, this.getWidth(), 1.0F, 0);
         graphics.pose().popMatrix();
      } else {
         graphics.blit(
            RenderPipelines.GUI_TEXTURED,
            this.texture,
            this.getX(),
            this.getY(),
            0.0F,
            0.0F,
            this.getWidth(),
            this.getHeight(),
            this.textureWidth,
            this.textureHeight
         );
      }
   }

   public void updateResource(Identifier identifier, int textureWidth, int textureHeight) {
      this.texture = identifier;
      this.textureWidth = textureWidth;
      this.textureHeight = textureHeight;
      this.logoRenderer = null;
      this.setSize(textureWidth, textureHeight);
   }

   public void useMinecraftLogo(int width) {
      this.logoRenderer = new LogoRenderer(true);
      this.textureWidth = width;
      this.textureHeight = 51;
      this.setSize(this.textureWidth, this.textureHeight);
   }
}
