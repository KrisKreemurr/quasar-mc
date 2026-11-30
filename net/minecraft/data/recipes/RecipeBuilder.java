package net.minecraft.data.recipes;

import java.util.Objects;
import net.minecraft.advancements.triggers.Criterion;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.neoforged.neoforge.common.data.RecipeOutputWrapper;
import org.jspecify.annotations.Nullable;

public interface RecipeBuilder {
   Identifier ROOT_RECIPE_ADVANCEMENT = Identifier.withDefaultNamespace("recipes/root");

   RecipeBuilder unlockedBy(String var1, Criterion<?> var2);

   RecipeBuilder group(@Nullable String var1);

   @Nullable
   ResourceKey<Recipe<?>> defaultId();

   void save(RecipeOutput var1, ResourceKey<Recipe<?>> var2);

   default void save(RecipeOutput output) {
      ResourceKey<Recipe<?>> defaultKey = this.defaultId();
      if (defaultKey == null) {
         throw new IllegalStateException("Recipe has no name to derive an id from - save it with an explicit id");
      } else {
         defaultKey = RecipeOutputWrapper.modifyKey(output, defaultKey);
         this.save(output, defaultKey);
      }
   }

   default void save(RecipeOutput output, String id) {
      ResourceKey<Recipe<?>> defaultKey = this.defaultId();
      ResourceKey<Recipe<?>> overriddenKey = RecipeOutputWrapper.modifyKey(output, ResourceKey.create(Registries.RECIPE, Identifier.parse(id)));
      if (overriddenKey == defaultKey) {
         throw new IllegalStateException("Recipe " + id + " should remove its 'save' argument as it is equal to default one");
      } else {
         this.save(output, overriddenKey);
      }
   }

   static CraftingBookCategory determineCraftingBookCategory(RecipeCategory category) {
      return switch (category) {
         case BUILDING_BLOCKS -> CraftingBookCategory.BUILDING;
         case TOOLS, COMBAT -> CraftingBookCategory.EQUIPMENT;
         case REDSTONE -> CraftingBookCategory.REDSTONE;
         default -> CraftingBookCategory.MISC;
      };
   }

   static Recipe.CommonInfo createCraftingCommonInfo(boolean showNotification) {
      return new Recipe.CommonInfo(showNotification);
   }

   static CraftingRecipe.CraftingBookInfo createCraftingBookInfo(RecipeCategory category, @Nullable String group) {
      return new CraftingRecipe.CraftingBookInfo(determineCraftingBookCategory(category), Objects.requireNonNullElse(group, ""));
   }

   static ResourceKey<Recipe<?>> getDefaultRecipeId(ItemInstance result) {
      return ResourceKey.create(Registries.RECIPE, result.typeHolder().unwrapKey().orElseThrow().identifier());
   }
}
