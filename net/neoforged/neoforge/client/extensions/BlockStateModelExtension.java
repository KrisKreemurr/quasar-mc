package net.neoforged.neoforge.client.extensions;

import java.util.List;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.geometry.BakedQuad.MaterialFlags;
import net.minecraft.client.resources.model.sprite.Material.Baked;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.ApiStatus.NonExtendable;
import org.jspecify.annotations.Nullable;

public interface BlockStateModelExtension {
   private BlockStateModel self() {
      return (BlockStateModel)this;
   }

   @Nullable
   default Object createGeometryKey(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random) {
      return null;
   }

   default void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, List<BlockStateModelPart> parts) {
      this.self().collectParts(random, parts);
   }

   default Baked particleMaterial(BlockAndTintGetter level, BlockPos pos, BlockState state) {
      return this.self().particleMaterial();
   }

   @MaterialFlags
   default int materialFlags(BlockAndTintGetter level, BlockPos pos, BlockState state) {
      return this.self().materialFlags();
   }

   @NonExtendable
   default boolean hasMaterialFlag(BlockAndTintGetter level, BlockPos pos, BlockState state, @MaterialFlags int flag) {
      return (this.self().materialFlags(level, pos, state) & flag) != 0;
   }
}
