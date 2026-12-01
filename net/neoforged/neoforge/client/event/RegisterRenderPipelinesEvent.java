package net.neoforged.neoforge.client.event;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.renderer.oit.OitPipelineSet;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;
import org.jetbrains.annotations.ApiStatus.Internal;

public class RegisterRenderPipelinesEvent extends Event implements IModBusEvent {
   private final RegisterRenderPipelinesEvent.Registrar registrar;

   @Internal
   public RegisterRenderPipelinesEvent(RegisterRenderPipelinesEvent.Registrar registrar) {
      this.registrar = registrar;
   }

   public void registerPipeline(RenderPipeline pipeline) {
      this.registrar.register(pipeline, false);
   }

   public void registerOptionalPipeline(RenderPipeline pipeline) {
      this.registrar.register(pipeline, true);
   }

   public void registerOitPipelineSet(OitPipelineSet pipelineSet) {
      this.registrar.register(pipelineSet.depthBoundsPipeline(), false);
      this.registrar.register(pipelineSet.transmittancePipeline(), false);
      this.registrar.register(pipelineSet.accumulatePipeline(), false);
   }

   @FunctionalInterface
   @Internal
   public interface Registrar {
      void register(RenderPipeline var1, boolean var2);
   }
}
