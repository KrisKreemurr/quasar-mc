package net.neoforged.neoforge.client.event;

import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.state.OptionsRenderState;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.neoforged.bus.api.Event;
import org.jetbrains.annotations.ApiStatus.Internal;

public final class PrepareRenderBuffersEvent extends Event {
   private final LevelRenderer levelRenderer;
   private final LevelRenderState levelRenderState;
   private final OptionsRenderState optionsRenderState;

   @Internal
   public PrepareRenderBuffersEvent(LevelRenderer levelRenderer, LevelRenderState levelRenderState, OptionsRenderState optionsRenderState) {
      this.levelRenderer = levelRenderer;
      this.levelRenderState = levelRenderState;
      this.optionsRenderState = optionsRenderState;
   }

   public LevelRenderer getLevelRenderer() {
      return this.levelRenderer;
   }

   public LevelRenderState getLevelRenderState() {
      return this.levelRenderState;
   }

   public OptionsRenderState getOptionsRenderState() {
      return this.optionsRenderState;
   }
}
