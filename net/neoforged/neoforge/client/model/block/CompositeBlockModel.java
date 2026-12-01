package net.neoforged.neoforge.client.model.block;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ResolvableModel.Resolver;
import net.minecraft.client.resources.model.geometry.BakedQuad.MaterialFlags;
import net.minecraft.client.resources.model.sprite.Material.Baked;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.DynamicBlockStateModel;
import org.jspecify.annotations.Nullable;

public class CompositeBlockModel implements DynamicBlockStateModel {
   private final List<BlockStateModel> models;
   private final Baked particleMaterial;
   @MaterialFlags
   private final int materialFlags;

   public CompositeBlockModel(List<BlockStateModel> models) {
      this.models = models;
      this.particleMaterial = models.getFirst().particleMaterial();
      int flags = 0;

      for (BlockStateModel model : models) {
         flags |= model.materialFlags();
      }

      this.materialFlags = flags;
   }

   @Nullable
   public Object createGeometryKey(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random) {
      long seed = random.nextLong();
      if (this.models.size() == 1) {
         random.setSeed(seed);
         return this.models.getFirst().createGeometryKey(level, pos, state, random);
      } else {
         List<Object> subKeys = new ArrayList<>(this.models.size());

         for (BlockStateModel model : this.models) {
            random.setSeed(seed);
            Object subKey = model.createGeometryKey(level, pos, state, random);
            if (subKey == null) {
               return null;
            }

            subKeys.add(subKey);
         }

         return new CompositeBlockModel.GeometryKey(subKeys, this);
      }
   }

   @Override
   public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, List<BlockStateModelPart> parts) {
      long seed = random.nextLong();

      for (BlockStateModel model : this.models) {
         random.setSeed(seed);
         model.collectParts(level, pos, state, random, parts);
      }
   }

   public Baked particleMaterial() {
      return this.particleMaterial;
   }

   public Baked particleMaterial(BlockAndTintGetter level, BlockPos pos, BlockState state) {
      return this.models.getFirst().particleMaterial(level, pos, state);
   }

   @MaterialFlags
   public int materialFlags() {
      return this.materialFlags;
   }

   @MaterialFlags
   public int materialFlags(BlockAndTintGetter level, BlockPos pos, BlockState state) {
      int flags = 0;

      for (BlockStateModel model : this.models) {
         flags |= model.materialFlags(level, pos, state);
      }

      return flags;
   }

   private record GeometryKey(List<Object> subKeys, CompositeBlockModel composite) {
   }

   public record Unbaked(List<net.minecraft.client.renderer.block.dispatch.BlockStateModel.Unbaked> models) implements CustomUnbakedBlockStateModel {
      public static final MapCodec<CompositeBlockModel.Unbaked> MAP_CODEC = RecordCodecBuilder.mapCodec(
         instance -> instance.group(
               net.minecraft.client.renderer.block.dispatch.BlockStateModel.Unbaked.CODEC
                  .listOf(1, Integer.MAX_VALUE)
                  .fieldOf("models")
                  .forGetter(CompositeBlockModel.Unbaked::models)
            )
            .apply(instance, CompositeBlockModel.Unbaked::new)
      );

      public Unbaked(List<net.minecraft.client.renderer.block.dispatch.BlockStateModel.Unbaked> models) {
         if (models.isEmpty()) {
            throw new IllegalArgumentException("Composite model requires at least one submodel");
         } else {
            this.models = models;
         }
      }

      public BlockStateModel bake(ModelBaker baker) {
         return new CompositeBlockModel(this.models.stream().map(m -> m.bake(baker)).toList());
      }

      public void resolveDependencies(Resolver resolver) {
         for (net.minecraft.client.renderer.block.dispatch.BlockStateModel.Unbaked model : this.models) {
            model.resolveDependencies(resolver);
         }
      }

      @Override
      public MapCodec<? extends CustomUnbakedBlockStateModel> codec() {
         return MAP_CODEC;
      }
   }
}
