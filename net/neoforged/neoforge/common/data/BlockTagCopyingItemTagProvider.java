package net.neoforged.neoforge.common.data;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.TagsProvider;
import net.minecraft.data.tags.TagsProvider.TagLookup;
import net.minecraft.tags.BlockItemTagId;
import net.minecraft.tags.TagBuilder;
import net.minecraft.tags.TagEntry;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

public abstract class BlockTagCopyingItemTagProvider extends TagsProvider<Item> {
   private final CompletableFuture<TagLookup<Block>> blockTags;
   private final Map<TagKey<Block>, TagKey<Item>> tagsToCopy = new HashMap<>();

   public BlockTagCopyingItemTagProvider(
      PackOutput output, CompletableFuture<Provider> lookupProvider, CompletableFuture<TagLookup<Block>> blockTags, String modId
   ) {
      super(output, Registries.ITEM, lookupProvider, modId);
      this.blockTags = blockTags;
   }

   protected void copy(BlockItemTagId tag) {
      this.copy(tag.block(), tag.item());
   }

   protected void copy(TagKey<Block> blockTag, TagKey<Item> itemTag) {
      this.tagsToCopy.put(blockTag, itemTag);
   }

   protected CompletableFuture<Provider> createContentsProvider() {
      return super.createContentsProvider()
         .thenCombine(
            this.blockTags,
            (provider, blockTags) -> {
               this.tagsToCopy
                  .forEach(
                     (fromBlockTag, toItemTag) -> {
                        TagBuilder toBuilder = this.getOrCreateRawBuilder(toItemTag);
                        TagBuilder fromBuilder = (TagBuilder)((Optional)blockTags.apply(fromBlockTag))
                           .orElseThrow(() -> new IllegalStateException("Missing block tag " + toItemTag.location()));
                        List<TagEntry> fromTags = fromBuilder.build();
                        fromTags.forEach(toBuilder::add);
                        fromBuilder.getRemoveEntries().forEach(toBuilder::remove);
                     }
                  );
               return (Provider)provider;
            }
         );
   }
}
