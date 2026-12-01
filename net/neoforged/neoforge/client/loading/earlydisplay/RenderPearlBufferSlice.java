package net.neoforged.neoforge.client.loading.earlydisplay;

import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import net.neoforged.fml.earlydisplay.render.backend.ELSBufferSlice;

final class RenderPearlBufferSlice implements ELSBufferSlice {
   private final RenderPearlBuffer buffer;
   private final GpuBufferSlice b3dBufferSlice;

   RenderPearlBufferSlice(RenderPearlBuffer buffer, GpuBufferSlice b3dBufferSlice) {
      this.buffer = buffer;
      this.b3dBufferSlice = b3dBufferSlice;
   }

   public RenderPearlBuffer buffer() {
      return this.buffer;
   }

   public long offset() {
      return this.b3dBufferSlice.offset();
   }

   public long length() {
      return this.b3dBufferSlice.length();
   }

   GpuBufferSlice unwrap() {
      return this.b3dBufferSlice;
   }
}
