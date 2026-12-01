package net.neoforged.neoforge.client.extensions;

import net.minecraft.client.resources.model.ResolvedModel;
import net.minecraft.util.context.ContextMap;
import net.minecraft.util.context.ContextMap.Builder;
import org.jspecify.annotations.Nullable;

public interface ResolvedModelExtension {
   private ResolvedModel self() {
      return (ResolvedModel)this;
   }

   static ContextMap findTopAdditionalProperties(ResolvedModel topModel) {
      Builder builder = ContextMap.builder();
      fillAdditionalProperties(topModel, builder);
      return builder.build();
   }

   private static void fillAdditionalProperties(@Nullable ResolvedModel model, Builder propertiesBuilder) {
      if (model != null) {
         fillAdditionalProperties(model.parent(), propertiesBuilder);
         model.wrapped().fillAdditionalProperties(propertiesBuilder);
      }
   }

   default ContextMap getTopAdditionalProperties() {
      return findTopAdditionalProperties(this.self());
   }
}
