package net.neoforged.neoforge.registries;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.datafixers.util.Either;
import com.mojang.datafixers.util.Pair;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import java.io.Reader;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Map.Entry;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Consumer;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.Holder.Reference;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.PreparableReloadListener.PreparationBarrier;
import net.minecraft.server.packs.resources.PreparableReloadListener.SharedState;
import net.minecraft.tags.TagKey;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.conditions.WithConditions;
import net.neoforged.neoforge.registries.datamaps.AdvancedDataMapType;
import net.neoforged.neoforge.registries.datamaps.DataMapEntry;
import net.neoforged.neoforge.registries.datamaps.DataMapFile;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.DataMapValueMerger;
import net.neoforged.neoforge.registries.datamaps.DataMapValueRemover;
import net.neoforged.neoforge.registries.datamaps.DataMapsUpdatedEvent;
import net.neoforged.neoforge.resource.ContextAwareReloadListener;
import org.slf4j.Logger;

public class DataMapLoader extends ContextAwareReloadListener {
   private static final Logger LOGGER = LogUtils.getLogger();
   public static final String PATH = "data_maps";
   private Map<ResourceKey<? extends Registry<?>>, DataMapLoader.LoadResult<?>> results;

   public CompletableFuture<Void> reload(SharedState sharedState, Executor backgroundExecutor, PreparationBarrier preparationBarrier, Executor gameExecutor) {
      return this.load(sharedState.resourceManager(), backgroundExecutor, Profiler.get())
         .<Map>thenCompose(preparationBarrier::wait)
         .thenAcceptAsync(values -> this.results = (Map<ResourceKey<? extends Registry<?>>, DataMapLoader.LoadResult<?>>)values, gameExecutor);
   }

   public void apply(RegistryAccess registryAccess) {
      this.results.forEach((key, result) -> this.apply(registryAccess, (BaseMappedRegistry)registryAccess.lookupOrThrow(key), result));
      this.results = null;
   }

   private <T> void apply(RegistryAccess registryAccess, BaseMappedRegistry<T> registry, DataMapLoader.LoadResult<T> result) {
      registry.dataMaps.clear();
      result.results()
         .forEach(
            (key, entries) -> registry.dataMaps
               .put((DataMapType<T, ?>)key, this.buildDataMap(registry, (DataMapType<T, ?>)key, (List<DataMapFile<?, T>>)entries))
         );
      NeoForge.EVENT_BUS.post(new DataMapsUpdatedEvent(registryAccess, registry, DataMapsUpdatedEvent.UpdateCause.SERVER_RELOAD));
   }

   private <T, R> Map<ResourceKey<R>, T> buildDataMap(Registry<R> registry, DataMapType<R, T> attachment, List<DataMapFile<T, R>> entries) {
      record WithSource<T, R>(T attachment, Either<TagKey<R>, ResourceKey<R>> source) {
      }

      Map<ResourceKey<R>, WithSource<T, R>> result = new IdentityHashMap<>();
      DataMapValueMerger<R, T> merger = attachment instanceof AdvancedDataMapType<R, T, ?> adv ? adv.merger() : DataMapValueMerger.defaultMerger();
      entries.forEach(entry -> {
         if (entry.replace()) {
            result.clear();
         }

         entry.values().forEach((tKey, value) -> {
            if (!value.isEmpty()) {
               this.resolve(registry, (Either<TagKey<R>, ResourceKey<R>>)tKey, true, holder -> {
                  DataMapEntry<T> newValue = (DataMapEntry<T>)((WithConditions)value.get()).carrier();
                  ResourceKey<R> key = holder.key();
                  WithSource<T, R> oldValue = result.get(key);
                  if (oldValue != null && !newValue.replace()) {
                     result.put(key, new WithSource<>(merger.merge(registry, oldValue.source(), oldValue.attachment(), tKey, newValue.value()), tKey));
                  } else {
                     result.put(key, new WithSource<>(newValue.value(), tKey));
                  }
               });
            }
         });

         for (DataMapEntry.Removal<T, R> removal : entry.removals()) {
            if (removal.remover().isPresent()) {
               DataMapValueRemover<R, T> remover = removal.remover().orElseThrow();
               this.resolve(registry, removal.key(), false, holder -> {
                  ResourceKey<R> key = holder.key();
                  WithSource<T, R> oldValue = result.get(key);
                  if (oldValue != null) {
                     Optional<T> newValue = remover.remove(oldValue.attachment(), registry, oldValue.source(), (R)holder.value());
                     if (newValue.isEmpty()) {
                        result.remove(key);
                     } else {
                        result.put(key, new WithSource<>(newValue.get(), oldValue.source()));
                     }
                  }
               });
            } else {
               this.resolve(registry, removal.key(), false, holder -> result.remove(holder.key()));
            }
         }
      });
      Map<ResourceKey<R>, T> newMap = new IdentityHashMap<>();
      result.forEach((key, val) -> newMap.put((ResourceKey<R>)key, val.attachment()));
      return newMap;
   }

   private <R> void resolve(Registry<R> registry, Either<TagKey<R>, ResourceKey<R>> value, boolean required, Consumer<Holder<R>> consumer) {
      if (value.left().isPresent()) {
         registry.getTagOrEmpty((TagKey)value.left().orElseThrow()).forEach(consumer);
      } else {
         Optional<Reference<R>> object = registry.get((ResourceKey)value.right().orElseThrow());
         if (object.isPresent()) {
            consumer.accept((Holder<R>)object.get());
         } else if (required) {
            LOGGER.error(
               "Object with ID {} specified in data map for registry {} doesn't exist",
               ((ResourceKey)value.right().orElseThrow()).identifier(),
               registry.key().identifier()
            );
         }
      }
   }

   private CompletableFuture<Map<ResourceKey<? extends Registry<?>>, DataMapLoader.LoadResult<?>>> load(
      ResourceManager manager, Executor executor, ProfilerFiller profiler
   ) {
      return CompletableFuture.supplyAsync(() -> this.load(manager, profiler), executor);
   }

   private Map<ResourceKey<? extends Registry<?>>, DataMapLoader.LoadResult<?>> load(ResourceManager manager, ProfilerFiller profiler) {
      RegistryOps<JsonElement> ops = this.makeConditionalOps();
      Map<ResourceKey<? extends Registry<?>>, DataMapLoader.LoadResult<?>> values = new HashMap<>();
      this.getRegistryLookup()
         .listRegistries()
         .forEach(
            registryLookup -> {
               ResourceKey<? extends Registry<? extends Object>> registryKey = registryLookup.key();
               profiler.push("registry_data_maps/" + registryKey.identifier() + "/locating");
               FileToIdConverter fileToId = FileToIdConverter.json("data_maps/" + getFolderLocation(registryKey.identifier()));

               for (Entry<Identifier, List<Resource>> entry : fileToId.listMatchingResourceStacks(manager).entrySet()) {
                  Identifier key = entry.getKey();
                  Identifier attachmentId = fileToId.fileToId(key);
                  DataMapType attachment = RegistryManager.getDataMap(registryKey, attachmentId);
                  if (attachment == null) {
                     LOGGER.warn("Found data map file for non-existent data map type '{}' on registry '{}'.", attachmentId, registryKey.identifier());
                  } else {
                     profiler.popPush("registry_data_maps/" + registryKey.identifier() + "/" + attachmentId + "/loading");
                     values.computeIfAbsent(registryKey, k -> new DataMapLoader.LoadResult(new HashMap()))
                        .results
                        .put(attachment, readData(ops, attachment, registryKey, entry.getValue()));
                  }
               }

               profiler.pop();
            }
         );
      return values;
   }

   public static String getFolderLocation(Identifier registryId) {
      return (registryId.getNamespace().equals("minecraft") ? "" : registryId.getNamespace() + "/") + registryId.getPath();
   }

   private static <A, T> List<DataMapFile<A, T>> readData(
      RegistryOps<JsonElement> ops, DataMapType<T, A> attachmentType, ResourceKey<Registry<T>> registryKey, List<Resource> resources
   ) {
      Codec<DataMapFile<A, T>> codec = DataMapFile.codec(registryKey, attachmentType);
      List<DataMapFile<A, T>> entries = new LinkedList<>();
      boolean supportsTags = !(attachmentType instanceof AdvancedDataMapType<T, A, ?> adv && !adv.supportsTags());

      for (Resource resource : resources) {
         try (Reader reader = resource.openAsReader()) {
            JsonElement jsonelement = JsonParser.parseReader(reader);
            DataMapFile<A, T> file = (DataMapFile<A, T>)((Pair)codec.decode(ops, jsonelement).getOrThrow()).getFirst();
            if (!supportsTags) {
               file = checkTagUsage(attachmentType, file, resource);
            }

            entries.add(file);
         } catch (Exception var14) {
            LOGGER.error("Could not read data map of type {} for registry {}", new Object[]{attachmentType.id(), registryKey, var14});
         }
      }

      return entries;
   }

   private static <A, T> DataMapFile<A, T> checkTagUsage(DataMapType<T, A> type, DataMapFile<A, T> file, Resource resource) {
      for (Either<TagKey<T>, ResourceKey<T>> key : file.values().keySet()) {
         if (key.left().isPresent()) {
            Map<Either<TagKey<T>, ResourceKey<T>>, Optional<WithConditions<DataMapEntry<A>>>> values = new HashMap<>();
            StringBuilder tagList = new StringBuilder();

            for (Entry<Either<TagKey<T>, ResourceKey<T>>, Optional<WithConditions<DataMapEntry<A>>>> entry : file.values().entrySet()) {
               entry.getKey().ifLeft(tag -> tagList.append("\n\t- ").append(tag.location())).ifRight(var2x -> values.put(entry.getKey(), entry.getValue()));
            }

            LOGGER.error(
               "Found attachment to tags in {} datamap file from pack {} but this DataMapType does not support attaching values via tags. The values have been ignored: {}.{}",
               new Object[]{type.id(), resource.sourcePackId(), ((AdvancedDataMapType)type).getNoTagsReason(), tagList}
            );
            return new DataMapFile<>(file.replace(), values, file.removals());
         }
      }

      return file;
   }

   private record LoadResult<T>(Map<DataMapType<T, ?>, List<DataMapFile<?, T>>> results) {
   }
}
