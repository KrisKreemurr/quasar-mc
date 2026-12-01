package net.neoforged.neoforge.client.data.internal;

import java.util.concurrent.CompletableFuture;
import net.minecraft.client.renderer.texture.atlas.sources.SingleFile;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.data.AtlasIds;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.data.SpriteSourceProvider;
import net.neoforged.neoforge.client.textures.DirectoryPalettedPermutations;

public class NeoForgeSpriteSourceProvider extends SpriteSourceProvider {
   public NeoForgeSpriteSourceProvider(PackOutput output, CompletableFuture<Provider> lookupProvider) {
      super(output, lookupProvider, "neoforge");
   }

   @Override
   protected void gather() {
      this.atlas(AtlasIds.BLOCKS).addSource(new SingleFile(Identifier.fromNamespaceAndPath("neoforge", "white")));
      this.atlas(AtlasIds.ITEMS).addSource(new DirectoryPalettedPermutations("trims/items", Identifier.withDefaultNamespace("trim_base"), "trim"));
   }
}
