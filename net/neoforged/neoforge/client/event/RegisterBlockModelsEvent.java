package net.neoforged.neoforge.client.event;

import net.minecraft.client.renderer.block.BuiltInBlockModels.Builder;
import net.minecraft.client.renderer.block.BuiltInBlockModels.ModelFactory;
import net.minecraft.client.renderer.block.model.BlockModel.Unbaked;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;
import org.jetbrains.annotations.ApiStatus.Internal;

public final class RegisterBlockModelsEvent extends Event implements IModBusEvent {
   private final Builder builder;

   @Internal
   public RegisterBlockModelsEvent(Builder builder) {
      this.builder = builder;
   }

   public void register(Unbaked specialModel, Block block) {
      this.builder.put(specialModel, block);
   }

   public void register(ModelFactory factory, Block block) {
      this.builder.put(factory, block);
   }

   public void register(ModelFactory factory, Block blockOne, Block blockTwo) {
      this.builder.put(factory, blockOne, blockTwo);
   }

   public Builder getBuilder() {
      return this.builder;
   }
}
