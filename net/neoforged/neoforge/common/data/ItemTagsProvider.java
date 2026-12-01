package net.neoforged.neoforge.common.data;

import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.TagsProvider;
import net.minecraft.world.item.Item;

public abstract class ItemTagsProvider extends TagsProvider<Item> {
   public ItemTagsProvider(PackOutput output, CompletableFuture<Provider> lookupProvider, String modId) {
      super(output, Registries.ITEM, lookupProvider, modId);
   }
}
