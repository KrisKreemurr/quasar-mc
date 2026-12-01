package net.neoforged.neoforge.event.server;

import java.util.Map;
import net.minecraft.resources.Identifier;
import net.minecraft.server.jsonrpc.api.SchemaComponent;
import net.neoforged.bus.api.Event;
import org.jetbrains.annotations.ApiStatus.Internal;

public class RegisterRpcSchemaEvent extends Event {
   private final Map<String, SchemaComponent<?>> components;

   @Internal
   public RegisterRpcSchemaEvent(Map<String, SchemaComponent<?>> components) {
      this.components = components;
   }

   public void register(SchemaComponent<?> component) {
      Identifier key = Identifier.parse(component.name());
      if (this.components.containsKey(key.toString())) {
         throw new IllegalArgumentException("Duplicate SchemaComponent: " + key);
      } else {
         this.components.put(key.toString(), component);
      }
   }
}
