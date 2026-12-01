package net.neoforged.neoforge.common.data;

import net.neoforged.neoforge.common.conditions.ICondition;
import org.jspecify.annotations.Nullable;

public final class RecipeContextBuilder {
   @Nullable
   private String modId;
   private ICondition[] conditions = RecipeOutputWrapper.EMPTY;

   RecipeContextBuilder(@Nullable String parentModId) {
      this.modId = parentModId;
   }

   public RecipeContextBuilder forMod(@Nullable String modId) {
      this.modId = modId;
      return this;
   }

   public RecipeContextBuilder withConditions(ICondition... conditions) {
      this.conditions = conditions;
      return this;
   }

   RecipeOutputWrapper.Context build(ICondition[] parentConditions) {
      return new RecipeOutputWrapper.Context(this.modId, RecipeOutputWrapper.mergeConditions(parentConditions, this.conditions));
   }
}
