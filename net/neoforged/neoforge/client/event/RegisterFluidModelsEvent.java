package net.neoforged.neoforge.client.event;

import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.block.FluidModel.Unbaked;
import net.minecraft.client.resources.model.sprite.MaterialBaker;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;
import org.jetbrains.annotations.ApiStatus.Internal;

public final class RegisterFluidModelsEvent extends Event implements IModBusEvent {
   private final Map<Fluid, FluidModel> models;
   private final MaterialBaker materials;

   @Internal
   public RegisterFluidModelsEvent(Map<Fluid, FluidModel> models, MaterialBaker materials) {
      this.models = models;
      this.materials = materials;
   }

   public void register(Unbaked model, Supplier<? extends Fluid> fluid) {
      this.register(model, fluid.get());
   }

   public void register(Unbaked model, Fluid fluid) {
      this.register(fluid, model.bake(this.materials, fluid::toString));
   }

   public void register(Unbaked model, Supplier<? extends Fluid> stillFluid, Supplier<? extends Fluid> flowingFluid) {
      this.register(model, stillFluid.get(), flowingFluid.get());
   }

   public void register(Unbaked model, Fluid stillFluid, Fluid flowingFluid) {
      FluidModel baked = model.bake(this.materials, stillFluid::toString);
      this.register(stillFluid, baked);
      this.register(flowingFluid, baked);
   }

   private void register(Fluid fluid, FluidModel model) {
      FluidModel prevModel = this.models.putIfAbsent(fluid, model);
      if (prevModel != null) {
         throw new IllegalStateException(
            String.format(Locale.ROOT, "Duplicate FluidModel registration for Fluid %s (old: %s, new: %s)", fluid, prevModel, model)
         );
      }
   }
}
