package net.neoforged.neoforge.client.extensions;

import net.minecraft.client.resources.model.ResolvableModel;
import net.minecraft.client.resources.model.ResolvableModel.Resolver;
import net.minecraft.util.context.ContextMap.Builder;
import org.jetbrains.annotations.ApiStatus.OverrideOnly;

public interface UnbakedModelExtension extends ResolvableModel {
   @OverrideOnly
   default void fillAdditionalProperties(Builder propertiesBuilder) {
   }

   default void resolveDependencies(Resolver resolver) {
   }
}
