package net.neoforged.neoforge.common.extensions;

import java.util.function.UnaryOperator;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.Recipe;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.common.data.RecipeContextBuilder;
import net.neoforged.neoforge.common.data.RecipeOutputWrapper;
import net.neoforged.neoforge.common.data.ScopedRecipeOutput;
import org.jspecify.annotations.Nullable;

public interface IRecipeOutputExtension {
   private RecipeOutput self() {
      return (RecipeOutput)this;
   }

   void accept(ResourceKey<Recipe<?>> var1, Recipe<?> var2, @Nullable AdvancementHolder var3, ICondition... var4);

   default RecipeOutput withConditions(ICondition... conditions) {
      return RecipeOutputWrapper.singleUse(this.self(), builder -> builder.withConditions(conditions));
   }

   default ScopedRecipeOutput withContext(UnaryOperator<RecipeContextBuilder> builder) {
      return RecipeOutputWrapper.withContext(this.self(), builder);
   }
}
