package net.neoforged.neoforge.client.model;

import java.util.List;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.geometry.BakedQuad.MaterialFlags;
import net.minecraft.client.resources.model.sprite.Material.Baked;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

public abstract class DelegateBlockStateModel implements BlockStateModel {
   protected final BlockStateModel delegate;

   protected DelegateBlockStateModel(BlockStateModel delegate) {
      this.delegate = delegate;
   }

   @Deprecated
   public void collectParts(RandomSource random, List<BlockStateModelPart> parts) {
      this.delegate.collectParts(random, parts);
   }

   public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, List<BlockStateModelPart> parts) {
      this.delegate.collectParts(level, pos, state, random, parts);
   }

   @Deprecated
   public Baked particleMaterial() {
      return this.delegate.particleMaterial();
   }

   public Baked particleMaterial(BlockAndTintGetter level, BlockPos pos, BlockState state) {
      return this.delegate.particleMaterial(level, pos, state);
   }

   @Deprecated
   @MaterialFlags
   public int materialFlags() {
      return this.delegate.materialFlags();
   }

   @MaterialFlags
   public int materialFlags(BlockAndTintGetter level, BlockPos pos, BlockState state) {
      return this.delegate.materialFlags(level, pos, state);
   }
}
