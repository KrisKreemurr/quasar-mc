package net.neoforged.neoforge.client.gui.widget;

import com.google.errorprone.annotations.CanIgnoreReturnValue;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;

public class SolidColorWidget extends AbstractWidget {
   private int color;
   private int shadowColor;

   public SolidColorWidget(int x, int y, int width, int height) {
      super(x, y, width, height, Component.empty());
   }

   public SolidColorWidget(int width, int height) {
      this(0, 0, width, height);
   }

   @CanIgnoreReturnValue
   public SolidColorWidget setColor(int color) {
      this.color = color;
      return this;
   }

   public int getColor() {
      return this.color;
   }

   @CanIgnoreReturnValue
   public SolidColorWidget setShadowColor(int shadowColor) {
      this.shadowColor = shadowColor;
      return this;
   }

   public int getShadowColor() {
      return this.shadowColor;
   }

   @CanIgnoreReturnValue
   public SolidColorWidget calculateShadow() {
      return this.setShadowColor(ARGB.scaleRGB(this.getColor(), 0.25F));
   }

   protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
      graphics.fill(
         RenderPipelines.GUI, this.getX() + 1, this.getY() + 1, this.getX() + 1 + this.getWidth(), this.getY() + 1 + this.getHeight(), this.shadowColor
      );
      graphics.fill(RenderPipelines.GUI, this.getX(), this.getY(), this.getX() + this.getWidth(), this.getY() + this.getHeight(), this.color);
   }

   protected void updateWidgetNarration(NarrationElementOutput output) {
   }

   public boolean shouldTakeFocusAfterInteraction() {
      return false;
   }

   public boolean isActive() {
      return false;
   }

   protected void handleCursor(GuiGraphicsExtractor graphics) {
   }
}
