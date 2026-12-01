package net.neoforged.neoforge.transfer.resource;

import java.util.function.Predicate;
import net.minecraft.core.Holder;
import net.minecraft.core.TypedInstance;
import org.jetbrains.annotations.ApiStatus.NonExtendable;

public interface RegisteredResource<T> extends Resource, TypedInstance<T> {
   T value();

   @NonExtendable
   default boolean is(Predicate<Holder<T>> predicate) {
      return predicate.test(this.typeHolder());
   }
}
