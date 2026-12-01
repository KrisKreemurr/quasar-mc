package net.neoforged.neoforge.common.extensions;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import org.jspecify.annotations.Nullable;

public interface IBaseRailBlockExtension {
   boolean isFlexibleRail(BlockState var1, BlockGetter var2, BlockPos var3);

   default boolean canMakeSlopes(BlockState state, BlockGetter level, BlockPos pos) {
      return true;
   }

   RailShape getRailDirection(BlockState var1, BlockGetter var2, BlockPos var3, @Nullable AbstractMinecart var4);

   default boolean isValidRailShape(RailShape shape) {
      return true;
   }
}
