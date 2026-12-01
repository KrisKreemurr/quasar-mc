package net.neoforged.neoforge.client.recipebook;

import java.util.stream.Stream;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.TypedInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.display.DisplayContentsFactory;
import net.minecraft.world.item.crafting.display.SlotDisplay;

@FunctionalInterface
public interface RecipeDisplayResultIdExtractor {
   Stream<Identifier> extract(SlotDisplay var1, RegistryAccess var2, Registry<Item> var3, ContextMap var4);

   static <TYPE> RecipeDisplayResultIdExtractor forRegisteredType(
      DisplayContentsFactory<? extends TypedInstance<TYPE>> contentsFactory, ResourceKey<? extends Registry<TYPE>> registryName
   ) {
      return (result, registryAccess, var4, recipeContext) -> {
         Registry<TYPE> registry = registryAccess.lookupOrThrow(registryName);
         return result.resolve(recipeContext, contentsFactory).map(stack -> registry.getKey(stack.typeHolder().value()));
      };
   }
}
