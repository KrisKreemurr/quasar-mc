package net.neoforged.neoforge.common.extensions;

import net.minecraft.core.TypedInstance;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.IWithData;
import org.jspecify.annotations.Nullable;

public interface TypedInstanceExtension<T> extends IWithData<T> {
   @Nullable
   @Override
   default <D> D getData(DataMapType<T, D> type) {
      return (D)this.self().typeHolder().getData(type);
   }

   private TypedInstance<T> self() {
      return (TypedInstance<T>)this;
   }
}
