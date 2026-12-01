package net.neoforged.neoforge.common.data;

import java.util.Collection;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.RegistrySetBuilder.PatchedRegistries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.registries.RegistriesDatapackGenerator;
import net.minecraft.data.registries.RegistryPatchGenerator;
import net.minecraft.resources.RegistryDataLoader;
import net.minecraft.resources.RegistryDataLoader.RegistryData;
import net.neoforged.neoforge.registries.DataPackRegistriesHooks;
import org.jspecify.annotations.Nullable;

public class DatapackBuiltinEntriesProvider extends RegistriesDatapackGenerator {
   private final CompletableFuture<Provider> fullRegistries;

   public DatapackBuiltinEntriesProvider(
      PackOutput output, String name, Collection<RegistryData<?>> registryData, CompletableFuture<PatchedRegistries> registries, @Nullable Set<String> modIds
   ) {
      super(output, name, registryData, registries.thenApply(PatchedRegistries::patchesWithConditions), modIds);
      this.fullRegistries = registries.thenApply(PatchedRegistries::full);
   }

   public static DatapackBuiltinEntriesProvider forWorldLayer(
      PackOutput output, String name, CompletableFuture<Provider> worldRegistries, RegistrySetBuilder entriesBuilder, @Nullable Set<String> modIds
   ) {
      return new DatapackBuiltinEntriesProvider(
         output,
         name,
         DataPackRegistriesHooks.getWorldRegistriesWithDimensions().toList(),
         RegistryPatchGenerator.createWorldLookup(worldRegistries, entriesBuilder),
         modIds
      );
   }

   public static DatapackBuiltinEntriesProvider forReloadableLayer(
      PackOutput output,
      String name,
      CompletableFuture<Provider> worldRegistries,
      CompletableFuture<Provider> reloadableRegistries,
      RegistrySetBuilder entriesBuilder,
      @Nullable Set<String> modIds
   ) {
      return new DatapackBuiltinEntriesProvider(
         output,
         name,
         RegistryDataLoader.RELOADABLE_REGISTRIES,
         RegistryPatchGenerator.createReloadableLookup(worldRegistries, reloadableRegistries, entriesBuilder),
         modIds
      );
   }

   public CompletableFuture<Provider> getRegistryProvider() {
      return this.fullRegistries;
   }
}
