package net.neoforged.neoforge.event;

import net.minecraft.core.cauldron.CauldronInteraction;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ExtraCodecs.LateBoundIdMapper;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;
import org.jetbrains.annotations.ApiStatus.Internal;

public abstract sealed class RegisterCauldronInteractionEvent
   extends Event
   implements IModBusEvent
   permits RegisterCauldronInteractionEvent.Dispatcher,
   RegisterCauldronInteractionEvent.Interaction {
   protected final LateBoundIdMapper<String, net.minecraft.core.cauldron.CauldronInteraction.Dispatcher> idMapper;

   protected RegisterCauldronInteractionEvent(LateBoundIdMapper<String, net.minecraft.core.cauldron.CauldronInteraction.Dispatcher> idMapper) {
      this.idMapper = idMapper;
   }

   public static final class Dispatcher extends RegisterCauldronInteractionEvent {
      @Internal
      public Dispatcher(LateBoundIdMapper<String, net.minecraft.core.cauldron.CauldronInteraction.Dispatcher> idMapper) {
         super(idMapper);
      }

      public void register(Identifier id, net.minecraft.core.cauldron.CauldronInteraction.Dispatcher dispatcher) {
         this.idMapper.put(id.toString(), dispatcher);
      }
   }

   public static final class Interaction extends RegisterCauldronInteractionEvent {
      @Internal
      public Interaction(LateBoundIdMapper<String, net.minecraft.core.cauldron.CauldronInteraction.Dispatcher> idMapper) {
         super(idMapper);
      }

      public void register(Identifier dispatcherId, Item item, CauldronInteraction interaction) {
         net.minecraft.core.cauldron.CauldronInteraction.Dispatcher dispatcher = (net.minecraft.core.cauldron.CauldronInteraction.Dispatcher)this.idMapper
            .getValue(dispatcherId.toShortString());
         if (dispatcher == null) {
            throw new IllegalArgumentException("No dispatcher registered with id: " + dispatcherId);
         } else {
            dispatcher.put(item, interaction);
         }
      }

      public void register(Identifier dispatcherId, TagKey<Item> itemTag, CauldronInteraction interaction) {
         net.minecraft.core.cauldron.CauldronInteraction.Dispatcher dispatcher = (net.minecraft.core.cauldron.CauldronInteraction.Dispatcher)this.idMapper
            .getValue(dispatcherId.toShortString());
         if (dispatcher == null) {
            throw new IllegalArgumentException("No dispatcher registered with id: " + dispatcherId);
         } else {
            dispatcher.put(itemTag, interaction);
         }
      }

      public void registerToAll(Item item, CauldronInteraction interaction) {
         for (net.minecraft.core.cauldron.CauldronInteraction.Dispatcher dispatcher : this.idMapper.values()) {
            dispatcher.put(item, interaction);
         }
      }

      public void registerToAll(TagKey<Item> itemTag, CauldronInteraction interaction) {
         for (net.minecraft.core.cauldron.CauldronInteraction.Dispatcher dispatcher : this.idMapper.values()) {
            dispatcher.put(itemTag, interaction);
         }
      }
   }
}
