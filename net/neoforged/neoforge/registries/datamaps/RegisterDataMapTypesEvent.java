package net.neoforged.neoforge.registries.datamaps;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;
import net.neoforged.neoforge.registries.DataPackRegistriesHooks;
import org.jetbrains.annotations.ApiStatus.Internal;

public class RegisterDataMapTypesEvent extends Event implements IModBusEvent {
   private final Map<ResourceKey<Registry<?>>, Map<Identifier, DataMapType<?, ?>>> attachments;

   @Internal
   public RegisterDataMapTypesEvent(Map<ResourceKey<Registry<?>>, Map<Identifier, DataMapType<?, ?>>> attachments) {
      this.attachments = attachments;
   }

   public <T, R> void register(DataMapType<R, T> type) {
      ResourceKey<Registry<R>> registry = type.registryKey();
      if (type.networkCodec() != null) {
         if (DataPackRegistriesHooks.isWorldRegistry(registry) && !DataPackRegistriesHooks.isSyncedRegistry(registry)) {
            throw new UnsupportedOperationException(
               "Cannot register synced data map " + type.id() + " for world datapack registry " + registry.identifier() + " that is not synced!"
            );
         }

         if (DataPackRegistriesHooks.isReloadableRegistry(registry)) {
            throw new UnsupportedOperationException(
               "Cannot register synced data map "
                  + type.id()
                  + " for reloadable datapack registry "
                  + registry.identifier()
                  + ", reloadable registries do not support sync"
            );
         }
      }

      Map map = this.attachments.computeIfAbsent(registry, k -> new HashMap<>());
      if (map.containsKey(type.id())) {
         throw new IllegalArgumentException("Tried to register data map type with ID " + type.id() + " to registry " + registry.identifier() + " twice");
      } else {
         map.put(type.id(), type);
      }
   }
}
