package net.neoforged.neoforge.common.data.internal;

import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.EntityTypeTagsProvider;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.EntityTypeIds;
import net.neoforged.neoforge.common.Tags;

public class NeoForgeEntityTypeTagsProvider extends EntityTypeTagsProvider {
   public NeoForgeEntityTypeTagsProvider(PackOutput output, CompletableFuture<Provider> lookupProvider) {
      super(output, lookupProvider, "neoforge");
   }

   public void addTags(Provider lookupProvider) {
      this.tag(Tags.EntityTypes.BOSSES).add(new ResourceKey[]{EntityTypeIds.ENDER_DRAGON, EntityTypeIds.WITHER});
      this.tag(Tags.EntityTypes.MINECARTS)
         .add(
            new ResourceKey[]{
               EntityTypeIds.MINECART,
               EntityTypeIds.CHEST_MINECART,
               EntityTypeIds.FURNACE_MINECART,
               EntityTypeIds.HOPPER_MINECART,
               EntityTypeIds.SPAWNER_MINECART,
               EntityTypeIds.TNT_MINECART,
               EntityTypeIds.COMMAND_BLOCK_MINECART
            }
         );
      this.tag(Tags.EntityTypes.BOATS)
         .addTag(EntityTypeTags.BOAT)
         .add(
            new ResourceKey[]{
               EntityTypeIds.OAK_CHEST_BOAT,
               EntityTypeIds.SPRUCE_CHEST_BOAT,
               EntityTypeIds.BIRCH_CHEST_BOAT,
               EntityTypeIds.JUNGLE_CHEST_BOAT,
               EntityTypeIds.ACACIA_CHEST_BOAT,
               EntityTypeIds.CHERRY_CHEST_BOAT,
               EntityTypeIds.PALE_OAK_CHEST_BOAT,
               EntityTypeIds.DARK_OAK_CHEST_BOAT,
               EntityTypeIds.MANGROVE_CHEST_BOAT,
               EntityTypeIds.BAMBOO_CHEST_RAFT,
               EntityTypeIds.POPLAR_CHEST_BOAT
            }
         );
      this.tag(Tags.EntityTypes.ITEM_FRAMES).add(new ResourceKey[]{EntityTypeIds.ITEM_FRAME, EntityTypeIds.GLOW_ITEM_FRAME});
      this.tag(Tags.EntityTypes.CAPTURING_NOT_SUPPORTED);
      this.tag(Tags.EntityTypes.TELEPORTING_NOT_SUPPORTED);
   }
}
