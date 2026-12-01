package net.neoforged.neoforge.common.crafting;

import java.util.stream.Stream;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.Advancement.Builder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.Registry;
import net.minecraft.core.Holder.Reference;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.Recipe;
import net.neoforged.neoforge.common.conditions.ICondition;
import org.apache.commons.lang3.ArrayUtils;
import org.jetbrains.annotations.ApiStatus.Internal;
import org.jspecify.annotations.Nullable;

@Deprecated(
   forRemoval = true,
   since = "26.3"
)
@Internal
public class ConditionalRecipeOutput implements RecipeOutput {
   private final RecipeOutput inner;
   private final ICondition[] conditions;

   public ConditionalRecipeOutput(RecipeOutput inner, ICondition[] conditions) {
      this.inner = inner;
      this.conditions = conditions;
   }

   public Builder advancement() {
      return this.inner.advancement();
   }

   public void accept(ResourceKey<Recipe<?>> id, Recipe<?> recipe, @Nullable AdvancementHolder advancement, ICondition... conditions) {
      ICondition[] innerConditions;
      if (conditions.length == 0) {
         innerConditions = this.conditions;
      } else if (this.conditions.length == 0) {
         innerConditions = conditions;
      } else {
         innerConditions = (ICondition[])ArrayUtils.addAll(this.conditions, conditions);
      }

      this.inner.accept(id, recipe, advancement, innerConditions);
   }

   public <S> HolderGetter<S> lookup(ResourceKey<? extends Registry<? extends S>> key) {
      return this.inner.lookup(key);
   }

   @Deprecated
   public <S> Stream<Reference<S>> listContextElements(ResourceKey<? extends Registry<? extends S>> key) {
      return this.inner.listContextElements(key);
   }
}
