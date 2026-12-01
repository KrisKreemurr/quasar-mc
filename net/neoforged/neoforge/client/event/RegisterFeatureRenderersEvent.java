package net.neoforged.neoforge.client.event;

import net.minecraft.client.renderer.feature.FeatureRenderer;
import net.minecraft.client.renderer.feature.FeatureRendererMap;
import net.minecraft.client.renderer.feature.FeatureRendererType;
import net.minecraft.client.renderer.feature.submit.SubmitNode;
import net.neoforged.bus.api.Event;
import org.jetbrains.annotations.ApiStatus.Internal;

public final class RegisterFeatureRenderersEvent extends Event {
   private final FeatureRendererMap featureRenderers;

   @Internal
   public RegisterFeatureRenderersEvent(FeatureRendererMap featureRenderers) {
      this.featureRenderers = featureRenderers;
   }

   public <S extends SubmitNode> void register(FeatureRendererType<S> type, FeatureRenderer<S> renderer) {
      if (this.featureRenderers.get(type) != null) {
         throw new IllegalStateException("Duplicate renderer registration for " + type);
      } else {
         this.featureRenderers.put(type, renderer);
      }
   }
}
