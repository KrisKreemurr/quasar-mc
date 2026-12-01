package net.neoforged.neoforge.registries.datamaps.builtin;

import com.mojang.datafixers.util.Either;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Map.Entry;
import java.util.function.Function;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.component.BlockTransformer;
import net.minecraft.core.component.BlockTransformer.BlockTransformData;
import net.minecraft.core.component.BlockTransformer.DropStrategy;
import net.minecraft.core.component.BlockTransformer.TransformParticle;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.component.BlockTransformers;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate;
import net.minecraft.world.level.levelgen.feature.stateproviders.CopyPropertiesProvider;
import net.minecraft.world.level.levelgen.feature.stateproviders.RuleBasedStateProvider;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.neoforge.registries.datamaps.DataMapValueRemover;

public record Transformable(Map<ResourceKey<BlockTransformer>, BlockTransformData> transformers) {
   private static final Codec<ResourceKey<BlockTransformer>> KEY_CODEC = ResourceKey.codec(Registries.BLOCK_TRANSFORMER);
   public static final Codec<Transformable> CODEC = Codec.mapEither(
         Codec.mapPair(KEY_CODEC.fieldOf("transformer"), BlockTransformData.CODEC.fieldOf("transform_data")),
         Codec.unboundedMap(KEY_CODEC, BlockTransformData.CODEC).fieldOf("transformers")
      )
      .xmap(Transformable::unpack, Transformable::pack)
      .codec();

   public Transformable(ResourceKey<BlockTransformer> transformer, BlockTransformData transformData) {
      this(Map.of(transformer, transformData));
   }

   public static Transformable stripping(Block original, Block stripped) {
      RuleBasedStateProvider provider = RuleBasedStateProvider.builder()
         .ifTrueThenProvide(BlockPredicate.matchesBlocks(new Block[]{original}), new CopyPropertiesProvider(stripped))
         .build();
      return axe(BlockTransformData.builder(provider).sound(SoundEvents.AXE_STRIP).build());
   }

   public static Transformable scraping(Block original, Block scraped) {
      RuleBasedStateProvider provider = RuleBasedStateProvider.builder()
         .ifTrueThenProvide(BlockPredicate.matchesBlocks(new Block[]{original}), new CopyPropertiesProvider(scraped))
         .build();
      return axe(BlockTransformData.builder(provider).sound(SoundEvents.AXE_SCRAPE).particle(TransformParticle.SCRAPE).build());
   }

   public static Transformable waxOff(Block original, Block unwaxed) {
      RuleBasedStateProvider provider = RuleBasedStateProvider.builder()
         .ifTrueThenProvide(BlockPredicate.matchesBlocks(new Block[]{original}), new CopyPropertiesProvider(unwaxed))
         .build();
      return axe(BlockTransformData.builder(provider).sound(SoundEvents.AXE_WAX_OFF).particle(TransformParticle.WAX_OFF).build());
   }

   public static Transformable axe(BlockTransformData transformData) {
      return new Transformable(BlockTransformers.AXE, transformData);
   }

   public static Transformable flattening(Block original, Block flattened) {
      BlockPredicate predicate = BlockPredicate.allOf(
         BlockPredicate.matchesBlocks(new Block[]{original}), BlockPredicate.matchesTag(Direction.UP, BlockTags.AIR)
      );
      return shovel(BlockTransformData.builder(predicate, flattened).sound(SoundEvents.SHOVEL_FLATTEN).disallowedFaces(List.of(Direction.DOWN)).build());
   }

   public static Transformable shovel(BlockTransformData transformData) {
      return new Transformable(BlockTransformers.SHOVEL, transformData);
   }

   public static Transformable tilling(Block original, Block tilled) {
      BlockPredicate predicate = BlockPredicate.allOf(
         BlockPredicate.matchesBlocks(new Block[]{original}), BlockPredicate.matchesTag(Direction.UP, BlockTags.AIR)
      );
      return hoe(BlockTransformData.builder(predicate, tilled).sound(SoundEvents.HOE_TILL).build());
   }

   public static Transformable tilling(Block original, Block tilled, ResourceKey<LootTable> loot) {
      return hoe(
         BlockTransformData.builder(BlockPredicate.matchesBlocks(new Block[]{original}), tilled)
            .sound(SoundEvents.HOE_TILL)
            .loot(loot)
            .dropStrategy(DropStrategy.CLICKED_FACE)
            .build()
      );
   }

   public static Transformable hoe(BlockTransformData transformData) {
      return new Transformable(BlockTransformers.HOE, transformData);
   }

   private static Transformable unpack(
      Either<Pair<ResourceKey<BlockTransformer>, BlockTransformData>, Map<ResourceKey<BlockTransformer>, BlockTransformData>> either
   ) {
      return new Transformable(
         (Map<ResourceKey<BlockTransformer>, BlockTransformData>)either.map(
            pair -> Map.of((ResourceKey)pair.getFirst(), (BlockTransformData)pair.getSecond()), Function.identity()
         )
      );
   }

   private static Either<Pair<ResourceKey<BlockTransformer>, BlockTransformData>, Map<ResourceKey<BlockTransformer>, BlockTransformData>> pack(
      Transformable transformable
   ) {
      Map<ResourceKey<BlockTransformer>, BlockTransformData> map = transformable.transformers;
      if (map.size() == 1) {
         Entry<ResourceKey<BlockTransformer>, BlockTransformData> entry = map.entrySet().iterator().next();
         return Either.left(Pair.of(entry.getKey(), entry.getValue()));
      } else {
         return Either.right(map);
      }
   }

   public record Remover(ResourceKey<BlockTransformer> toRemove) implements DataMapValueRemover<Block, Transformable> {
      public static final Codec<Transformable.Remover> CODEC = Transformable.KEY_CODEC.xmap(Transformable.Remover::new, Transformable.Remover::toRemove);

      public Optional<Transformable> remove(Transformable value, Registry<Block> registry, Either<TagKey<Block>, ResourceKey<Block>> source, Block object) {
         if (!value.transformers.containsKey(this.toRemove)) {
            return Optional.of(value);
         } else {
            Map<ResourceKey<BlockTransformer>, BlockTransformData> entries = new HashMap<>(value.transformers);
            entries.remove(this.toRemove);
            return entries.isEmpty() ? Optional.empty() : Optional.of(new Transformable(entries));
         }
      }
   }
}
