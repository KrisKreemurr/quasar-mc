package net.neoforged.neoforge.common;

import com.google.common.collect.Iterables;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.core.component.BlockTransformer;
import net.minecraft.core.component.BlockTransformer.BlockTransformData;
import net.minecraft.core.component.BlockTransformer.TransformParticle;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.component.BlockTransformers;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.registries.datamaps.DataMapsUpdatedEvent;
import net.neoforged.neoforge.registries.datamaps.builtin.BlockTransformAppender;
import net.neoforged.neoforge.registries.datamaps.builtin.NeoForgeDataMaps;
import net.neoforged.neoforge.registries.datamaps.builtin.Oxidizable;
import net.neoforged.neoforge.registries.datamaps.builtin.Transformable;
import net.neoforged.neoforge.registries.datamaps.builtin.Waxable;
import org.jetbrains.annotations.ApiStatus.Internal;
import org.jspecify.annotations.Nullable;

public class DataMapHooks {
   private static final Map<Block, Block> INVERSE_OXIDIZABLES_DATAMAP_INTERNAL = new HashMap<>();
   private static final Map<Block, Block> INVERSE_WAXABLES_DATAMAP_INTERNAL = new HashMap<>();
   public static final Map<Block, Block> INVERSE_OXIDIZABLES_DATAMAP = Collections.unmodifiableMap(INVERSE_OXIDIZABLES_DATAMAP_INTERNAL);
   public static final Map<Block, Block> INVERSE_WAXABLES_DATAMAP = Collections.unmodifiableMap(INVERSE_WAXABLES_DATAMAP_INTERNAL);
   private static final Map<ResourceKey<BlockTransformer>, List<BlockTransformData>> DATAMAP_BLOCK_TRANSFORMERS = new IdentityHashMap<>();

   @Nullable
   public static Block getNextOxidizedStage(Block block) {
      Oxidizable oxidizable = (Oxidizable)block.builtInRegistryHolder().getData(NeoForgeDataMaps.OXIDIZABLES);
      return oxidizable != null ? oxidizable.nextOxidationStage() : null;
   }

   @Nullable
   public static Block getPreviousOxidizedStage(Block block) {
      return INVERSE_OXIDIZABLES_DATAMAP.get(block);
   }

   @Nullable
   public static Block getBlockWaxed(Block block) {
      Waxable waxable = (Waxable)block.builtInRegistryHolder().getData(NeoForgeDataMaps.WAXABLES);
      return waxable != null ? waxable.waxed() : null;
   }

   @Nullable
   public static Block getBlockUnwaxed(Block block) {
      return INVERSE_WAXABLES_DATAMAP.get(block);
   }

   public static Iterable<BlockTransformData> getAllTransformers(Holder<BlockTransformer> component) {
      return appendDatamapTransformers(component, ((BlockTransformer)component.value()).transforms());
   }

   @Internal
   public static Iterable<BlockTransformData> appendDatamapTransformers(
      @Nullable Holder<BlockTransformer> component, Iterable<BlockTransformData> toolTransformers
   ) {
      List<BlockTransformData> transformerDatamapTransformers = List.of();
      List<BlockTransformData> blockDatamapTransformers = List.of();
      if (component != null) {
         BlockTransformAppender transformAppender = (BlockTransformAppender)component.getData(NeoForgeDataMaps.BLOCK_TRANSFORM_APPENDERS);
         if (transformAppender != null) {
            transformerDatamapTransformers = transformAppender.entries();
         }

         ResourceKey<BlockTransformer> key = component.keyOrNull();
         if (key != null) {
            blockDatamapTransformers = DATAMAP_BLOCK_TRANSFORMERS.getOrDefault(key, blockDatamapTransformers);
         }
      }

      return transformerDatamapTransformers.isEmpty() && blockDatamapTransformers.isEmpty()
         ? toolTransformers
         : Iterables.concat(toolTransformers, transformerDatamapTransformers, blockDatamapTransformers);
   }

   @SubscribeEvent
   static void onDataMapsUpdated(DataMapsUpdatedEvent event) {
      event.ifRegistry(
         Registries.BLOCK,
         registry -> {
            INVERSE_OXIDIZABLES_DATAMAP_INTERNAL.clear();
            INVERSE_WAXABLES_DATAMAP_INTERNAL.clear();
            DATAMAP_BLOCK_TRANSFORMERS.clear();
            registry.getDataMap(NeoForgeDataMaps.OXIDIZABLES)
               .forEach(
                  (resourceKey, oxidizable) -> {
                     Block block = (Block)BuiltInRegistries.BLOCK.getValueOrThrow(resourceKey);
                     INVERSE_OXIDIZABLES_DATAMAP_INTERNAL.put(oxidizable.nextOxidationStage(), block);
                     Iterator i$ = block.getStateDefinition().getPossibleStates().iterator();

                     while (i$.hasNext()) {
                        BlockState state = (BlockState)i$.next();
                        state.initCache();
                     }

                     if (oxidizable.generateBlockTransform()) {
                        BlockPredicate predicate = BlockPredicate.matchesBlocks(new Block[]{oxidizable.nextOxidationStage()});
                        BlockTransformData transformer = BlockTransformData.builder(predicate, block)
                           .sound(SoundEvents.AXE_SCRAPE)
                           .particle(TransformParticle.SCRAPE)
                           .build();
                        addTransformer(BlockTransformers.AXE, transformer);
                     }
                  }
               );
            registry.getDataMap(NeoForgeDataMaps.WAXABLES)
               .forEach(
                  (resourceKey, waxable) -> {
                     Block block = (Block)BuiltInRegistries.BLOCK.getValueOrThrow(resourceKey);
                     INVERSE_WAXABLES_DATAMAP_INTERNAL.put(waxable.waxed(), block);
                     if (waxable.generateBlockTransform()) {
                        BlockPredicate predicate = BlockPredicate.matchesBlocks(new Block[]{waxable.waxed()});
                        BlockTransformData transformer = BlockTransformData.builder(predicate, block)
                           .sound(SoundEvents.AXE_WAX_OFF)
                           .particle(TransformParticle.WAX_OFF)
                           .build();
                        addTransformer(BlockTransformers.AXE, transformer);
                     }
                  }
               );

            for (Transformable transformable : registry.getDataMap(NeoForgeDataMaps.TRANSFORMABLES).values()) {
               transformable.transformers().forEach(DataMapHooks::addTransformer);
            }
         }
      );
   }

   private static void addTransformer(ResourceKey<BlockTransformer> target, BlockTransformData transformer) {
      DATAMAP_BLOCK_TRANSFORMERS.computeIfAbsent(target, var0x -> new ArrayList<>()).add(transformer);
   }
}
