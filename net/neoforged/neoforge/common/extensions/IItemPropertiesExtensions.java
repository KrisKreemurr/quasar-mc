package net.neoforged.neoforge.common.extensions;

import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.item.Item.Properties;

public interface IItemPropertiesExtensions {
   private Properties self() {
      return (Properties)this;
   }

   default <T> Properties component(Supplier<? extends DataComponentType<T>> componentType, T value) {
      return this.self().component(componentType.get(), value);
   }
}
