package net.neoforged.neoforge.client.fluid;

import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.fluids.FluidStack;

public interface FluidTintSource extends BlockTintSource {
   int color(FluidState var1);

   default int colorInWorld(FluidState fluidState, BlockState blockState, BlockAndTintGetter level, BlockPos pos) {
      return this.color(fluidState);
   }

   default int colorAsStack(FluidStack stack) {
      return this.color(stack.getFluid().defaultFluidState());
   }

   default int color(BlockState state) {
      return this.color(state.getFluidState());
   }

   default int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
      return this.colorInWorld(state.getFluidState(), state, level, pos);
   }
}
