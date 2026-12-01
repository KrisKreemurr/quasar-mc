package net.neoforged.neoforge.event;

import java.util.Map;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextKey;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;
import org.jetbrains.annotations.ApiStatus.Internal;

public class RegisterLootContextParamsEvent extends Event implements IModBusEvent {
   private final Map<Identifier, ContextKey<?>> lootContextParams;

   @Internal
   public RegisterLootContextParamsEvent(Map<Identifier, ContextKey<?>> lootContextParams) {
      this.lootContextParams = lootContextParams;
   }

   public void register(ContextKey<?> lootContextParam) {
      if (lootContextParam.name().getNamespace().equals("minecraft")) {
         throw new IllegalArgumentException("Loot context param cannot be in the vanilla namespace.");
      } else if (this.lootContextParams.putIfAbsent(lootContextParam.name(), lootContextParam) != null) {
         throw new IllegalArgumentException("Loot context param already registered for " + lootContextParam.name());
      }
   }
}
