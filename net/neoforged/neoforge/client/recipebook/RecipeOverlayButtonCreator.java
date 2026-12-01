package net.neoforged.neoforge.client.recipebook;

import net.minecraft.client.gui.screens.recipebook.OverlayRecipeComponent;
import net.minecraft.client.gui.screens.recipebook.OverlayRecipeComponent.OverlayRecipeButton;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.RecipeDisplayId;

@FunctionalInterface
public interface RecipeOverlayButtonCreator {
   OverlayRecipeButton create(OverlayRecipeComponent var1, int var2, int var3, RecipeDisplayId var4, RecipeDisplay var5, ContextMap var6, boolean var7);
}
