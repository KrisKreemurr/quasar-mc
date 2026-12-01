package net.neoforged.neoforge.common.util;

import java.util.Set;
import net.minecraft.core.BlockPos;

public sealed interface BlockRelocability permits BlockRelocability.No, BlockRelocability.Yes, BlockRelocability.Multiblock {
   boolean isRelocatable(Set<BlockPos> var1);

   public record Multiblock(Set<BlockPos> requiredPositions) implements BlockRelocability {
      public Multiblock(Set<BlockPos> requiredPositions) {
         if (requiredPositions.isEmpty()) {
            throw new IllegalArgumentException("requiredPositions cannot be empty");
         } else {
            this.requiredPositions = requiredPositions;
         }
      }

      @Override
      public boolean isRelocatable(Set<BlockPos> relocatingPositions) {
         return relocatingPositions.containsAll(this.requiredPositions);
      }
   }

   public static enum No implements BlockRelocability {
      INSTANCE;

      @Override
      public boolean isRelocatable(Set<BlockPos> relocatingPositions) {
         return false;
      }
   }

   public static enum Yes implements BlockRelocability {
      INSTANCE;

      @Override
      public boolean isRelocatable(Set<BlockPos> relocatingPositions) {
         return true;
      }
   }
}
