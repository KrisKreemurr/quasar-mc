package net.neoforged.neoforge.data.event;

import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.RegistrySetBuilder.PatchedRegistries;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.data.registries.RegistryPatchGenerator;
import net.minecraft.data.tags.TagsProvider;
import net.minecraft.data.tags.TagsProvider.TagLookup;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.data.DatapackBuiltinEntriesProvider;
import org.jspecify.annotations.Nullable;

public final class PackGenerator {
   private final GatherDataEvent owner;
   private final PackOutput output;
   private final net.minecraft.data.DataGenerator.PackGenerator internalGenerator;
   @Nullable
   CompletableFuture<Provider> worldRegistriesWithModdedEntries = null;
   @Nullable
   CompletableFuture<Provider> reloadableRegistries = null;
   @Nullable
   CompletableFuture<Provider> reloadableRegistriesWithModdedEntries = null;

   PackGenerator(GatherDataEvent owner, PackOutput output, String providerPrefix) {
      this.owner = owner;
      this.output = output;
      this.internalGenerator = owner.getGenerator().getPackGenerator(true, providerPrefix, output);
   }

   public PackOutput getPackOutput() {
      return this.output;
   }

   public CompletableFuture<Provider> getWorldLookupProvider() {
      return Objects.requireNonNullElse(this.worldRegistriesWithModdedEntries, this.owner.getWorldLookupProvider());
   }

   public CompletableFuture<Provider> getReloadableLookupProvider() {
      if (this.reloadableRegistriesWithModdedEntries != null) {
         return this.reloadableRegistriesWithModdedEntries;
      } else {
         if (this.reloadableRegistries == null) {
            this.reloadableRegistries = RegistryPatchGenerator.createReloadableLookup(
                  this.getWorldLookupProvider(), this.owner.getReloadableLookupProvider(), new RegistrySetBuilder()
               )
               .thenApply(PatchedRegistries::full);
         }

         return this.reloadableRegistries;
      }
   }

   public <T extends DataProvider> T addProvider(T provider) {
      return this.createProvider(var1x -> provider);
   }

   public <T extends DataProvider> T createProvider(PackGenerator.DataProviderFromOutput<T> builder) {
      return (T)this.internalGenerator.addProvider(builder::create);
   }

   public <T extends DataProvider> T createProvider(PackGenerator.DataProviderFromOutputLookup<T> builder) {
      return this.createProvider(output -> builder.create(output, this.getReloadableLookupProvider()));
   }

   public void createBlockAndItemTags(
      PackGenerator.DataProviderFromOutputLookup<TagsProvider<Block>> blockTagsProvider, PackGenerator.ItemTagsProvider itemTagsProvider
   ) {
      TagsProvider<Block> blockTags = this.createProvider(blockTagsProvider);
      this.createProvider(output -> itemTagsProvider.create(output, this.getReloadableLookupProvider(), blockTags.contentsGetter()));
   }

   public void createWorldRegistryObjects(RegistrySetBuilder entriesBuilder) {
      this.createWorldRegistryObjects(entriesBuilder, Set.of(this.owner.getModContainer().getModId()));
   }

   public void createWorldRegistryObjects(RegistrySetBuilder entriesBuilder, Set<String> modIds) {
      this.createWorldRegistryObjects(entriesBuilder, modIds, "world");
   }

   public void createWorldRegistryObjects(RegistrySetBuilder entriesBuilder, @Nullable Set<String> modIds, String name) {
      DatapackBuiltinEntriesProvider registries = this.createProvider(
         output -> DatapackBuiltinEntriesProvider.forWorldLayer(output, name, this.getWorldLookupProvider(), entriesBuilder, modIds)
      );
      this.worldRegistriesWithModdedEntries = registries.getRegistryProvider();
   }

   public void createReloadableRegistryObjects(RegistrySetBuilder entriesBuilder) {
      this.createReloadableRegistryObjects(entriesBuilder, Set.of(this.owner.getModContainer().getModId()));
   }

   public void createReloadableRegistryObjects(RegistrySetBuilder entriesBuilder, Set<String> modIds) {
      this.createReloadableRegistryObjects(entriesBuilder, modIds, "reloadable");
   }

   public void createReloadableRegistryObjects(RegistrySetBuilder entriesBuilder, @Nullable Set<String> modIds, String name) {
      DatapackBuiltinEntriesProvider registries = this.createProvider(
         output -> DatapackBuiltinEntriesProvider.forReloadableLayer(
            output, name, this.getWorldLookupProvider(), this.getReloadableLookupProvider(), entriesBuilder, modIds
         )
      );
      this.reloadableRegistriesWithModdedEntries = registries.getRegistryProvider();
   }

   @FunctionalInterface
   public interface DataProviderFromOutput<T extends DataProvider> {
      T create(PackOutput var1);
   }

   @FunctionalInterface
   public interface DataProviderFromOutputLookup<T extends DataProvider> {
      T create(PackOutput var1, CompletableFuture<Provider> var2);
   }

   @FunctionalInterface
   public interface ItemTagsProvider {
      TagsProvider<Item> create(PackOutput var1, CompletableFuture<Provider> var2, CompletableFuture<TagLookup<Block>> var3);
   }
}
