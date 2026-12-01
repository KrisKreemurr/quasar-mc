package net.neoforged.neoforge.client.event;

import com.mojang.serialization.MapCodec;
import net.minecraft.client.renderer.item.ItemModel.Unbaked;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs.LateBoundIdMapper;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;
import org.jetbrains.annotations.ApiStatus.Internal;

public class RegisterItemModelsEvent extends Event implements IModBusEvent {
   private final LateBoundIdMapper<Identifier, MapCodec<? extends Unbaked>> idMapper;

   @Internal
   public RegisterItemModelsEvent(LateBoundIdMapper<Identifier, MapCodec<? extends Unbaked>> idMapper) {
      this.idMapper = idMapper;
   }

   public void register(Identifier location, MapCodec<? extends Unbaked> source) {
      this.idMapper.put(location, source);
   }
}
