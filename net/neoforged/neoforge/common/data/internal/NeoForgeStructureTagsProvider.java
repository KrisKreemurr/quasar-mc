package net.neoforged.neoforge.common.data.internal;

import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.StructureTagsProvider;
import net.neoforged.neoforge.common.Tags;

public final class NeoForgeStructureTagsProvider extends StructureTagsProvider {
   public NeoForgeStructureTagsProvider(PackOutput output, CompletableFuture<Provider> lookupProvider) {
      super(output, lookupProvider, "neoforge");
   }

   public void addTags(Provider lookupProvider) {
      this.tag(Tags.Structures.HIDDEN_FROM_DISPLAYERS);
      this.tag(Tags.Structures.HIDDEN_FROM_LOCATOR_SELECTION);
   }
}
