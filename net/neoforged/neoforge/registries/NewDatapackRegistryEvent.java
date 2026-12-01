package net.neoforged.neoforge.registries;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.Registry;
import net.minecraft.resources.RegistryValidator;
import net.minecraft.resources.ResourceKey;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;
import org.jspecify.annotations.Nullable;

public final class NewDatapackRegistryEvent extends Event implements IModBusEvent {
   private final List<NewDatapackRegistryEvent.RegistryData<?>> worldRegistries = new ArrayList<>();
   private final List<NewDatapackRegistryEvent.RegistryData<?>> reloadableRegistries = new ArrayList<>();

   NewDatapackRegistryEvent() {
   }

   public <T> void worldRegistry(ResourceKey<Registry<T>> registryKey, Codec<T> codec) {
      this.worldRegistry(registryKey, codec, null);
   }

   public <T> void worldRegistry(ResourceKey<Registry<T>> registryKey, Codec<T> codec, @Nullable Codec<T> networkCodec) {
      this.worldRegistries.add(new NewDatapackRegistryEvent.RegistryData(registryKey, codec, networkCodec));
   }

   public <T> void worldRegistry(Consumer<DatapackRegistryBuilder<T>> builderConsumer) {
      DatapackRegistryBuilder<T> builder = new DatapackRegistryBuilder<>(false);
      builderConsumer.accept(builder);
      this.worldRegistries.add(builder.build());
   }

   public <T> void reloadableRegistry(ResourceKey<Registry<T>> registryKey, Codec<T> codec) {
      this.reloadableRegistries.add(new NewDatapackRegistryEvent.RegistryData(registryKey, codec, null));
   }

   public <T> void reloadableRegistry(Consumer<DatapackRegistryBuilder<T>> builderConsumer) {
      DatapackRegistryBuilder<T> builder = new DatapackRegistryBuilder<>(true);
      builderConsumer.accept(builder);
      this.reloadableRegistries.add(builder.build());
   }

   void process() {
      for (NewDatapackRegistryEvent.RegistryData<?> registryData : this.worldRegistries) {
         DataPackRegistriesHooks.addWorldRegistry(registryData);
      }

      for (NewDatapackRegistryEvent.RegistryData<?> registryData : this.reloadableRegistries) {
         DataPackRegistriesHooks.addReloadableRegistry(registryData);
      }
   }

   record RegistryData<T>(net.minecraft.resources.RegistryDataLoader.RegistryData<T> loaderData, @Nullable Codec<T> networkCodec) {
      RegistryData(ResourceKey<Registry<T>> registryKey, Codec<T> codec, @Nullable Codec<T> networkCodec) {
         this(new net.minecraft.resources.RegistryDataLoader.RegistryData(registryKey, codec, RegistryValidator.none()), networkCodec);
      }
   }
}
