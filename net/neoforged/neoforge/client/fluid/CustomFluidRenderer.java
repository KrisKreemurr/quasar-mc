package net.neoforged.neoforge.client.fluid;

import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.FluidRenderer;
import net.minecraft.client.renderer.block.FluidRenderer.Output;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

public interface CustomFluidRenderer {
   boolean renderFluid(FluidRenderer var1, FluidState var2, BlockAndTintGetter var3, BlockPos var4, Output var5, BlockState var6);
}
