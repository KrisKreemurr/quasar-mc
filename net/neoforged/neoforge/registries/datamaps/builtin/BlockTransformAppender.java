package net.neoforged.neoforge.registries.datamaps.builtin;

import com.mojang.serialization.Codec;
import java.util.List;
import net.minecraft.core.component.BlockTransformer.BlockTransformData;

public record BlockTransformAppender(List<BlockTransformData> entries) {
   public static final Codec<BlockTransformAppender> CODEC = BlockTransformData.CODEC
      .listOf()
      .xmap(BlockTransformAppender::new, BlockTransformAppender::entries);
}
