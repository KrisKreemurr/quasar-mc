package net.neoforged.neoforge.common.data.internal;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.TagAppender;
import net.minecraft.data.tags.TagsProvider.TagLookup;
import net.minecraft.references.BlockItemId;
import net.minecraft.references.BlockItemIds;
import net.minecraft.references.ItemIds;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockItemTagId;
import net.minecraft.tags.BlockItemTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagEntry;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ColorCollection;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.data.BlockTagCopyingItemTagProvider;

public final class NeoForgeItemTagsProvider extends BlockTagCopyingItemTagProvider {
   public NeoForgeItemTagsProvider(PackOutput output, CompletableFuture<Provider> lookupProvider, CompletableFuture<TagLookup<Block>> blockTags) {
      super(output, lookupProvider, blockTags, "neoforge");
   }

   public void addTags(Provider lookupProvider) {
      this.copy(Tags.BlockItems.BARRELS);
      this.copy(Tags.BlockItems.BARRELS_WOODEN);
      this.copy(Tags.BlockItems.BARS);
      this.copy(Tags.BlockItems.BARS_COPPER);
      this.copy(Tags.BlockItems.BARS_IRON);
      this.tag(Tags.Items.BONES).add(Items.BONE);
      this.copy(Tags.BlockItems.BOOKSHELVES);
      this.tag(Tags.Items.BRICKS).addTags(new TagKey[]{Tags.Items.BRICKS_NORMAL, Tags.Items.BRICKS_NETHER, Tags.Items.BRICKS_RESIN});
      this.tag(Tags.Items.BRICKS_NORMAL).add(Items.BRICK);
      this.tag(Tags.Items.BRICKS_NETHER).add(Items.NETHER_BRICK);
      this.tag(Tags.Items.BRICKS_RESIN).add(Items.RESIN_BRICK);
      this.tag(Tags.Items.BUCKETS_EMPTY).add(Items.BUCKET);
      this.tag(Tags.Items.BUCKETS_WATER).add(Items.WATER_BUCKET);
      this.tag(Tags.Items.BUCKETS_LAVA).add(Items.LAVA_BUCKET);
      this.tag(Tags.Items.BUCKETS_MILK).add(Items.MILK_BUCKET);
      this.tag(Tags.Items.BUCKETS_POWDER_SNOW).add(Items.POWDER_SNOW_BUCKET);
      this.tag(Tags.Items.BUCKETS_ENTITY_WATER)
         .add(Items.AXOLOTL_BUCKET, Items.COD_BUCKET, Items.PUFFERFISH_BUCKET, Items.TADPOLE_BUCKET, Items.TROPICAL_FISH_BUCKET, Items.SALMON_BUCKET);
      this.tag(Tags.Items.BUCKETS_ENTITY_DRY).add(Items.SULFUR_CUBE_BUCKET);
      this.tag(Tags.Items.BUCKETS)
         .addTags(
            new TagKey[]{
               Tags.Items.BUCKETS_EMPTY,
               Tags.Items.BUCKETS_WATER,
               Tags.Items.BUCKETS_LAVA,
               Tags.Items.BUCKETS_MILK,
               Tags.Items.BUCKETS_POWDER_SNOW,
               Tags.Items.BUCKETS_ENTITY_WATER,
               Tags.Items.BUCKETS_ENTITY_DRY
            }
         );
      this.copy(Tags.BlockItems.BUDDING_BLOCKS);
      this.copy(Tags.BlockItems.BUDS);
      this.copy(Tags.BlockItems.CHAINS);
      this.copy(Tags.BlockItems.CHESTS);
      this.copy(Tags.BlockItems.CHESTS_ENDER);
      this.copy(Tags.BlockItems.CHESTS_TRAPPED);
      this.copy(Tags.BlockItems.CHESTS_WOODEN);
      this.copy(Tags.BlockItems.CLUSTERS);
      this.tag(Tags.Items.CLUMPS).addTags(new TagKey[]{Tags.Items.CLUMPS_RESIN});
      this.tag(Tags.Items.CLUMPS_RESIN).add(Items.RESIN_CLUMP);
      this.copy(Tags.BlockItems.COBBLESTONES);
      this.copy(Tags.BlockItems.COBBLESTONES_NORMAL);
      this.copy(Tags.BlockItems.COBBLESTONES_INFESTED);
      this.copy(Tags.BlockItems.COBBLESTONES_MOSSY);
      this.copy(Tags.BlockItems.COBBLESTONES_DEEPSLATE);
      this.copy(Tags.BlockItems.CONCRETES);
      NeoForgeItemTagsProvider.Appender concretePowder = this.tag(Tags.Items.CONCRETE_POWDERS);
      ColorCollection var10000 = Items.CONCRETE_POWDER;
      Objects.requireNonNull(concretePowder);
      NeoForgeItemTagsProvider.Appender builders = concretePowder;
      var10000.forEach(xva$0 -> builders.add(xva$0));
      this.tag(Tags.Items.CROPS)
         .addTags(
            new TagKey[]{
               Tags.Items.CROPS_BEETROOT,
               Tags.Items.CROPS_CACTUS,
               Tags.Items.CROPS_CARROT,
               Tags.Items.CROPS_COCOA_BEAN,
               Tags.Items.CROPS_MELON,
               Tags.Items.CROPS_NETHER_WART,
               Tags.Items.CROPS_POTATO,
               Tags.Items.CROPS_PUMPKIN,
               Tags.Items.CROPS_SUGAR_CANE,
               Tags.Items.CROPS_WHEAT
            }
         );
      this.tag(Tags.Items.CROPS_BEETROOT).add(Items.BEETROOT);
      this.tag(Tags.Items.CROPS_CACTUS).add(Items.CACTUS);
      this.tag(Tags.Items.CROPS_CARROT).add(Items.CARROT);
      this.tag(Tags.Items.CROPS_COCOA_BEAN).add(Items.COCOA_BEANS);
      this.tag(Tags.Items.CROPS_MELON).add(Items.MELON);
      this.tag(Tags.Items.CROPS_NETHER_WART).add(Items.NETHER_WART);
      this.tag(Tags.Items.CROPS_POTATO).add(Items.POTATO);
      this.tag(Tags.Items.CROPS_PUMPKIN).add(Items.PUMPKIN);
      this.tag(Tags.Items.CROPS_SUGAR_CANE).add(Items.SUGAR_CANE);
      this.tag(Tags.Items.CROPS_WHEAT).add(Items.WHEAT);
      this.tag(Tags.Items.DRINK_CONTAINING_BOTTLE).add(Items.POTION, Items.HONEY_BOTTLE, Items.OMINOUS_BOTTLE);
      this.tag(Tags.Items.DRINK_CONTAINING_BUCKET).add(Items.MILK_BUCKET);
      this.tag(Tags.Items.DRINKS)
         .addTags(
            new TagKey[]{
               Tags.Items.DRINKS_WATER,
               Tags.Items.DRINKS_WATERY,
               Tags.Items.DRINKS_MILK,
               Tags.Items.DRINKS_HONEY,
               Tags.Items.DRINKS_MAGIC,
               Tags.Items.DRINKS_OMINOUS,
               Tags.Items.DRINKS_JUICE
            }
         );
      this.tag(Tags.Items.DRINKS_WATER);
      this.tag(Tags.Items.DRINKS_WATERY).add(Items.POTION).addTags(new TagKey[]{Tags.Items.DRINKS_WATER});
      this.tag(Tags.Items.DRINKS_MILK).add(Items.MILK_BUCKET);
      this.tag(Tags.Items.DRINKS_HONEY).add(Items.HONEY_BOTTLE);
      this.tag(Tags.Items.DRINKS_MAGIC).add(Items.POTION).addTags(new TagKey[]{Tags.Items.DRINKS_OMINOUS});
      this.tag(Tags.Items.DRINKS_OMINOUS).add(Items.OMINOUS_BOTTLE);
      this.tag(Tags.Items.DRINKS_JUICE);
      ColorCollection<NeoForgeItemTagsProvider.Appender> buildersx = Tags.BlockItems.DYED_COLORS.map(BlockItemTagId::item).map(this::tag);

      for (ColorCollection<BlockItemId> colorCollection : NeoForgeBlockTagsProvider.dyeableBlockItems()) {
         ColorCollection.zipApply(buildersx, colorCollection, (rec$, xva$0) -> rec$.add(xva$0));
      }

      for (ColorCollection<ResourceKey<Item>> colorCollection : List.of(ItemIds.DYED_BUNDLE, ItemIds.CUSHION, ItemIds.HARNESS)) {
         ColorCollection.zipApply(buildersx, colorCollection, NeoForgeItemTagsProvider.Appender::add);
      }

      this.addColoredTags(this.tag(Tags.BlockItems.DYED.item())::addTag, Tags.BlockItems.DYED.item());
      ColorCollection<NeoForgeItemTagsProvider.Appender> dyesBuilders = Tags.Items.DYE_COLORS.map(this::tag);
      ColorCollection.zipApply(dyesBuilders, ItemIds.DYE, NeoForgeItemTagsProvider.Appender::add);
      NeoForgeItemTagsProvider.Appender var10001 = this.tag(Tags.Items.DYES);
      Objects.requireNonNull(var10001);
      NeoForgeItemTagsProvider.Appender shulker = var10001;
      this.addColoredTags(xva$0 -> shulker.addTags(new TagKey[]{xva$0}), Tags.Items.DYES);
      this.tag(Tags.BlockItems.DYEABLE_UNDYED_SIMPLE)
         .add(Items.BUNDLE)
         .add(Items.CANDLE)
         .add(Items.GLASS)
         .add(Items.GLASS_PANE)
         .add(Items.SHULKER_BOX)
         .add(Items.TERRACOTTA);
      this.tag(Tags.BlockItems.DYEABLE_REDYEABLE_SIMPLE)
         .addOptionalTag(BlockItemTags.BEDS)
         .addAll(Items.DYED_BUNDLE)
         .addOptionalTag(ItemTags.CUSHIONS)
         .addOptionalTag(ItemTags.HARNESSES)
         .addOptionalTag(BlockItemTags.WOOL)
         .addOptionalTag(BlockItemTags.WOOL_CARPETS)
         .addOptionalTag(BlockItemTags.WOOL_SLABS)
         .addOptionalTag(BlockItemTags.WOOL_STAIRS)
         .addAll(BlockItemIds.DYED_SHULKER_BOX.map(BlockItemId::item).asList());
      this.tag(Tags.BlockItems.DYEABLE_SIMPLE).addTag(Tags.BlockItems.DYEABLE_UNDYED_SIMPLE).addTag(Tags.BlockItems.DYEABLE_REDYEABLE_SIMPLE);
      this.tag(Tags.BlockItems.DYEABLE_DYNAMIC)
         .add(Items.LEATHER_HELMET)
         .add(Items.LEATHER_CHESTPLATE)
         .add(Items.LEATHER_LEGGINGS)
         .add(Items.LEATHER_BOOTS)
         .add(Items.LEATHER_HORSE_ARMOR)
         .add(Items.WOLF_ARMOR)
         .add(Items.FIREWORK_STAR);
      this.tag(Tags.BlockItems.DYEABLE).addTag(Tags.BlockItems.DYEABLE_SIMPLE).addTag(Tags.BlockItems.DYEABLE_DYNAMIC);
      this.tag(Tags.Items.DUSTS).addTags(new TagKey[]{Tags.Items.DUSTS_GLOWSTONE, Tags.Items.DUSTS_REDSTONE});
      this.tag(Tags.Items.DUSTS_GLOWSTONE).add(Items.GLOWSTONE_DUST);
      this.tag(Tags.Items.DUSTS_REDSTONE).add(Items.REDSTONE);
      this.tag(Tags.Items.EGGS).add(Items.EGG, Items.BROWN_EGG, Items.BLUE_EGG);
      this.tag(Tags.Items.ENCHANTING_FUELS).addTag(Tags.Items.GEMS_LAPIS);
      this.copy(Tags.BlockItems.END_STONES);
      this.tag(Tags.Items.ENDER_PEARLS).add(Items.ENDER_PEARL);
      this.tag(Tags.Items.FEATHERS).add(Items.FEATHER);
      this.copy(Tags.BlockItems.FENCE_GATES);
      this.copy(Tags.BlockItems.FENCE_GATES_WOODEN);
      this.copy(Tags.BlockItems.FENCES);
      this.copy(Tags.BlockItems.FENCES_NETHER_BRICK);
      this.copy(Tags.BlockItems.FENCES_WOODEN);
      this.tag(Tags.Items.FERTILIZERS).add(Items.BONE_MEAL);
      this.copy(Tags.BlockItems.FLOWERS_SMALL);
      this.copy(Tags.BlockItems.FLOWERS_TALL);
      this.copy(Tags.BlockItems.FLOWERS);
      this.tag(Tags.Items.FOODS_FRUIT).add(Items.APPLE, Items.GOLDEN_APPLE, Items.ENCHANTED_GOLDEN_APPLE, Items.CHORUS_FRUIT, Items.MELON_SLICE);
      this.tag(Tags.Items.FOODS_VEGETABLE).add(Items.CARROT, Items.GOLDEN_CARROT, Items.POTATO, Items.BEETROOT);
      this.tag(Tags.Items.FOODS_BERRY).add(Items.SWEET_BERRIES, Items.GLOW_BERRIES);
      this.tag(Tags.Items.FOODS_BREAD).add(Items.BREAD);
      this.tag(Tags.Items.FOODS_COOKIE).add(Items.COOKIE);
      this.tag(Tags.Items.FOODS_DOUGH);
      this.tag(Tags.Items.FOODS_RAW_MEAT).add(Items.BEEF, Items.PORKCHOP, Items.CHICKEN, Items.RABBIT, Items.MUTTON);
      this.tag(Tags.Items.FOODS_RAW_FISH).add(Items.COD, Items.SALMON, Items.TROPICAL_FISH, Items.PUFFERFISH);
      this.tag(Tags.Items.FOODS_COOKED_MEAT).add(Items.COOKED_BEEF, Items.COOKED_PORKCHOP, Items.COOKED_CHICKEN, Items.COOKED_RABBIT, Items.COOKED_MUTTON);
      this.tag(Tags.Items.FOODS_COOKED_FISH).add(Items.COOKED_COD, Items.COOKED_SALMON);
      this.tag(Tags.Items.FOODS_SOUP).add(Items.BEETROOT_SOUP, Items.MUSHROOM_STEW, Items.RABBIT_STEW, Items.SUSPICIOUS_STEW);
      this.tag(Tags.Items.FOODS_CANDY);
      this.tag(Tags.Items.FOODS_PIE).add(Items.PUMPKIN_PIE);
      this.tag(Tags.Items.FOODS_GOLDEN).add(Items.GOLDEN_APPLE).add(Items.ENCHANTED_GOLDEN_APPLE).add(Items.GOLDEN_CARROT);
      this.tag(Tags.Items.FOODS_EDIBLE_WHEN_PLACED).add(Items.CAKE);
      this.tag(Tags.Items.FOODS_FOOD_POISONING).add(Items.POISONOUS_POTATO, Items.PUFFERFISH, Items.SPIDER_EYE, Items.CHICKEN, Items.ROTTEN_FLESH);
      this.tag(Tags.Items.FOODS)
         .add(Items.BAKED_POTATO, Items.PUMPKIN_PIE, Items.HONEY_BOTTLE, Items.OMINOUS_BOTTLE, Items.DRIED_KELP)
         .addTags(
            new TagKey[]{
               Tags.Items.FOODS_FRUIT,
               Tags.Items.FOODS_VEGETABLE,
               Tags.Items.FOODS_BERRY,
               Tags.Items.FOODS_BREAD,
               Tags.Items.FOODS_COOKIE,
               Tags.Items.FOODS_DOUGH,
               Tags.Items.FOODS_RAW_MEAT,
               Tags.Items.FOODS_RAW_FISH,
               Tags.Items.FOODS_COOKED_MEAT,
               Tags.Items.FOODS_COOKED_FISH,
               Tags.Items.FOODS_SOUP,
               Tags.Items.FOODS_CANDY,
               Tags.Items.FOODS_PIE,
               Tags.Items.FOODS_GOLDEN,
               Tags.Items.FOODS_EDIBLE_WHEN_PLACED,
               Tags.Items.FOODS_FOOD_POISONING
            }
         );
      this.tag(Tags.Items.ANIMAL_FOODS)
         .addTags(
            new TagKey[]{
               ItemTags.ARMADILLO_FOOD,
               ItemTags.AXOLOTL_FOOD,
               ItemTags.BEE_FOOD,
               ItemTags.CAMEL_FOOD,
               ItemTags.CAT_FOOD,
               ItemTags.CHICKEN_FOOD,
               ItemTags.COW_FOOD,
               ItemTags.FOX_FOOD,
               ItemTags.FROG_FOOD,
               ItemTags.GOAT_FOOD,
               ItemTags.HOGLIN_FOOD,
               ItemTags.HORSE_FOOD,
               ItemTags.LLAMA_FOOD,
               ItemTags.OCELOT_FOOD,
               ItemTags.PANDA_FOOD,
               ItemTags.PARROT_FOOD,
               ItemTags.PIG_FOOD,
               ItemTags.PIGLIN_FOOD,
               ItemTags.RABBIT_FOOD,
               ItemTags.SHEEP_FOOD,
               ItemTags.SNIFFER_FOOD,
               ItemTags.STRIDER_FOOD,
               ItemTags.TURTLE_FOOD,
               ItemTags.WOLF_FOOD
            }
         );
      this.copy(Tags.BlockItems.FROGLIGHTS);
      this.tag(Tags.Items.GEMS)
         .addTags(
            new TagKey[]{
               Tags.Items.GEMS_AMETHYST,
               Tags.Items.GEMS_DIAMOND,
               Tags.Items.GEMS_EMERALD,
               Tags.Items.GEMS_LAPIS,
               Tags.Items.GEMS_PRISMARINE,
               Tags.Items.GEMS_QUARTZ
            }
         );
      this.tag(Tags.Items.GEMS_AMETHYST).add(Items.AMETHYST_SHARD);
      this.tag(Tags.Items.GEMS_DIAMOND).add(Items.DIAMOND);
      this.tag(Tags.Items.GEMS_EMERALD).add(Items.EMERALD);
      this.tag(Tags.Items.GEMS_LAPIS).add(Items.LAPIS_LAZULI);
      this.tag(Tags.Items.GEMS_PRISMARINE).add(Items.PRISMARINE_CRYSTALS);
      this.tag(Tags.Items.GEMS_QUARTZ).add(Items.QUARTZ);
      this.copy(Tags.BlockItems.GLASS_BLOCKS);
      this.copy(Tags.BlockItems.GLASS_BLOCKS_COLORLESS);
      this.copy(Tags.BlockItems.GLASS_BLOCKS_TINTED);
      this.copy(Tags.BlockItems.GLASS_BLOCKS_CHEAP);
      this.copy(Tags.BlockItems.GLASS_PANES);
      this.copy(Tags.BlockItems.GLASS_PANES_COLORLESS);
      this.copy(Tags.BlockItems.GLAZED_TERRACOTTAS);
      this.copy(Tags.BlockItems.GRAVELS);
      this.tag(Tags.Items.GUNPOWDERS).add(Items.GUNPOWDER);
      this.tag(Tags.Items.HIDDEN_FROM_RECIPE_VIEWERS);
      this.tag(Tags.BlockItems.ICE).add(Items.ICE, Items.PACKED_ICE, Items.BLUE_ICE);
      this.tag(Tags.Items.INGOTS).addTags(new TagKey[]{Tags.Items.INGOTS_COPPER, Tags.Items.INGOTS_GOLD, Tags.Items.INGOTS_IRON, Tags.Items.INGOTS_NETHERITE});
      this.tag(Tags.Items.INGOTS_COPPER).add(Items.COPPER_INGOT);
      this.tag(Tags.Items.INGOTS_GOLD).add(Items.GOLD_INGOT);
      this.tag(Tags.Items.INGOTS_IRON).add(Items.IRON_INGOT);
      this.tag(Tags.Items.INGOTS_NETHERITE).add(Items.NETHERITE_INGOT);
      this.tag(Tags.Items.LEATHERS).add(Items.LEATHER);
      this.tag(Tags.Items.MUSHROOMS).addTags(new TagKey[]{ItemTags.MUSHROOMS});
      this.tag(Tags.Items.MUSIC_DISCS)
         .add(
            Items.MUSIC_DISC_13,
            Items.MUSIC_DISC_CAT,
            Items.MUSIC_DISC_BLOCKS,
            Items.MUSIC_DISC_CHIRP,
            Items.MUSIC_DISC_FAR,
            Items.MUSIC_DISC_MALL,
            Items.MUSIC_DISC_MELLOHI,
            Items.MUSIC_DISC_STAL,
            Items.MUSIC_DISC_STRAD,
            Items.MUSIC_DISC_WARD,
            Items.MUSIC_DISC_11,
            Items.MUSIC_DISC_WAIT,
            Items.MUSIC_DISC_OTHERSIDE,
            Items.MUSIC_DISC_5,
            Items.MUSIC_DISC_PIGSTEP,
            Items.MUSIC_DISC_RELIC,
            Items.MUSIC_DISC_CREATOR,
            Items.MUSIC_DISC_CREATOR_MUSIC_BOX,
            Items.MUSIC_DISC_PRECIPICE,
            Items.MUSIC_DISC_TEARS,
            Items.MUSIC_DISC_LAVA_CHICKEN,
            Items.MUSIC_DISC_BOUNCE
         );
      this.tag(Tags.Items.NETHER_STARS).add(Items.NETHER_STAR);
      this.copy(Tags.BlockItems.NETHERRACKS);
      this.tag(Tags.Items.NUGGETS).addTags(new TagKey[]{Tags.Items.NUGGETS_COPPER, Tags.Items.NUGGETS_IRON, Tags.Items.NUGGETS_GOLD});
      this.tag(Tags.Items.NUGGETS_COPPER).add(Items.COPPER_NUGGET);
      this.tag(Tags.Items.NUGGETS_IRON).add(Items.IRON_NUGGET);
      this.tag(Tags.Items.NUGGETS_GOLD).add(Items.GOLD_NUGGET);
      this.copy(Tags.BlockItems.OBSIDIANS);
      this.copy(Tags.BlockItems.ORE_BEARING_GROUND_DEEPSLATE);
      this.copy(Tags.BlockItems.ORE_BEARING_GROUND_NETHERRACK);
      this.copy(Tags.BlockItems.ORE_BEARING_GROUND_STONE);
      this.copy(Tags.BlockItems.ORE_RATES_DENSE);
      this.copy(Tags.BlockItems.ORE_RATES_SINGULAR);
      this.copy(Tags.BlockItems.ORE_RATES_SPARSE);
      this.copy(Tags.BlockItems.ORES);
      this.copy(Tags.BlockItems.ORES_COAL);
      this.copy(Tags.BlockItems.ORES_COPPER);
      this.copy(Tags.BlockItems.ORES_DIAMOND);
      this.copy(Tags.BlockItems.ORES_EMERALD);
      this.copy(Tags.BlockItems.ORES_GOLD);
      this.copy(Tags.BlockItems.ORES_IRON);
      this.copy(Tags.BlockItems.ORES_LAPIS);
      this.copy(Tags.BlockItems.ORES_QUARTZ);
      this.copy(Tags.BlockItems.ORES_REDSTONE);
      this.copy(Tags.BlockItems.ORES_NETHERITE_SCRAP);
      this.copy(Tags.BlockItems.ORES_IN_GROUND_DEEPSLATE);
      this.copy(Tags.BlockItems.ORES_IN_GROUND_NETHERRACK);
      this.copy(Tags.BlockItems.ORES_IN_GROUND_STONE);
      this.tag(Tags.Items.PIGLIN_USABLE_CROSSBOWS).addTag(Tags.Items.TOOLS_CROSSBOW);
      this.tag(Tags.Items.PILLAGER_USABLE_CROSSBOWS).addTags(new TagKey[]{Tags.Items.TOOLS_CROSSBOW});
      this.copy(Tags.BlockItems.PLAYER_WORKSTATIONS_CRAFTING_TABLES);
      this.copy(Tags.BlockItems.PLAYER_WORKSTATIONS_FURNACES);
      this.tag(Tags.Items.POTIONS_BOTTLE).add(Items.POTION, Items.SPLASH_POTION, Items.LINGERING_POTION);
      this.tag(Tags.Items.POTIONS).addTags(new TagKey[]{Tags.Items.POTIONS_BOTTLE});
      this.copy(Tags.BlockItems.OBSIDIANS_NORMAL);
      this.copy(Tags.BlockItems.OBSIDIANS_CRYING);
      this.copy(Tags.BlockItems.PUMPKINS);
      this.copy(Tags.BlockItems.PUMPKINS_NORMAL);
      this.copy(Tags.BlockItems.PUMPKINS_CARVED);
      this.copy(Tags.BlockItems.PUMPKINS_JACK_O_LANTERNS);
      this.tag(Tags.Items.RAW_MATERIALS).addTags(new TagKey[]{Tags.Items.RAW_MATERIALS_COPPER, Tags.Items.RAW_MATERIALS_GOLD, Tags.Items.RAW_MATERIALS_IRON});
      this.tag(Tags.Items.RAW_MATERIALS_COPPER).add(Items.RAW_COPPER);
      this.tag(Tags.Items.RAW_MATERIALS_GOLD).add(Items.RAW_GOLD);
      this.tag(Tags.Items.RAW_MATERIALS_IRON).add(Items.RAW_IRON);
      this.tag(Tags.Items.RODS).addTags(new TagKey[]{Tags.Items.RODS_WOODEN, Tags.Items.RODS_BLAZE, Tags.Items.RODS_BREEZE});
      this.tag(Tags.Items.RODS_BLAZE).add(Items.BLAZE_ROD);
      this.tag(Tags.Items.RODS_BREEZE).add(Items.BREEZE_ROD);
      this.tag(Tags.Items.RODS_WOODEN).add(Items.STICK);
      this.copy(Tags.BlockItems.ROPES);
      this.copy(Tags.BlockItems.SANDS);
      this.copy(Tags.BlockItems.SANDS_COLORLESS);
      this.copy(Tags.BlockItems.SANDS_RED);
      this.copy(Tags.BlockItems.SANDSTONE_BLOCKS);
      this.copy(Tags.BlockItems.SANDSTONE_SLABS);
      this.copy(Tags.BlockItems.SANDSTONE_STAIRS);
      this.copy(Tags.BlockItems.SANDSTONE_RED_BLOCKS);
      this.copy(Tags.BlockItems.SANDSTONE_RED_SLABS);
      this.copy(Tags.BlockItems.SANDSTONE_RED_STAIRS);
      this.copy(Tags.BlockItems.SANDSTONE_UNCOLORED_BLOCKS);
      this.copy(Tags.BlockItems.SANDSTONE_UNCOLORED_SLABS);
      this.copy(Tags.BlockItems.SANDSTONE_UNCOLORED_STAIRS);
      this.tag(Tags.Items.SEEDS)
         .addTags(
            new TagKey[]{
               Tags.Items.SEEDS_BEETROOT,
               Tags.Items.SEEDS_MELON,
               Tags.Items.SEEDS_PUMPKIN,
               Tags.Items.SEEDS_TORCHFLOWER,
               Tags.Items.SEEDS_PITCHER_PLANT,
               Tags.Items.SEEDS_WHEAT
            }
         );
      this.tag(Tags.Items.SEEDS_BEETROOT).add(Items.BEETROOT_SEEDS);
      this.tag(Tags.Items.SEEDS_MELON).add(Items.MELON_SEEDS);
      this.tag(Tags.Items.SEEDS_PUMPKIN).add(Items.PUMPKIN_SEEDS);
      this.tag(Tags.Items.SEEDS_TORCHFLOWER).add(Items.TORCHFLOWER_SEEDS);
      this.tag(Tags.Items.SEEDS_PITCHER_PLANT).add(Items.PITCHER_POD);
      this.tag(Tags.Items.SEEDS_WHEAT).add(Items.WHEAT_SEEDS);
      this.tag(Tags.Items.SKELETON_USABLE_BOWS).addTag(Tags.Items.TOOLS_BOW);
      this.tag(Tags.Items.SLIME_BALLS).add(Items.SLIME_BALL);
      shulker = this.tag(Tags.Items.SHULKER_BOXES).add(Items.SHULKER_BOX);
      var10000 = Items.DYED_SHULKER_BOX;
      Objects.requireNonNull(shulker);
      NeoForgeItemTagsProvider.Appender var7 = shulker;
      var10000.forEach(xva$0 -> var7.add(xva$0));
      this.copy(Tags.BlockItems.STONES);
      this.copy(Tags.BlockItems.STORAGE_BLOCKS);
      this.copy(Tags.BlockItems.STORAGE_BLOCKS_BONE_MEAL);
      this.copy(Tags.BlockItems.STORAGE_BLOCKS_COAL);
      this.copy(Tags.BlockItems.STORAGE_BLOCKS_COPPER);
      this.copy(Tags.BlockItems.STORAGE_BLOCKS_DIAMOND);
      this.copy(Tags.BlockItems.STORAGE_BLOCKS_DRIED_KELP);
      this.copy(Tags.BlockItems.STORAGE_BLOCKS_EMERALD);
      this.copy(Tags.BlockItems.STORAGE_BLOCKS_GOLD);
      this.copy(Tags.BlockItems.STORAGE_BLOCKS_IRON);
      this.copy(Tags.BlockItems.STORAGE_BLOCKS_LAPIS);
      this.copy(Tags.BlockItems.STORAGE_BLOCKS_NETHERITE);
      this.copy(Tags.BlockItems.STORAGE_BLOCKS_RAW_COPPER);
      this.copy(Tags.BlockItems.STORAGE_BLOCKS_RAW_GOLD);
      this.copy(Tags.BlockItems.STORAGE_BLOCKS_RAW_IRON);
      this.copy(Tags.BlockItems.STORAGE_BLOCKS_REDSTONE);
      this.copy(Tags.BlockItems.STORAGE_BLOCKS_RESIN);
      this.copy(Tags.BlockItems.STORAGE_BLOCKS_SLIME);
      this.copy(Tags.BlockItems.STORAGE_BLOCKS_WHEAT);
      this.tag(Tags.Items.STRINGS).add(Items.STRING);
      this.copy(Tags.BlockItems.OVERWORLD_NATURAL_LOGS);
      this.copy(Tags.BlockItems.NETHER_NATURAL_LOGS);
      this.copy(Tags.BlockItems.NATURAL_LOGS);
      this.copy(Tags.BlockItems.NATURAL_WOODS);
      this.copy(Tags.BlockItems.STRIPPED_LOGS);
      this.copy(Tags.BlockItems.STRIPPED_WOODS);
      this.tag(Tags.Items.VILLAGER_JOB_SITES)
         .add(
            Items.BARREL,
            Items.BLAST_FURNACE,
            Items.BREWING_STAND,
            Items.CARTOGRAPHY_TABLE,
            Items.CAULDRON,
            Items.COMPOSTER,
            Items.FLETCHING_TABLE,
            Items.GRINDSTONE,
            Items.LECTERN,
            Items.LOOM,
            Items.SMITHING_TABLE,
            Items.SMOKER,
            Items.STONECUTTER
         );
      this.tag(Tags.Items.TOOLS_SHIELD).add(Items.SHIELD);
      this.tag(Tags.Items.TOOLS_BOW).add(Items.BOW);
      this.tag(Tags.Items.TOOLS_BRUSH).add(Items.BRUSH);
      this.tag(Tags.Items.TOOLS_MACE).add(Items.MACE);
      this.tag(Tags.Items.TOOLS_CROSSBOW).add(Items.CROSSBOW);
      this.tag(Tags.Items.TOOLS_FISHING_ROD).add(Items.FISHING_ROD);
      this.tag(Tags.Items.TOOLS_SHEAR).add(Items.SHEARS);
      this.tag(Tags.Items.TOOLS_TRIDENT).add(Items.TRIDENT);
      this.tag(Tags.Items.TOOLS_IGNITER).add(Items.FLINT_AND_STEEL);
      this.tag(Tags.Items.TOOLS_WRENCH);
      this.tag(Tags.Items.MINING_TOOL_TOOLS)
         .add(
            Items.WOODEN_PICKAXE,
            Items.STONE_PICKAXE,
            Items.COPPER_PICKAXE,
            Items.GOLDEN_PICKAXE,
            Items.IRON_PICKAXE,
            Items.DIAMOND_PICKAXE,
            Items.NETHERITE_PICKAXE
         );
      this.tag(Tags.Items.MELEE_WEAPON_TOOLS)
         .add(
            Items.MACE,
            Items.TRIDENT,
            Items.WOODEN_SWORD,
            Items.STONE_SWORD,
            Items.COPPER_SWORD,
            Items.GOLDEN_SWORD,
            Items.IRON_SWORD,
            Items.DIAMOND_SWORD,
            Items.NETHERITE_SWORD,
            Items.WOODEN_AXE,
            Items.STONE_AXE,
            Items.COPPER_AXE,
            Items.GOLDEN_AXE,
            Items.IRON_AXE,
            Items.DIAMOND_AXE,
            Items.NETHERITE_AXE,
            Items.WOODEN_SPEAR,
            Items.STONE_SPEAR,
            Items.COPPER_SPEAR,
            Items.IRON_SPEAR,
            Items.GOLDEN_SPEAR,
            Items.DIAMOND_SPEAR,
            Items.NETHERITE_SPEAR
         );
      this.tag(Tags.Items.RANGED_WEAPON_TOOLS).add(Items.BOW, Items.CROSSBOW, Items.TRIDENT);
      this.tag(Tags.Items.TOOLS)
         .addTags(new TagKey[]{ItemTags.AXES, ItemTags.HOES, ItemTags.PICKAXES, ItemTags.SHOVELS, ItemTags.SPEARS, ItemTags.SWORDS})
         .addTags(
            new TagKey[]{
               Tags.Items.TOOLS_BOW,
               Tags.Items.TOOLS_BRUSH,
               Tags.Items.TOOLS_CROSSBOW,
               Tags.Items.TOOLS_FISHING_ROD,
               Tags.Items.TOOLS_IGNITER,
               Tags.Items.TOOLS_SHEAR,
               Tags.Items.TOOLS_SHIELD,
               Tags.Items.TOOLS_TRIDENT,
               Tags.Items.TOOLS_MACE,
               Tags.Items.TOOLS_WRENCH,
               Tags.Items.MINING_TOOL_TOOLS,
               Tags.Items.MELEE_WEAPON_TOOLS,
               Tags.Items.RANGED_WEAPON_TOOLS
            }
         );
      this.tag(Tags.Items.ARMORS)
         .addOptionalTag(Tags.Items.ARMORS_HUMANOID)
         .addOptionalTag(Tags.Items.ARMORS_HORSE)
         .addOptionalTag(Tags.Items.ARMORS_NAUTILUS)
         .addOptionalTag(Tags.Items.ARMORS_WOLF);
      this.tag(Tags.Items.ARMORS_HORSE)
         .add(Items.LEATHER_HORSE_ARMOR)
         .add(Items.COPPER_HORSE_ARMOR)
         .add(Items.IRON_HORSE_ARMOR)
         .add(Items.GOLDEN_HORSE_ARMOR)
         .add(Items.DIAMOND_HORSE_ARMOR)
         .add(Items.NETHERITE_HORSE_ARMOR);
      this.tag(Tags.Items.ARMORS_NAUTILUS)
         .add(Items.COPPER_NAUTILUS_ARMOR)
         .add(Items.IRON_NAUTILUS_ARMOR)
         .add(Items.GOLDEN_NAUTILUS_ARMOR)
         .add(Items.DIAMOND_NAUTILUS_ARMOR)
         .add(Items.NETHERITE_NAUTILUS_ARMOR);
      this.tag(Tags.Items.ARMORS_WOLF).add(Items.WOLF_ARMOR);
      this.tag(Tags.Items.ARMORS_HUMANOID).addTags(new TagKey[]{ItemTags.HEAD_ARMOR, ItemTags.CHEST_ARMOR, ItemTags.LEG_ARMOR, ItemTags.FOOT_ARMOR});
      this.tag(Tags.Items.ENCHANTABLES)
         .addTags(
            new TagKey[]{
               ItemTags.ARMOR_ENCHANTABLE,
               ItemTags.EQUIPPABLE_ENCHANTABLE,
               ItemTags.WEAPON_ENCHANTABLE,
               ItemTags.MELEE_WEAPON_ENCHANTABLE,
               ItemTags.SHARP_WEAPON_ENCHANTABLE,
               ItemTags.SWEEPING_ENCHANTABLE,
               ItemTags.LUNGE_ENCHANTABLE,
               ItemTags.MINING_ENCHANTABLE,
               ItemTags.MINING_LOOT_ENCHANTABLE,
               ItemTags.FISHING_ENCHANTABLE,
               ItemTags.TRIDENT_ENCHANTABLE,
               ItemTags.BOW_ENCHANTABLE,
               ItemTags.CROSSBOW_ENCHANTABLE,
               ItemTags.MACE_ENCHANTABLE,
               ItemTags.FIRE_ASPECT_ENCHANTABLE,
               ItemTags.DURABILITY_ENCHANTABLE,
               ItemTags.VANISHING_ENCHANTABLE
            }
         );
   }

   protected NeoForgeItemTagsProvider.Appender tag(TagKey<Item> tag) {
      return new NeoForgeItemTagsProvider.Appender(super.tag(tag));
   }

   private NeoForgeItemTagsProvider.Appender tag(BlockItemTagId tag) {
      return this.tag(tag.item());
   }

   private void addColoredTags(Consumer<TagKey<Item>> consumer, TagKey<Item> group) {
      String prefix = group.location().getPath().toUpperCase(Locale.ENGLISH) + "_";

      for (DyeColor color : DyeColor.values()) {
         TagKey<Item> tag = this.getForgeItemTag(prefix + color.getName());
         consumer.accept(tag);
      }
   }

   private TagKey<Block> getForgeBlockTag(String name) {
      try {
         name = name.toUpperCase(Locale.ENGLISH);
         return (TagKey<Block>)Tags.Blocks.class.getDeclaredField(name).get(null);
      } catch (IllegalAccessException | NoSuchFieldException | SecurityException | IllegalArgumentException var3) {
         throw new IllegalStateException(Tags.Blocks.class.getName() + " is missing tag name: " + name);
      }
   }

   private TagKey<Item> getForgeItemTag(String name) {
      try {
         name = name.toUpperCase(Locale.ENGLISH);
         return (TagKey<Item>)Tags.Items.class.getDeclaredField(name).get(null);
      } catch (IllegalAccessException | NoSuchFieldException | SecurityException | IllegalArgumentException var3) {
         throw new IllegalStateException(Tags.Items.class.getName() + " is missing tag name: " + name);
      }
   }

   public String getName() {
      return "NeoForge Item Tags";
   }

   protected record Appender(TagAppender<Item> app) implements TagAppender<Item> {
      public NeoForgeItemTagsProvider.Appender add(ResourceKey<Item> element) {
         this.app.add(element);
         return this;
      }

      public NeoForgeItemTagsProvider.Appender addOptional(ResourceKey<Item> element) {
         this.app.addOptional(element);
         return this;
      }

      public NeoForgeItemTagsProvider.Appender addTag(TagKey<Item> tag) {
         this.app.addTag(tag);
         return this;
      }

      public NeoForgeItemTagsProvider.Appender addOptionalTag(TagKey<Item> tag) {
         this.app.addOptionalTag(tag);
         return this;
      }

      public NeoForgeItemTagsProvider.Appender add(TagEntry entry) {
         this.app.add(entry);
         return this;
      }

      public NeoForgeItemTagsProvider.Appender replace(boolean value) {
         this.app.replace(value);
         return this;
      }

      public NeoForgeItemTagsProvider.Appender remove(ResourceKey<Item> element) {
         this.app.remove(element);
         return this;
      }

      public NeoForgeItemTagsProvider.Appender remove(TagKey<Item> tag) {
         this.app.remove(tag);
         return this;
      }

      public NeoForgeItemTagsProvider.Appender add(Item... items) {
         for (Item item : items) {
            this.add((ResourceKey<Item>)BuiltInRegistries.ITEM.getResourceKey(item).orElseThrow(() -> new IllegalStateException("Unregistered item")));
         }

         return this;
      }

      public NeoForgeItemTagsProvider.Appender add(BlockItemId... ids) {
         for (ResourceKey<Item> itemResourceKey : Arrays.stream(ids).map(BlockItemId::item).toList()) {
            this.add(itemResourceKey);
         }

         return this;
      }

      public NeoForgeItemTagsProvider.Appender addAll(ColorCollection<Item> collection) {
         collection.forEach(xva$0 -> this.add(xva$0));
         return this;
      }

      public NeoForgeItemTagsProvider.Appender addTag(BlockItemTagId tag) {
         return this.addTag(tag.item());
      }

      public NeoForgeItemTagsProvider.Appender addOptionalTag(BlockItemTagId tag) {
         return this.addOptionalTag(tag.item());
      }

      public NeoForgeItemTagsProvider.Appender addTags(BlockItemTagId... tags) {
         for (BlockItemTagId tag : tags) {
            this.addTag(tag);
         }

         return this;
      }

      public NeoForgeItemTagsProvider.Appender addOptionalTags(BlockItemTagId... tags) {
         for (BlockItemTagId tag : tags) {
            this.addOptionalTag(tag);
         }

         return this;
      }
   }
}
