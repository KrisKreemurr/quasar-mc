package net.minecraft.world.level.levelgen.structure.templatesystem;

import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jspecify.annotations.Nullable;

public interface StructureProcessor {
   @Deprecated
   @Nullable
   default StructureTemplate.StructureBlockInfo processBlock(
      LevelReader level,
      BlockPos targetPosition,
      BlockPos referencePos,
      BlockPos templateRelativePos,
      StructureTemplate.StructureBlockInfo processedBlockInfo,
      StructurePlaceSettings settings
   ) {
      return processedBlockInfo;
   }

   @Nullable
   default StructureTemplate.StructureBlockInfo process(
      LevelReader level,
      BlockPos targetPosition,
      BlockPos referencePos,
      StructureTemplate.StructureBlockInfo originalBlockInfo,
      StructureTemplate.StructureBlockInfo processedBlockInfo,
      StructurePlaceSettings settings,
      @Nullable StructureTemplate template
   ) {
      return this.processBlock(level, targetPosition, referencePos, originalBlockInfo.pos(), processedBlockInfo, settings);
   }

   @Nullable
   default StructureTemplate.StructureEntityInfo processEntity(
      LevelReader level,
      BlockPos seedPos,
      StructureTemplate.StructureEntityInfo originalEntityInfo,
      StructureTemplate.StructureEntityInfo processedEntityInfo,
      StructurePlaceSettings settings,
      StructureTemplate template
   ) {
      return processedEntityInfo;
   }

   MapCodec<? extends StructureProcessor> codec();

   default List<StructureTemplate.StructureBlockInfo> finalizeProcessing(
      ServerLevelAccessor level,
      BlockPos position,
      BlockPos referencePos,
      List<StructureTemplate.StructureBlockInfo> originalBlockInfoList,
      List<StructureTemplate.StructureBlockInfo> processedBlockInfoList,
      StructurePlaceSettings settings
   ) {
      return processedBlockInfoList;
   }

   default boolean evaluatesEntirePieceState() {
      return false;
   }
}
