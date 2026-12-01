package net.neoforged.neoforge.data.loading;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.registries.MultiRegistryBootstrap;
import net.minecraft.core.registries.SingleRegistryBootstrap;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryDataLoader;
import net.minecraft.resources.ResourceKey;
import net.neoforged.neoforge.common.data.DatapackBuiltinEntriesProvider;
import net.neoforged.neoforge.data.event.DatapackRegistryGatherer;
import net.neoforged.neoforge.data.event.DatapackRegistrySets;
import net.neoforged.neoforge.registries.DataPackRegistriesHooks;
import org.apache.commons.lang3.mutable.MutableBoolean;
import org.jspecify.annotations.Nullable;

record DatapackRegistryGathererImpl(
   @Nullable DatapackRegistryGatherer global,
   String id,
   DatapackRegistrySets<RegistrySetBuilder> builder,
   Set<String> modIds,
   DatapackRegistrySets<MutableBoolean> hasEntries
) implements DatapackRegistryGatherer {
   DatapackRegistryGathererImpl(DatapackRegistryGatherer global, String id, Set<String> modIds) {
      this(
         global,
         id,
         new DatapackRegistrySets<>(new RegistrySetBuilder(), new RegistrySetBuilder()),
         modIds,
         new DatapackRegistrySets<>(new MutableBoolean(), new MutableBoolean())
      );
   }

   DatapackRegistryGathererImpl(Set<String> modIds) {
      this(
         null,
         "Global",
         new DatapackRegistrySets<>(new RegistrySetBuilder(), new RegistrySetBuilder()),
         modIds,
         new DatapackRegistrySets<>(new MutableBoolean(), new MutableBoolean())
      );
   }

   @Override
   public <T> DatapackRegistryGatherer add(ResourceKey<? extends Registry<T>> registryKey, SingleRegistryBootstrap<T> bootstrap) throws IllegalArgumentException {
      if (this.global != null) {
         this.global.add(registryKey, bootstrap);
      }

      if (isWorldOrDimensionRegistry(registryKey)) {
         this.hasEntries.worldAndDimension().setTrue();
         this.builder.worldAndDimension().add(registryKey, bootstrap);
      } else {
         if (!DataPackRegistriesHooks.isReloadableRegistry(registryKey)) {
            throw new IllegalArgumentException(
               registryKey.identifier()
                  + " is not a valid datapack registry."
                  + (
                     registryKey.identifier().getNamespace().equals("minecraft")
                        ? ""
                        : " Make sure your registry has been registered via 'NewDatapackRegistryEvent'."
                  )
            );
         }

         this.hasEntries.reloadable().setTrue();
         this.builder.reloadable().add(registryKey, bootstrap);
      }

      return this;
   }

   @Override
   public DatapackRegistryGatherer add(MultiRegistryBootstrap bootstrap) throws IllegalArgumentException {
      if (this.global != null) {
         this.global.add(bootstrap);
      }

      record RegistriesByLayer(Set<Identifier> world, Set<Identifier> reloadable, Set<Identifier> invalid) {
      }

      if (bootstrap.requestedRegistries().stream().allMatch(DatapackRegistryGathererImpl::isWorldOrDimensionRegistry)) {
         this.hasEntries.worldAndDimension().setTrue();
         this.builder.worldAndDimension().add(bootstrap);
      } else {
         if (!bootstrap.requestedRegistries().stream().allMatch(DataPackRegistriesHooks::isReloadableRegistry)) {
            RegistriesByLayer keysByLayer = bootstrap.requestedRegistries()
               .stream()
               .collect(() -> new RegistriesByLayer(new HashSet<>(), new HashSet<>(), new HashSet<>()), (layers, registryKey) -> {
                  if (isWorldOrDimensionRegistry((ResourceKey<? extends Registry<?>>)registryKey)) {
                     layers.world().add(registryKey.identifier());
                  } else if (DataPackRegistriesHooks.isReloadableRegistry((ResourceKey<? extends Registry<?>>)registryKey)) {
                     layers.reloadable().add(registryKey.identifier());
                  } else {
                     layers.invalid().add(registryKey.identifier());
                  }
               }, (a, b) -> {
                  a.world().addAll(b.world());
                  a.reloadable().addAll(b.reloadable());
                  a.invalid().addAll(b.invalid());
               });
            throw new IllegalArgumentException(
               "Requested registries must all be in the same layer. Currently, world: "
                  + keysByLayer.world()
                  + ", reloadable: "
                  + keysByLayer.reloadable()
                  + ", invalid: "
                  + keysByLayer.invalid()
            );
         }

         this.hasEntries.reloadable().setTrue();
         this.builder.reloadable().add(bootstrap);
      }

      return this;
   }

   private static boolean isWorldOrDimensionRegistry(ResourceKey<? extends Registry<?>> registryKey) {
      return DataPackRegistriesHooks.isWorldRegistry(registryKey)
         || RegistryDataLoader.DIMENSION_REGISTRIES.stream().anyMatch(data -> data.key().equals(registryKey));
   }

   DatapackRegistrySets<CompletableFuture<Provider>> createGlobal(CompletableFuture<Provider> worldRegistries) {
      CompletableFuture<Provider> worldAndDimension = worldRegistries;
      if (this.hasEntries.worldAndDimension().booleanValue()) {
         worldAndDimension = DatapackBuiltinEntriesProvider.forWorldLayer(
               null, "World (" + this.id + "): " + this.modIds, worldRegistries, this.builder.worldAndDimension(), this.modIds
            )
            .getRegistryProvider();
      }

      CompletableFuture<Provider> reloadable = worldAndDimension.thenApply(VanillaRegistries::createReloadableLookup);
      if (this.hasEntries.reloadable().booleanValue()) {
         reloadable = DatapackBuiltinEntriesProvider.forReloadableLayer(
               null, "Reloadable (" + this.id + "): " + this.modIds, worldAndDimension, reloadable, this.builder.reloadable(), this.modIds
            )
            .getRegistryProvider();
      }

      return new DatapackRegistrySets<>(worldAndDimension, reloadable);
   }

   void createSub(DataGenerator generator, DatapackRegistrySets<CompletableFuture<Provider>> registrySets, int index) {
      CompletableFuture<Provider> worldAndDimension = registrySets.worldAndDimension();
      if (this.hasEntries.worldAndDimension().booleanValue()) {
         worldAndDimension = ((DatapackBuiltinEntriesProvider)generator.addProvider(
               true,
               DatapackBuiltinEntriesProvider.forWorldLayer(
                  generator.getPackOutput(),
                  "World (" + this.id + "[" + index + "]): " + this.modIds,
                  worldAndDimension,
                  this.builder.worldAndDimension(),
                  this.modIds
               )
            ))
            .getRegistryProvider();
      }

      if (this.hasEntries.reloadable().booleanValue()) {
         generator.addProvider(
            true,
            DatapackBuiltinEntriesProvider.forReloadableLayer(
               generator.getPackOutput(),
               "Reloadable (" + this.id + "[" + index + "]): " + this.modIds,
               worldAndDimension,
               registrySets.reloadable(),
               this.builder.reloadable(),
               this.modIds
            )
         );
      }
   }
}
