package net.neoforged.neoforge.client.model;

import java.util.List;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public interface DynamicBlockStateModel extends BlockStateModel {
   @Deprecated
   default void collectParts(RandomSource random, List<BlockStateModelPart> parts) {
      this.collectParts(BlockAndTintGetter.EMPTY, BlockPos.ZERO, Blocks.AIR.defaultBlockState(), random, parts);
   }

   void collectParts(BlockAndTintGetter var1, BlockPos var2, BlockState var3, RandomSource var4, List<BlockStateModelPart> var5);
}
