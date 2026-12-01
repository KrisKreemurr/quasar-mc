package net.neoforged.neoforge.common.data.internal;

import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.PotionTagsProvider;
import net.neoforged.neoforge.common.Tags;

public final class NeoForgePotionTagsProvider extends PotionTagsProvider {
   public NeoForgePotionTagsProvider(PackOutput output, CompletableFuture<Provider> lookupProvider) {
      super(output, lookupProvider);
   }

   public void addTags(Provider lookupProvider) {
      this.tag(Tags.Potions.HIDDEN_FROM_RECIPE_VIEWERS);
   }
}
