package net.neoforged.neoforge.common.world;

import java.util.List;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;
import net.minecraft.world.level.levelgen.structure.pools.JigsawJunction;

public interface PieceBeardifierModifier {
   BoundingBox getBeardifierBox();

   TerrainAdjustment getTerrainAdjustment();

   @Deprecated(
      forRemoval = true,
      since = "26.3"
   )
   int getGroundLevelDelta();

   default int getBeardifierGroundLevelDelta() {
      return this.getGroundLevelDelta();
   }

   default List<JigsawJunction> getBeardifierJunctions() {
      return this instanceof PoolElementStructurePiece poolPiece ? poolPiece.getJunctions() : List.of();
   }
}
