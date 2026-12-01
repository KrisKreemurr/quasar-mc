package net.neoforged.neoforge.common.data;

import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.TagsProvider;
import net.minecraft.world.level.block.Block;

public abstract class BlockTagsProvider extends TagsProvider<Block> {
   public BlockTagsProvider(PackOutput output, CompletableFuture<Provider> lookupProvider, String modId) {
      super(output, Registries.BLOCK, lookupProvider, modId);
   }
}
