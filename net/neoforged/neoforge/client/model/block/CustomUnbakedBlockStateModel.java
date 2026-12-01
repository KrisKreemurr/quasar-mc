package net.neoforged.neoforge.client.model.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel.Unbaked;

public interface CustomUnbakedBlockStateModel extends Unbaked {
   MapCodec<? extends CustomUnbakedBlockStateModel> codec();
}
