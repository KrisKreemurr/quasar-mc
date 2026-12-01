package net.neoforged.neoforge.client.extensions;

import net.minecraft.client.renderer.block.dispatch.BlockModelRotation;
import net.minecraft.client.renderer.block.dispatch.ModelState;
import net.minecraft.client.renderer.block.dispatch.BlockModelRotation.WithUvLock;

public interface ModelStateExtension {
   private ModelState self() {
      return (ModelState)this;
   }

   default boolean mayApplyArbitraryRotation() {
      ModelState self = this.self();
      return !(self instanceof BlockModelRotation) && !(self instanceof WithUvLock);
   }
}
