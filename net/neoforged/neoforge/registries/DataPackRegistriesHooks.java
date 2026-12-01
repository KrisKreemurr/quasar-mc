package net.neoforged.neoforge.registries;

import it.unimi.dsi.fastutil.objects.ReferenceOpenHashSet;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.core.Registry;
import net.minecraft.resources.RegistryDataLoader;
import net.minecraft.resources.RegistryValidator;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.RegistryDataLoader.RegistryData;
import org.jetbrains.annotations.ApiStatus.Internal;

@Internal
public final class DataPackRegistriesHooks {
   private static final DataPackRegistriesHooks.DatapackRegistryGroup WORLD_REGISTRIES = new DataPackRegistriesHooks.DatapackRegistryGroup();
   private static final DataPackRegistriesHooks.DatapackRegistryGroup RELOADABLE_REGISTRIES = new DataPackRegistriesHooks.DatapackRegistryGroup();
   private static final DataPackRegistriesHooks.DatapackRegistryGroup SYNCED_REGISTRIES = new DataPackRegistriesHooks.DatapackRegistryGroup();

   private DataPackRegistriesHooks() {
   }

   public static List<RegistryData<?>> captureWorldRegistries(List<RegistryData<?>> list) {
      return WORLD_REGISTRIES.init(list);
   }

   public static List<RegistryData<?>> captureReloadableRegistries(List<RegistryData<?>> list) {
      return RELOADABLE_REGISTRIES.init(list);
   }

   public static List<RegistryData<?>> captureSyncedRegistries(List<RegistryData<?>> list) {
      return SYNCED_REGISTRIES.init(list);
   }

   static <T> void addWorldRegistry(NewDatapackRegistryEvent.RegistryData<T> data) {
      WORLD_REGISTRIES.add(data.loaderData());
      if (data.networkCodec() != null) {
         SYNCED_REGISTRIES.add(new RegistryData(data.loaderData().key(), data.networkCodec(), RegistryValidator.none()));
      }
   }

   static <T> void addReloadableRegistry(NewDatapackRegistryEvent.RegistryData<T> data) {
      RELOADABLE_REGISTRIES.add(data.loaderData());
   }

   public static Stream<RegistryData<?>> getWorldRegistriesWithDimensions() {
      return Stream.concat(WORLD_REGISTRIES.registryData.stream(), RegistryDataLoader.DIMENSION_REGISTRIES.stream());
   }

   public static boolean isWorldRegistry(ResourceKey<? extends Registry<?>> registry) {
      return WORLD_REGISTRIES.registryKeys.contains(registry);
   }

   public static boolean isReloadableRegistry(ResourceKey<? extends Registry<?>> registry) {
      return RELOADABLE_REGISTRIES.registryKeys.contains(registry);
   }

   public static boolean isSyncedRegistry(ResourceKey<? extends Registry<?>> registry) {
      return SYNCED_REGISTRIES.registryKeys.contains(registry);
   }

   static {
      RegistryDataLoader.WORLD_REGISTRIES.size();
   }

   private record DatapackRegistryGroup(List<RegistryData<?>> registryData, Set<ResourceKey<? extends Registry<?>>> registryKeys) {
      DatapackRegistryGroup() {
         this(new ArrayList<>(), new ReferenceOpenHashSet());
      }

      List<RegistryData<?>> init(List<RegistryData<?>> vanillaData) {
         vanillaData.reversed().forEach(this.registryData::addFirst);
         vanillaData.stream().map(RegistryData::key).forEach(this.registryKeys::add);
         return Collections.unmodifiableList(this.registryData);
      }

      void add(RegistryData<?> data) {
         this.registryData.add(data);
         this.registryKeys.add(data.key());
      }
   }
}
