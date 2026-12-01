package net.neoforged.neoforge.client.loading.earlydisplay;

import com.mojang.renderpearl.api.buffers.GpuBuffer;
import java.util.Set;
import net.neoforged.fml.earlydisplay.render.backend.ELSBuffer;
import net.neoforged.fml.earlydisplay.render.backend.ELSBuffer.Usage;

final class RenderPearlBuffer implements ELSBuffer {
   private final GpuBuffer b3dBuffer;
   private final Set<Usage> usage;
   private final int usageMask;
   private final RenderPearlBufferSlice defaultSlice;

   RenderPearlBuffer(GpuBuffer b3dBuffer, Set<Usage> usage, int usageMask) {
      this.b3dBuffer = b3dBuffer;
      this.usage = usage;
      this.usageMask = usageMask;
      this.defaultSlice = new RenderPearlBufferSlice(this, b3dBuffer.slice(0L, b3dBuffer.size()));
   }

   public Set<Usage> usage() {
      return this.usage;
   }

   public long size() {
      return this.b3dBuffer.size();
   }

   public RenderPearlBufferSlice slice() {
      return this.defaultSlice;
   }

   public RenderPearlBufferSlice slice(long offset, long length) {
      return new RenderPearlBufferSlice(this, this.b3dBuffer.slice(offset, length));
   }

   public void close() {
      this.b3dBuffer.close();
   }

   int getUsageMask() {
      return this.usageMask;
   }

   GpuBuffer unwrap() {
      return this.b3dBuffer;
   }
}
