package net.neoforged.neoforge.common.extensions;

import net.minecraft.core.Holder.Reference;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.neoforged.neoforge.common.conditions.ICondition;

public interface BootstrapContextExtension<T> {
   default Reference<T> register(ResourceKey<T> key, T value, ICondition... conditions) {
      return this.self().register(key, value);
   }

   private BootstrapContext<T> self() {
      return (BootstrapContext<T>)this;
   }
}
