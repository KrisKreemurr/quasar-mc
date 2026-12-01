package net.neoforged.neoforge.event;

import java.util.Map;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.RecipePropertySet;
import net.minecraft.world.item.crafting.RecipeManager.IngredientExtractor;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;
import org.jetbrains.annotations.ApiStatus.Internal;

public final class RegisterRecipePropertiesEvent extends Event implements IModBusEvent {
   private final Map<ResourceKey<RecipePropertySet>, IngredientExtractor> propertySets;

   @Internal
   public RegisterRecipePropertiesEvent(Map<ResourceKey<RecipePropertySet>, IngredientExtractor> propertySets) {
      this.propertySets = propertySets;
   }

   public void register(ResourceKey<RecipePropertySet> key, IngredientExtractor extractor) {
      if (this.propertySets.putIfAbsent(key, extractor) != null) {
         throw new IllegalArgumentException("Duplicate property set registration for key " + key.identifier());
      }
   }
}
