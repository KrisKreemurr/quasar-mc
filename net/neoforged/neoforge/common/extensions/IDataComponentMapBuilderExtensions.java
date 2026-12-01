package net.neoforged.neoforge.common.extensions;

import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponentMap.Builder;
import org.jspecify.annotations.Nullable;

public interface IDataComponentMapBuilderExtensions extends DataComponentGetter {
   private Builder self() {
      return (Builder)this;
   }

   default <T> Builder set(Supplier<? extends DataComponentType<T>> componentType, @Nullable T value) {
      return this.self().set(componentType.get(), value);
   }
}
