package net.neoforged.neoforge.client.loading.earlydisplay;

import java.util.Set;
import net.neoforged.fml.earlydisplay.render.backend.ELSBuffer.Usage;

final class RenderPearlConst {
   @com.mojang.renderpearl.api.buffers.GpuBuffer.Usage
   static int elsUsageToB3D(Set<Usage> usage) {
      int mask = 0;

      for (Usage entry : usage) {
         mask |= switch (entry) {
            case COPY_DST -> 8;
            case COPY_SRC -> 16;
            case VERTEX -> 32;
            case INDEX -> 64;
            case UNIFORM -> 128;
            default -> throw new MatchException(null, null);
         };
      }

      return mask;
   }

   private RenderPearlConst() {
   }
}
