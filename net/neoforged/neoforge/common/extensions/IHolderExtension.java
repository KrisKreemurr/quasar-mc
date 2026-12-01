package net.neoforged.neoforge.common.extensions;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup.RegistryLookup;
import net.minecraft.resources.ResourceKey;
import net.neoforged.neoforge.registries.datamaps.IWithData;
import org.jspecify.annotations.Nullable;

public interface IHolderExtension<T> extends IWithData<T> {
   default Holder<T> getDelegate() {
      return (Holder<T>)this;
   }

   @Nullable
   default RegistryLookup<T> unwrapLookup() {
      return null;
   }

   @Deprecated(
      forRemoval = true,
      since = "26.3"
   )
   @Nullable
   default ResourceKey<T> getKey() {
      return (ResourceKey<T>)((Holder)this).unwrapKey().orElse(null);
   }

   default ResourceKey<T> key() {
      return (ResourceKey<T>)((Holder)this).unwrapKey().orElseThrow();
   }

   @Nullable
   default ResourceKey<T> keyOrNull() {
      return (ResourceKey<T>)((Holder)this).unwrapKey().orElse(null);
   }
}
