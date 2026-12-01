package net.neoforged.neoforge.client.model.block;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import java.util.function.Function;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelDispatcher;
import net.minecraft.client.renderer.block.dispatch.SingleVariant.Unbaked;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.ExtraCodecs.LateBoundIdMapper;
import net.minecraft.util.random.Weighted;
import net.neoforged.fml.ModLoader;
import net.neoforged.neoforge.client.event.RegisterBlockStateModels;
import net.neoforged.neoforge.common.util.NeoForgeExtraCodecs;
import org.jetbrains.annotations.ApiStatus.Internal;

@Internal
public class BlockStateModelHooks {
   static final LateBoundIdMapper<Identifier, MapCodec<? extends CustomUnbakedBlockStateModel>> BLOCK_STATE_MODEL_IDS = new LateBoundIdMapper();
   static final LateBoundIdMapper<Identifier, MapCodec<? extends CustomBlockModelDefinition>> BLOCK_MODEL_DEFINITION_IDS = new LateBoundIdMapper();

   public static void init() {
      ModLoader.postEvent(new RegisterBlockStateModels(BLOCK_STATE_MODEL_IDS, BLOCK_MODEL_DEFINITION_IDS));
   }

   public static MapCodec<Either<CustomUnbakedBlockStateModel, Unbaked>> makeSingleModelCodec() {
      return NeoForgeExtraCodecs.dispatchMapOrElse(
         BLOCK_STATE_MODEL_IDS.codec(Identifier.CODEC), CustomUnbakedBlockStateModel::codec, c -> c, Unbaked.MAP_CODEC
      );
   }

   public static Codec<Weighted<Either<CustomUnbakedBlockStateModel, Unbaked>>> makeElementCodec() {
      MapCodec<Either<CustomUnbakedBlockStateModel, Unbaked>> singleModelCodec = makeSingleModelCodec();
      return RecordCodecBuilder.create(
         instance -> instance.group(
               singleModelCodec.forGetter(Weighted::value), ExtraCodecs.POSITIVE_INT.optionalFieldOf("weight", 1).forGetter(Weighted::weight)
            )
            .apply(instance, Weighted::new)
      );
   }

   public static Codec<BlockStateModelDispatcher> makeDefinitionCodec() {
      return NeoForgeExtraCodecs.dispatchMapOrElse(
            "neoforge:definition_type",
            BLOCK_MODEL_DEFINITION_IDS.codec(Identifier.CODEC),
            CustomBlockModelDefinition::codec,
            Function.identity(),
            BlockStateModelDispatcher.VANILLA_CODEC
         )
         .xmap(BlockStateModelHooks::packDefinition, BlockStateModelHooks::unpackDefinition)
         .codec();
   }

   private static BlockStateModelDispatcher packDefinition(Either<CustomBlockModelDefinition, BlockStateModelDispatcher> definition) {
      return (BlockStateModelDispatcher)definition.map(
         def -> new BlockStateModelDispatcher(Optional.empty(), Optional.empty(), Optional.of(def)), Function.identity()
      );
   }

   private static Either<CustomBlockModelDefinition, BlockStateModelDispatcher> unpackDefinition(BlockStateModelDispatcher definition) {
      return definition.customDefinition().isPresent()
         ? Either.left((CustomBlockModelDefinition)definition.customDefinition().get())
         : Either.right(definition);
   }

   private BlockStateModelHooks() {
   }
}
