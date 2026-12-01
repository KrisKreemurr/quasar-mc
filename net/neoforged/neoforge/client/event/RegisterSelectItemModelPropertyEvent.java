package net.neoforged.neoforge.client.event;

import net.minecraft.client.renderer.item.properties.select.SelectItemModelProperty.Type;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs.LateBoundIdMapper;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;
import org.jetbrains.annotations.ApiStatus.Internal;

public class RegisterSelectItemModelPropertyEvent extends Event implements IModBusEvent {
   private final LateBoundIdMapper<Identifier, Type<?, ?>> idMapper;

   @Internal
   public RegisterSelectItemModelPropertyEvent(LateBoundIdMapper<Identifier, Type<?, ?>> idMapper) {
      this.idMapper = idMapper;
   }

   public void register(Identifier location, Type<?, ?> source) {
      this.idMapper.put(location, source);
   }
}
