package net.neoforged.neoforge.client.extensions;

import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.util.TriState;

public interface BlockStateModelPartExtension {
   default TriState ambientOcclusion() {
      return this.self().useAmbientOcclusion() ? TriState.DEFAULT : TriState.FALSE;
   }

   private BlockStateModelPart self() {
      return (BlockStateModelPart)this;
   }
}
