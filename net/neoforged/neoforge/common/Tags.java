package net.neoforged.neoforge.common;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockItemTagId;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ColorCollection;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.material.Fluid;

public class Tags {
   public static String getTagTranslationKey(TagKey<?> tagKey) {
      StringBuilder stringBuilder = new StringBuilder();
      stringBuilder.append("tag.");
      Identifier registryIdentifier = tagKey.registry().identifier();
      Identifier tagIdentifier = tagKey.location();
      stringBuilder.append(registryIdentifier.toShortLanguageKey().replace("/", "."))
         .append(".")
         .append(tagIdentifier.getNamespace())
         .append(".")
         .append(tagIdentifier.getPath().replace("/", "."));
      return stringBuilder.toString();
   }

   public static class Biomes {
      public static final TagKey<Biome> NO_DEFAULT_MONSTERS = tag("no_default_monsters");
      public static final TagKey<Biome> HIDDEN_FROM_LOCATOR_SELECTION = tag("hidden_from_locator_selection");
      public static final TagKey<Biome> IS_VOID = tag("is_void");
      public static final TagKey<Biome> IS_HOT = tag("is_hot");
      public static final TagKey<Biome> IS_HOT_OVERWORLD = tag("is_hot/overworld");
      public static final TagKey<Biome> IS_HOT_NETHER = tag("is_hot/nether");
      public static final TagKey<Biome> IS_HOT_END = tag("is_hot/end");
      public static final TagKey<Biome> IS_TEMPERATE = tag("is_temperate");
      public static final TagKey<Biome> IS_TEMPERATE_OVERWORLD = tag("is_temperate/overworld");
      public static final TagKey<Biome> IS_TEMPERATE_NETHER = tag("is_temperate/nether");
      public static final TagKey<Biome> IS_TEMPERATE_END = tag("is_temperate/end");
      public static final TagKey<Biome> IS_COLD = tag("is_cold");
      public static final TagKey<Biome> IS_COLD_OVERWORLD = tag("is_cold/overworld");
      public static final TagKey<Biome> IS_COLD_NETHER = tag("is_cold/nether");
      public static final TagKey<Biome> IS_COLD_END = tag("is_cold/end");
      public static final TagKey<Biome> IS_SPARSE_VEGETATION = tag("is_sparse_vegetation");
      public static final TagKey<Biome> IS_SPARSE_VEGETATION_OVERWORLD = tag("is_sparse_vegetation/overworld");
      public static final TagKey<Biome> IS_SPARSE_VEGETATION_NETHER = tag("is_sparse_vegetation/nether");
      public static final TagKey<Biome> IS_SPARSE_VEGETATION_END = tag("is_sparse_vegetation/end");
      public static final TagKey<Biome> IS_DENSE_VEGETATION = tag("is_dense_vegetation");
      public static final TagKey<Biome> IS_DENSE_VEGETATION_OVERWORLD = tag("is_dense_vegetation/overworld");
      public static final TagKey<Biome> IS_DENSE_VEGETATION_NETHER = tag("is_dense_vegetation/nether");
      public static final TagKey<Biome> IS_DENSE_VEGETATION_END = tag("is_dense_vegetation/end");
      public static final TagKey<Biome> IS_WET = tag("is_wet");
      public static final TagKey<Biome> IS_WET_OVERWORLD = tag("is_wet/overworld");
      public static final TagKey<Biome> IS_WET_NETHER = tag("is_wet/nether");
      public static final TagKey<Biome> IS_WET_END = tag("is_wet/end");
      public static final TagKey<Biome> IS_DRY = tag("is_dry");
      public static final TagKey<Biome> IS_DRY_OVERWORLD = tag("is_dry/overworld");
      public static final TagKey<Biome> IS_DRY_NETHER = tag("is_dry/nether");
      public static final TagKey<Biome> IS_DRY_END = tag("is_dry/end");
      public static final TagKey<Biome> PRIMARY_WOOD_TYPE = tag("primary_wood_type");
      public static final TagKey<Biome> PRIMARY_WOOD_TYPE_OAK = tag("primary_wood_type/oak");
      public static final TagKey<Biome> PRIMARY_WOOD_TYPE_BIRCH = tag("primary_wood_type/birch");
      public static final TagKey<Biome> PRIMARY_WOOD_TYPE_SPRUCE = tag("primary_wood_type/spruce");
      public static final TagKey<Biome> PRIMARY_WOOD_TYPE_JUNGLE = tag("primary_wood_type/jungle");
      public static final TagKey<Biome> PRIMARY_WOOD_TYPE_ACACIA = tag("primary_wood_type/acacia");
      public static final TagKey<Biome> PRIMARY_WOOD_TYPE_DARK_OAK = tag("primary_wood_type/dark_oak");
      public static final TagKey<Biome> PRIMARY_WOOD_TYPE_POPLAR = tag("primary_wood_type/poplar");
      public static final TagKey<Biome> PRIMARY_WOOD_TYPE_MANGROVE = tag("primary_wood_type/mangrove");
      public static final TagKey<Biome> PRIMARY_WOOD_TYPE_CHERRY = tag("primary_wood_type/cherry");
      public static final TagKey<Biome> PRIMARY_WOOD_TYPE_PALE_OAK = tag("primary_wood_type/pale_oak");
      public static final TagKey<Biome> PRIMARY_WOOD_TYPE_BAMBOO = tag("primary_wood_type/bamboo");
      public static final TagKey<Biome> PRIMARY_WOOD_TYPE_CRIMSON = tag("primary_wood_type/crimson");
      public static final TagKey<Biome> PRIMARY_WOOD_TYPE_WARPED = tag("primary_wood_type/warped");
      public static final TagKey<Biome> IS_OVERWORLD = tag("is_overworld");
      public static final TagKey<Biome> IS_CONIFEROUS_TREE = tag("is_tree/coniferous");
      public static final TagKey<Biome> IS_SAVANNA_TREE = tag("is_tree/savanna");
      public static final TagKey<Biome> IS_JUNGLE_TREE = tag("is_tree/jungle");
      public static final TagKey<Biome> IS_DECIDUOUS_TREE = tag("is_tree/deciduous");
      public static final TagKey<Biome> IS_MOUNTAIN = tag("is_mountain");
      public static final TagKey<Biome> IS_MOUNTAIN_PEAK = tag("is_mountain/peak");
      public static final TagKey<Biome> IS_MOUNTAIN_SLOPE = tag("is_mountain/slope");
      public static final TagKey<Biome> IS_PLAINS = tag("is_plains");
      public static final TagKey<Biome> IS_SNOWY_PLAINS = tag("is_snowy_plains");
      public static final TagKey<Biome> IS_FOREST = tag("is_forest");
      public static final TagKey<Biome> IS_BIRCH_FOREST = tag("is_birch_forest");
      public static final TagKey<Biome> IS_DARK_FOREST = tag("is_dark_forest");
      public static final TagKey<Biome> IS_FLOWER_FOREST = tag("is_flower_forest");
      public static final TagKey<Biome> IS_TAIGA = tag("is_taiga");
      public static final TagKey<Biome> IS_OLD_GROWTH = tag("is_old_growth");
      public static final TagKey<Biome> IS_HILL = tag("is_hill");
      public static final TagKey<Biome> IS_WINDSWEPT = tag("is_windswept");
      public static final TagKey<Biome> IS_JUNGLE = tag("is_jungle");
      public static final TagKey<Biome> IS_SAVANNA = tag("is_savanna");
      public static final TagKey<Biome> IS_SWAMP = tag("is_swamp");
      public static final TagKey<Biome> IS_DESERT = tag("is_desert");
      public static final TagKey<Biome> IS_BADLANDS = tag("is_badlands");
      public static final TagKey<Biome> IS_BEACH = tag("is_beach");
      public static final TagKey<Biome> IS_STONY_SHORES = tag("is_stony_shores");
      public static final TagKey<Biome> IS_MUSHROOM = tag("is_mushroom");
      public static final TagKey<Biome> IS_RIVER = tag("is_river");
      public static final TagKey<Biome> IS_OCEAN = tag("is_ocean");
      public static final TagKey<Biome> IS_DEEP_OCEAN = tag("is_deep_ocean");
      public static final TagKey<Biome> IS_SHALLOW_OCEAN = tag("is_shallow_ocean");
      public static final TagKey<Biome> IS_UNDERGROUND = tag("is_underground");
      public static final TagKey<Biome> IS_CAVE = tag("is_cave");
      public static final TagKey<Biome> IS_LUSH = tag("is_lush");
      public static final TagKey<Biome> IS_MAGICAL = tag("is_magical");
      public static final TagKey<Biome> IS_RARE = tag("is_rare");
      public static final TagKey<Biome> IS_PLATEAU = tag("is_plateau");
      public static final TagKey<Biome> IS_SPOOKY = tag("is_spooky");
      public static final TagKey<Biome> IS_WASTELAND = tag("is_wasteland");
      public static final TagKey<Biome> IS_DEAD = tag("is_dead");
      public static final TagKey<Biome> IS_FLORAL = tag("is_floral");
      public static final TagKey<Biome> IS_SANDY = tag("is_sandy");
      public static final TagKey<Biome> IS_SNOWY = tag("is_snowy");
      public static final TagKey<Biome> IS_ICY = tag("is_icy");
      public static final TagKey<Biome> IS_AQUATIC = tag("is_aquatic");
      public static final TagKey<Biome> IS_AQUATIC_ICY = tag("is_aquatic_icy");
      public static final TagKey<Biome> IS_NETHER = tag("is_nether");
      public static final TagKey<Biome> IS_NETHER_FOREST = tag("is_nether_forest");
      public static final TagKey<Biome> IS_END = tag("is_end");
      public static final TagKey<Biome> IS_OUTER_END_ISLAND = tag("is_outer_end_island");

      private static TagKey<Biome> tag(String name) {
         return TagKey.create(Registries.BIOME, Identifier.fromNamespaceAndPath("c", name));
      }
   }

   public static class BlockItems {
      public static final BlockItemTagId BARRELS = tag("barrels");
      public static final BlockItemTagId BARRELS_WOODEN = tag("barrels/wooden");
      public static final BlockItemTagId BARS = tag("bars");
      public static final BlockItemTagId BARS_COPPER = tag("bars/copper");
      public static final BlockItemTagId BARS_IRON = tag("bars/iron");
      public static final BlockItemTagId BOOKSHELVES = tag("bookshelves");
      public static final BlockItemTagId BUDDING_BLOCKS = tag("budding_blocks");
      public static final BlockItemTagId BUDS = tag("buds");
      public static final BlockItemTagId CHAINS = tag("chains");
      public static final BlockItemTagId CHESTS = tag("chests");
      public static final BlockItemTagId CHESTS_ENDER = tag("chests/ender");
      public static final BlockItemTagId CHESTS_TRAPPED = tag("chests/trapped");
      public static final BlockItemTagId CHESTS_WOODEN = tag("chests/wooden");
      public static final BlockItemTagId CLUSTERS = tag("clusters");
      public static final BlockItemTagId COBBLESTONES = tag("cobblestones");
      public static final BlockItemTagId COBBLESTONES_NORMAL = tag("cobblestones/normal");
      public static final BlockItemTagId COBBLESTONES_INFESTED = tag("cobblestones/infested");
      public static final BlockItemTagId COBBLESTONES_MOSSY = tag("cobblestones/mossy");
      public static final BlockItemTagId COBBLESTONES_DEEPSLATE = tag("cobblestones/deepslate");
      public static final BlockItemTagId CONCRETES = tag("concretes");
      public static final BlockItemTagId DYED = tag("dyed");
      public static final BlockItemTagId DYED_BLACK = tag("dyed/black");
      public static final BlockItemTagId DYED_BLUE = tag("dyed/blue");
      public static final BlockItemTagId DYED_BROWN = tag("dyed/brown");
      public static final BlockItemTagId DYED_CYAN = tag("dyed/cyan");
      public static final BlockItemTagId DYED_GRAY = tag("dyed/gray");
      public static final BlockItemTagId DYED_GREEN = tag("dyed/green");
      public static final BlockItemTagId DYED_LIGHT_BLUE = tag("dyed/light_blue");
      public static final BlockItemTagId DYED_LIGHT_GRAY = tag("dyed/light_gray");
      public static final BlockItemTagId DYED_LIME = tag("dyed/lime");
      public static final BlockItemTagId DYED_MAGENTA = tag("dyed/magenta");
      public static final BlockItemTagId DYED_ORANGE = tag("dyed/orange");
      public static final BlockItemTagId DYED_PINK = tag("dyed/pink");
      public static final BlockItemTagId DYED_PURPLE = tag("dyed/purple");
      public static final BlockItemTagId DYED_RED = tag("dyed/red");
      public static final BlockItemTagId DYED_WHITE = tag("dyed/white");
      public static final BlockItemTagId DYED_YELLOW = tag("dyed/yellow");
      public static final ColorCollection<BlockItemTagId> DYED_COLORS = new ColorCollection(
         DYED_WHITE,
         DYED_ORANGE,
         DYED_MAGENTA,
         DYED_LIGHT_BLUE,
         DYED_YELLOW,
         DYED_LIME,
         DYED_PINK,
         DYED_GRAY,
         DYED_LIGHT_GRAY,
         DYED_CYAN,
         DYED_PURPLE,
         DYED_BLUE,
         DYED_BROWN,
         DYED_GREEN,
         DYED_RED,
         DYED_BLACK
      );
      public static final BlockItemTagId DYEABLE_UNDYED_SIMPLE = tag("dyeable/simple/undyed");
      public static final BlockItemTagId DYEABLE_REDYEABLE_SIMPLE = tag("dyeable/simple/redyeable");
      public static final BlockItemTagId DYEABLE_SIMPLE = tag("dyeable/simple");
      public static final BlockItemTagId DYEABLE_DYNAMIC = tag("dyeable/dynamic");
      public static final BlockItemTagId DYEABLE = tag("dyeable");
      public static final BlockItemTagId END_STONES = tag("end_stones");
      public static final BlockItemTagId FENCE_GATES = tag("fence_gates");
      public static final BlockItemTagId FENCE_GATES_WOODEN = tag("fence_gates/wooden");
      public static final BlockItemTagId FENCES = tag("fences");
      public static final BlockItemTagId FENCES_NETHER_BRICK = tag("fences/nether_brick");
      public static final BlockItemTagId FENCES_WOODEN = tag("fences/wooden");
      public static final BlockItemTagId FLOWERS_SMALL = tag("flowers/small");
      public static final BlockItemTagId FLOWERS_TALL = tag("flowers/tall");
      public static final BlockItemTagId FLOWERS = tag("flowers");
      public static final BlockItemTagId FROGLIGHTS = tag("froglights");
      public static final BlockItemTagId GLASS_BLOCKS = tag("glass_blocks");
      public static final BlockItemTagId GLASS_BLOCKS_COLORLESS = tag("glass_blocks/colorless");
      public static final BlockItemTagId GLASS_BLOCKS_CHEAP = tag("glass_blocks/cheap");
      public static final BlockItemTagId GLASS_BLOCKS_TINTED = tag("glass_blocks/tinted");
      public static final BlockItemTagId GLASS_PANES = tag("glass_panes");
      public static final BlockItemTagId GLASS_PANES_COLORLESS = tag("glass_panes/colorless");
      public static final BlockItemTagId GLAZED_TERRACOTTAS = tag("glazed_terracottas");
      public static final BlockItemTagId GRAVELS = tag("gravels");
      public static final BlockItemTagId ICE = tag("ice");
      public static final BlockItemTagId NETHERRACKS = tag("netherracks");
      public static final BlockItemTagId OBSIDIANS = tag("obsidians");
      public static final BlockItemTagId OBSIDIANS_NORMAL = tag("obsidians/normal");
      public static final BlockItemTagId OBSIDIANS_CRYING = tag("obsidians/crying");
      public static final BlockItemTagId ORE_BEARING_GROUND_DEEPSLATE = tag("ore_bearing_ground/deepslate");
      public static final BlockItemTagId ORE_BEARING_GROUND_NETHERRACK = tag("ore_bearing_ground/netherrack");
      public static final BlockItemTagId ORE_BEARING_GROUND_STONE = tag("ore_bearing_ground/stone");
      public static final BlockItemTagId ORE_RATES_DENSE = tag("ore_rates/dense");
      public static final BlockItemTagId ORE_RATES_SINGULAR = tag("ore_rates/singular");
      public static final BlockItemTagId ORE_RATES_SPARSE = tag("ore_rates/sparse");
      public static final BlockItemTagId ORES = tag("ores");
      public static final BlockItemTagId ORES_COAL = tag("ores/coal");
      public static final BlockItemTagId ORES_COPPER = tag("ores/copper");
      public static final BlockItemTagId ORES_DIAMOND = tag("ores/diamond");
      public static final BlockItemTagId ORES_EMERALD = tag("ores/emerald");
      public static final BlockItemTagId ORES_GOLD = tag("ores/gold");
      public static final BlockItemTagId ORES_IRON = tag("ores/iron");
      public static final BlockItemTagId ORES_LAPIS = tag("ores/lapis");
      public static final BlockItemTagId ORES_NETHERITE_SCRAP = tag("ores/netherite_scrap");
      public static final BlockItemTagId ORES_QUARTZ = tag("ores/quartz");
      public static final BlockItemTagId ORES_REDSTONE = tag("ores/redstone");
      public static final BlockItemTagId ORES_IN_GROUND_DEEPSLATE = tag("ores_in_ground/deepslate");
      public static final BlockItemTagId ORES_IN_GROUND_NETHERRACK = tag("ores_in_ground/netherrack");
      public static final BlockItemTagId ORES_IN_GROUND_STONE = tag("ores_in_ground/stone");
      public static final BlockItemTagId PUMPKINS = tag("pumpkins");
      public static final BlockItemTagId PUMPKINS_NORMAL = tag("pumpkins/normal");
      public static final BlockItemTagId PUMPKINS_CARVED = tag("pumpkins/carved");
      public static final BlockItemTagId PUMPKINS_JACK_O_LANTERNS = tag("pumpkins/jack_o_lanterns");
      public static final BlockItemTagId PLAYER_WORKSTATIONS_CRAFTING_TABLES = tag("player_workstations/crafting_tables");
      public static final BlockItemTagId PLAYER_WORKSTATIONS_FURNACES = tag("player_workstations/furnaces");
      public static final BlockItemTagId ROPES = tag("ropes");
      public static final BlockItemTagId SANDS = tag("sands");
      public static final BlockItemTagId SANDS_COLORLESS = tag("sands/colorless");
      public static final BlockItemTagId SANDS_RED = tag("sands/red");
      public static final BlockItemTagId SANDSTONE_BLOCKS = tag("sandstone/blocks");
      public static final BlockItemTagId SANDSTONE_SLABS = tag("sandstone/slabs");
      public static final BlockItemTagId SANDSTONE_STAIRS = tag("sandstone/stairs");
      public static final BlockItemTagId SANDSTONE_RED_BLOCKS = tag("sandstone/red_blocks");
      public static final BlockItemTagId SANDSTONE_RED_SLABS = tag("sandstone/red_slabs");
      public static final BlockItemTagId SANDSTONE_RED_STAIRS = tag("sandstone/red_stairs");
      public static final BlockItemTagId SANDSTONE_UNCOLORED_BLOCKS = tag("sandstone/uncolored_blocks");
      public static final BlockItemTagId SANDSTONE_UNCOLORED_SLABS = tag("sandstone/uncolored_slabs");
      public static final BlockItemTagId SANDSTONE_UNCOLORED_STAIRS = tag("sandstone/uncolored_stairs");
      public static final BlockItemTagId STONES = tag("stones");
      public static final BlockItemTagId STORAGE_BLOCKS = tag("storage_blocks");
      public static final BlockItemTagId STORAGE_BLOCKS_BONE_MEAL = tag("storage_blocks/bone_meal");
      public static final BlockItemTagId STORAGE_BLOCKS_COAL = tag("storage_blocks/coal");
      public static final BlockItemTagId STORAGE_BLOCKS_COPPER = tag("storage_blocks/copper");
      public static final BlockItemTagId STORAGE_BLOCKS_DIAMOND = tag("storage_blocks/diamond");
      public static final BlockItemTagId STORAGE_BLOCKS_DRIED_KELP = tag("storage_blocks/dried_kelp");
      public static final BlockItemTagId STORAGE_BLOCKS_EMERALD = tag("storage_blocks/emerald");
      public static final BlockItemTagId STORAGE_BLOCKS_GOLD = tag("storage_blocks/gold");
      public static final BlockItemTagId STORAGE_BLOCKS_IRON = tag("storage_blocks/iron");
      public static final BlockItemTagId STORAGE_BLOCKS_LAPIS = tag("storage_blocks/lapis");
      public static final BlockItemTagId STORAGE_BLOCKS_NETHERITE = tag("storage_blocks/netherite");
      public static final BlockItemTagId STORAGE_BLOCKS_RAW_COPPER = tag("storage_blocks/raw_copper");
      public static final BlockItemTagId STORAGE_BLOCKS_RAW_GOLD = tag("storage_blocks/raw_gold");
      public static final BlockItemTagId STORAGE_BLOCKS_RAW_IRON = tag("storage_blocks/raw_iron");
      public static final BlockItemTagId STORAGE_BLOCKS_REDSTONE = tag("storage_blocks/redstone");
      public static final BlockItemTagId STORAGE_BLOCKS_RESIN = tag("storage_blocks/resin");
      public static final BlockItemTagId STORAGE_BLOCKS_SLIME = tag("storage_blocks/slime");
      public static final BlockItemTagId STORAGE_BLOCKS_WHEAT = tag("storage_blocks/wheat");
      public static final BlockItemTagId OVERWORLD_NATURAL_LOGS = tag("natural_logs/overworld");
      public static final BlockItemTagId NETHER_NATURAL_LOGS = tag("natural_logs/nether");
      public static final BlockItemTagId NATURAL_LOGS = tag("natural_logs");
      public static final BlockItemTagId NATURAL_WOODS = tag("natural_woods");
      public static final BlockItemTagId STRIPPED_LOGS = tag("stripped_logs");
      public static final BlockItemTagId STRIPPED_WOODS = tag("stripped_woods");

      private static BlockItemTagId tag(String name) {
         return BlockItemTagId.create(Identifier.fromNamespaceAndPath("c", name), Identifier.fromNamespaceAndPath("c", name));
      }
   }

   public static class Blocks {
      public static final TagKey<Block> ENDERMAN_PLACE_ON_BLACKLIST = neoforgeTag("enderman_place_on_blacklist");
      public static final TagKey<Block> NEEDS_WOOD_TOOL = neoforgeTag("needs_wood_tool");
      public static final TagKey<Block> NEEDS_GOLD_TOOL = neoforgeTag("needs_gold_tool");
      public static final TagKey<Block> NEEDS_NETHERITE_TOOL = neoforgeTag("needs_netherite_tool");
      public static final TagKey<Block> HIDDEN_FROM_RECIPE_VIEWERS = tag("hidden_from_recipe_viewers");
      public static final TagKey<Block> RELOCATION_NOT_SUPPORTED = tag("relocation_not_supported");
      public static final TagKey<Block> SKULLS = tag("skulls");
      public static final TagKey<Block> VILLAGER_JOB_SITES = tag("villager_job_sites");
      public static final TagKey<Block> VILLAGER_FARMLANDS = neoforgeTag("villager_farmlands");
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> BARRELS = Tags.BlockItems.BARRELS.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> BARRELS_WOODEN = Tags.BlockItems.BARRELS_WOODEN.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> BARS = Tags.BlockItems.BARS.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> BARS_COPPER = Tags.BlockItems.BARS_COPPER.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> BARS_IRON = Tags.BlockItems.BARS_IRON.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> BOOKSHELVES = Tags.BlockItems.BOOKSHELVES.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> BUDDING_BLOCKS = Tags.BlockItems.BUDDING_BLOCKS.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> BUDS = Tags.BlockItems.BUDS.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> CHAINS = Tags.BlockItems.CHAINS.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> CHESTS = Tags.BlockItems.CHESTS.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> CHESTS_ENDER = Tags.BlockItems.CHESTS_ENDER.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> CHESTS_TRAPPED = Tags.BlockItems.CHESTS_TRAPPED.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> CHESTS_WOODEN = Tags.BlockItems.CHESTS_WOODEN.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> CLUSTERS = Tags.BlockItems.CLUSTERS.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> COBBLESTONES = Tags.BlockItems.COBBLESTONES.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> COBBLESTONES_NORMAL = Tags.BlockItems.COBBLESTONES_NORMAL.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> COBBLESTONES_INFESTED = Tags.BlockItems.COBBLESTONES_INFESTED.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> COBBLESTONES_MOSSY = Tags.BlockItems.COBBLESTONES_MOSSY.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> COBBLESTONES_DEEPSLATE = Tags.BlockItems.COBBLESTONES_DEEPSLATE.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> CONCRETES = Tags.BlockItems.CONCRETES.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> DYED = Tags.BlockItems.DYED.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> DYED_BLACK = Tags.BlockItems.DYED_BLACK.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> DYED_BLUE = Tags.BlockItems.DYED_BLUE.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> DYED_BROWN = Tags.BlockItems.DYED_BROWN.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> DYED_CYAN = Tags.BlockItems.DYED_CYAN.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> DYED_GRAY = Tags.BlockItems.DYED_GRAY.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> DYED_GREEN = Tags.BlockItems.DYED_GREEN.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> DYED_LIGHT_BLUE = Tags.BlockItems.DYED_LIGHT_BLUE.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> DYED_LIGHT_GRAY = Tags.BlockItems.DYED_LIGHT_GRAY.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> DYED_LIME = Tags.BlockItems.DYED_LIME.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> DYED_MAGENTA = Tags.BlockItems.DYED_MAGENTA.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> DYED_ORANGE = Tags.BlockItems.DYED_ORANGE.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> DYED_PINK = Tags.BlockItems.DYED_PINK.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> DYED_PURPLE = Tags.BlockItems.DYED_PURPLE.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> DYED_RED = Tags.BlockItems.DYED_RED.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> DYED_WHITE = Tags.BlockItems.DYED_WHITE.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> DYED_YELLOW = Tags.BlockItems.DYED_YELLOW.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final ColorCollection<TagKey<Block>> DYED_COLORS = Tags.BlockItems.DYED_COLORS.map(BlockItemTagId::block);
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> DYEABLE_UNDYED_SIMPLE = Tags.BlockItems.DYEABLE_UNDYED_SIMPLE.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> DYEABLE_REDYEABLE_SIMPLE = Tags.BlockItems.DYEABLE_REDYEABLE_SIMPLE.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> DYEABLE_SIMPLE = Tags.BlockItems.DYEABLE_SIMPLE.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> DYEABLE_DYNAMIC = Tags.BlockItems.DYEABLE_DYNAMIC.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> DYEABLE = Tags.BlockItems.DYEABLE.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> END_STONES = Tags.BlockItems.END_STONES.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> FENCE_GATES = Tags.BlockItems.FENCE_GATES.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> FENCE_GATES_WOODEN = Tags.BlockItems.FENCE_GATES_WOODEN.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> FENCES = Tags.BlockItems.FENCES.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> FENCES_NETHER_BRICK = Tags.BlockItems.FENCES_NETHER_BRICK.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> FENCES_WOODEN = Tags.BlockItems.FENCES_WOODEN.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> FLOWERS_SMALL = Tags.BlockItems.FLOWERS_SMALL.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> FLOWERS_TALL = Tags.BlockItems.FLOWERS_TALL.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> FLOWERS = Tags.BlockItems.FLOWERS.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> FROGLIGHTS = Tags.BlockItems.FROGLIGHTS.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> GLASS_BLOCKS = Tags.BlockItems.GLASS_BLOCKS.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> GLASS_BLOCKS_COLORLESS = Tags.BlockItems.GLASS_BLOCKS_COLORLESS.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> GLASS_BLOCKS_CHEAP = Tags.BlockItems.GLASS_BLOCKS_CHEAP.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> GLASS_BLOCKS_TINTED = Tags.BlockItems.GLASS_BLOCKS_TINTED.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> GLASS_PANES = Tags.BlockItems.GLASS_PANES.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> GLASS_PANES_COLORLESS = Tags.BlockItems.GLASS_PANES_COLORLESS.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> GLAZED_TERRACOTTAS = Tags.BlockItems.GLAZED_TERRACOTTAS.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> GRAVELS = Tags.BlockItems.GRAVELS.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> NETHERRACKS = Tags.BlockItems.NETHERRACKS.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> OBSIDIANS = Tags.BlockItems.OBSIDIANS.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> OBSIDIANS_NORMAL = Tags.BlockItems.OBSIDIANS_NORMAL.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> OBSIDIANS_CRYING = Tags.BlockItems.OBSIDIANS_CRYING.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> ORE_BEARING_GROUND_DEEPSLATE = Tags.BlockItems.ORE_BEARING_GROUND_DEEPSLATE.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> ORE_BEARING_GROUND_NETHERRACK = Tags.BlockItems.ORE_BEARING_GROUND_NETHERRACK.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> ORE_BEARING_GROUND_STONE = Tags.BlockItems.ORE_BEARING_GROUND_STONE.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> ORE_RATES_DENSE = Tags.BlockItems.ORE_RATES_DENSE.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> ORE_RATES_SINGULAR = Tags.BlockItems.ORE_RATES_SINGULAR.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> ORE_RATES_SPARSE = Tags.BlockItems.ORE_RATES_SPARSE.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> ORES = Tags.BlockItems.ORES.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> ORES_COAL = Tags.BlockItems.ORES_COAL.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> ORES_COPPER = Tags.BlockItems.ORES_COPPER.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> ORES_DIAMOND = Tags.BlockItems.ORES_DIAMOND.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> ORES_EMERALD = Tags.BlockItems.ORES_EMERALD.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> ORES_GOLD = Tags.BlockItems.ORES_GOLD.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> ORES_IRON = Tags.BlockItems.ORES_IRON.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> ORES_LAPIS = Tags.BlockItems.ORES_LAPIS.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> ORES_NETHERITE_SCRAP = Tags.BlockItems.ORES_NETHERITE_SCRAP.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> ORES_QUARTZ = Tags.BlockItems.ORES_QUARTZ.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> ORES_REDSTONE = Tags.BlockItems.ORES_REDSTONE.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> ORES_IN_GROUND_DEEPSLATE = Tags.BlockItems.ORES_IN_GROUND_DEEPSLATE.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> ORES_IN_GROUND_NETHERRACK = Tags.BlockItems.ORES_IN_GROUND_NETHERRACK.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> ORES_IN_GROUND_STONE = Tags.BlockItems.ORES_IN_GROUND_STONE.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> PUMPKINS = Tags.BlockItems.PUMPKINS.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> PUMPKINS_NORMAL = Tags.BlockItems.PUMPKINS_NORMAL.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> PUMPKINS_CARVED = Tags.BlockItems.PUMPKINS_CARVED.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> PUMPKINS_JACK_O_LANTERNS = Tags.BlockItems.PUMPKINS_JACK_O_LANTERNS.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> PLAYER_WORKSTATIONS_CRAFTING_TABLES = Tags.BlockItems.PLAYER_WORKSTATIONS_CRAFTING_TABLES.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> PLAYER_WORKSTATIONS_FURNACES = Tags.BlockItems.PLAYER_WORKSTATIONS_FURNACES.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> ROPES = Tags.BlockItems.ROPES.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> SANDS = Tags.BlockItems.SANDS.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> SANDS_COLORLESS = Tags.BlockItems.SANDS_COLORLESS.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> SANDS_RED = Tags.BlockItems.SANDS_RED.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> SANDSTONE_BLOCKS = Tags.BlockItems.SANDSTONE_BLOCKS.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> SANDSTONE_SLABS = Tags.BlockItems.SANDSTONE_SLABS.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> SANDSTONE_STAIRS = Tags.BlockItems.SANDSTONE_STAIRS.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> SANDSTONE_RED_BLOCKS = Tags.BlockItems.SANDSTONE_RED_BLOCKS.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> SANDSTONE_RED_SLABS = Tags.BlockItems.SANDSTONE_RED_SLABS.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> SANDSTONE_RED_STAIRS = Tags.BlockItems.SANDSTONE_RED_STAIRS.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> SANDSTONE_UNCOLORED_BLOCKS = Tags.BlockItems.SANDSTONE_UNCOLORED_BLOCKS.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> SANDSTONE_UNCOLORED_SLABS = Tags.BlockItems.SANDSTONE_UNCOLORED_SLABS.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> SANDSTONE_UNCOLORED_STAIRS = Tags.BlockItems.SANDSTONE_UNCOLORED_STAIRS.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> STONES = Tags.BlockItems.STONES.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> STORAGE_BLOCKS = Tags.BlockItems.STORAGE_BLOCKS.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> STORAGE_BLOCKS_BONE_MEAL = Tags.BlockItems.STORAGE_BLOCKS_BONE_MEAL.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> STORAGE_BLOCKS_COAL = Tags.BlockItems.STORAGE_BLOCKS_COAL.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> STORAGE_BLOCKS_COPPER = Tags.BlockItems.STORAGE_BLOCKS_COPPER.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> STORAGE_BLOCKS_DIAMOND = Tags.BlockItems.STORAGE_BLOCKS_DIAMOND.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> STORAGE_BLOCKS_DRIED_KELP = Tags.BlockItems.STORAGE_BLOCKS_DRIED_KELP.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> STORAGE_BLOCKS_EMERALD = Tags.BlockItems.STORAGE_BLOCKS_EMERALD.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> STORAGE_BLOCKS_GOLD = Tags.BlockItems.STORAGE_BLOCKS_GOLD.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> STORAGE_BLOCKS_IRON = Tags.BlockItems.STORAGE_BLOCKS_IRON.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> STORAGE_BLOCKS_LAPIS = Tags.BlockItems.STORAGE_BLOCKS_LAPIS.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> STORAGE_BLOCKS_NETHERITE = Tags.BlockItems.STORAGE_BLOCKS_NETHERITE.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> STORAGE_BLOCKS_RAW_COPPER = Tags.BlockItems.STORAGE_BLOCKS_RAW_COPPER.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> STORAGE_BLOCKS_RAW_GOLD = Tags.BlockItems.STORAGE_BLOCKS_RAW_GOLD.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> STORAGE_BLOCKS_RAW_IRON = Tags.BlockItems.STORAGE_BLOCKS_RAW_IRON.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> STORAGE_BLOCKS_REDSTONE = Tags.BlockItems.STORAGE_BLOCKS_REDSTONE.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> STORAGE_BLOCKS_RESIN = Tags.BlockItems.STORAGE_BLOCKS_RESIN.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> STORAGE_BLOCKS_SLIME = Tags.BlockItems.STORAGE_BLOCKS_SLIME.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> STORAGE_BLOCKS_WHEAT = Tags.BlockItems.STORAGE_BLOCKS_WHEAT.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> OVERWORLD_NATURAL_LOGS = Tags.BlockItems.OVERWORLD_NATURAL_LOGS.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> NETHER_NATURAL_LOGS = Tags.BlockItems.NETHER_NATURAL_LOGS.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> NATURAL_LOGS = Tags.BlockItems.NATURAL_LOGS.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> NATURAL_WOODS = Tags.BlockItems.NATURAL_WOODS.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> STRIPPED_LOGS = Tags.BlockItems.STRIPPED_LOGS.block();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Block> STRIPPED_WOODS = Tags.BlockItems.STRIPPED_WOODS.block();

      private static TagKey<Block> tag(String name) {
         return BlockTags.create(Identifier.fromNamespaceAndPath("c", name));
      }

      private static TagKey<Block> neoforgeTag(String name) {
         return BlockTags.create(Identifier.fromNamespaceAndPath("neoforge", name));
      }
   }

   public static class DamageTypes {
      public static final TagKey<DamageType> IS_MAGIC = neoforgeTag("is_magic");
      public static final TagKey<DamageType> IS_POISON = neoforgeTag("is_poison");
      public static final TagKey<DamageType> IS_WITHER = neoforgeTag("is_wither");
      public static final TagKey<DamageType> IS_ENVIRONMENT = neoforgeTag("is_environment");
      public static final TagKey<DamageType> IS_PHYSICAL = neoforgeTag("is_physical");
      public static final TagKey<DamageType> IS_TECHNICAL = neoforgeTag("is_technical");
      public static final TagKey<DamageType> NO_FLINCH = neoforgeTag("no_flinch");

      private static TagKey<DamageType> neoforgeTag(String name) {
         return TagKey.create(Registries.DAMAGE_TYPE, Identifier.fromNamespaceAndPath("neoforge", name));
      }
   }

   public static class Enchantments {
      public static final TagKey<Enchantment> INCREASE_BLOCK_DROPS = tag("increase_block_drops");
      public static final TagKey<Enchantment> INCREASE_ENTITY_DROPS = tag("increase_entity_drops");
      public static final TagKey<Enchantment> WEAPON_DAMAGE_ENHANCEMENTS = tag("weapon_damage_enhancements");
      public static final TagKey<Enchantment> ENTITY_SPEED_ENHANCEMENTS = tag("entity_speed_enhancements");
      public static final TagKey<Enchantment> ENTITY_AUXILIARY_MOVEMENT_ENHANCEMENTS = tag("entity_auxiliary_movement_enhancements");
      public static final TagKey<Enchantment> ENTITY_DEFENSE_ENHANCEMENTS = tag("entity_defense_enhancements");
      public static final TagKey<Enchantment> HIDDEN_FROM_RECIPE_VIEWERS = tag("hidden_from_recipe_viewers");

      private static TagKey<Enchantment> tag(String name) {
         return TagKey.create(Registries.ENCHANTMENT, Identifier.fromNamespaceAndPath("c", name));
      }
   }

   public static class EntityTypes {
      public static final TagKey<EntityType<?>> BOSSES = tag("bosses");
      public static final TagKey<EntityType<?>> MINECARTS = tag("minecarts");
      public static final TagKey<EntityType<?>> BOATS = tag("boats");
      public static final TagKey<EntityType<?>> ITEM_FRAMES = tag("item_frames");
      public static final TagKey<EntityType<?>> CAPTURING_NOT_SUPPORTED = tag("capturing_not_supported");
      public static final TagKey<EntityType<?>> TELEPORTING_NOT_SUPPORTED = tag("teleporting_not_supported");

      private static TagKey<EntityType<?>> tag(String name) {
         return TagKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath("c", name));
      }
   }

   public static class Fluids {
      public static final TagKey<Fluid> WATER = tag("water");
      public static final TagKey<Fluid> LAVA = tag("lava");
      public static final TagKey<Fluid> MILK = tag("milk");
      public static final TagKey<Fluid> GASEOUS = tag("gaseous");
      public static final TagKey<Fluid> HONEY = tag("honey");
      public static final TagKey<Fluid> EXPERIENCE = tag("experience");
      public static final TagKey<Fluid> POTION = tag("potion");
      public static final TagKey<Fluid> SUSPICIOUS_STEW = tag("suspicious_stew");
      public static final TagKey<Fluid> MUSHROOM_STEW = tag("mushroom_stew");
      public static final TagKey<Fluid> RABBIT_STEW = tag("rabbit_stew");
      public static final TagKey<Fluid> BEETROOT_SOUP = tag("beetroot_soup");
      public static final TagKey<Fluid> HIDDEN_FROM_RECIPE_VIEWERS = tag("hidden_from_recipe_viewers");

      private static TagKey<Fluid> tag(String name) {
         return FluidTags.create(Identifier.fromNamespaceAndPath("c", name));
      }
   }

   public static class Items {
      public static final TagKey<Item> ENCHANTING_FUELS = neoforgeTag("enchanting_fuels");
      public static final TagKey<Item> PIGLIN_USABLE_CROSSBOWS = neoforgeTag("piglin_usable_crossbows");
      public static final TagKey<Item> PILLAGER_USABLE_CROSSBOWS = neoforgeTag("pillager_usable_crossbows");
      public static final TagKey<Item> SKELETON_USABLE_BOWS = neoforgeTag("skeleton_usable_bows");
      public static final TagKey<Item> BONES = tag("bones");
      public static final TagKey<Item> BRICKS = tag("bricks");
      public static final TagKey<Item> BRICKS_NORMAL = tag("bricks/normal");
      public static final TagKey<Item> BRICKS_NETHER = tag("bricks/nether");
      public static final TagKey<Item> BRICKS_RESIN = tag("bricks/resin");
      public static final TagKey<Item> BUCKETS = tag("buckets");
      public static final TagKey<Item> BUCKETS_EMPTY = tag("buckets/empty");
      public static final TagKey<Item> BUCKETS_WATER = tag("buckets/water");
      public static final TagKey<Item> BUCKETS_LAVA = tag("buckets/lava");
      public static final TagKey<Item> BUCKETS_MILK = tag("buckets/milk");
      public static final TagKey<Item> BUCKETS_POWDER_SNOW = tag("buckets/powder_snow");
      public static final TagKey<Item> BUCKETS_ENTITY_WATER = tag("buckets/entity_water");
      public static final TagKey<Item> BUCKETS_ENTITY_DRY = tag("buckets/entity_dry");
      public static final TagKey<Item> CONCRETE_POWDERS = tag("concrete_powders");
      public static final TagKey<Item> CLUMPS = tag("clumps");
      public static final TagKey<Item> CLUMPS_RESIN = tag("clumps/resin");
      public static final TagKey<Item> CROPS = tag("crops");
      public static final TagKey<Item> CROPS_BEETROOT = tag("crops/beetroot");
      public static final TagKey<Item> CROPS_CACTUS = tag("crops/cactus");
      public static final TagKey<Item> CROPS_CARROT = tag("crops/carrot");
      public static final TagKey<Item> CROPS_COCOA_BEAN = tag("crops/cocoa_bean");
      public static final TagKey<Item> CROPS_MELON = tag("crops/melon");
      public static final TagKey<Item> CROPS_NETHER_WART = tag("crops/nether_wart");
      public static final TagKey<Item> CROPS_POTATO = tag("crops/potato");
      public static final TagKey<Item> CROPS_PUMPKIN = tag("crops/pumpkin");
      public static final TagKey<Item> CROPS_SUGAR_CANE = tag("crops/sugar_cane");
      public static final TagKey<Item> CROPS_WHEAT = tag("crops/wheat");
      public static final TagKey<Item> DRINKS = tag("drinks");
      public static final TagKey<Item> DRINKS_WATER = tag("drinks/water");
      public static final TagKey<Item> DRINKS_WATERY = tag("drinks/watery");
      public static final TagKey<Item> DRINKS_MILK = tag("drinks/milk");
      public static final TagKey<Item> DRINKS_HONEY = tag("drinks/honey");
      public static final TagKey<Item> DRINKS_MAGIC = tag("drinks/magic");
      public static final TagKey<Item> DRINKS_OMINOUS = tag("drinks/ominous");
      public static final TagKey<Item> DRINKS_JUICE = tag("drinks/juice");
      public static final TagKey<Item> DRINK_CONTAINING_BOTTLE = tag("drink_containing/bottle");
      public static final TagKey<Item> DRINK_CONTAINING_BUCKET = tag("drink_containing/bucket");
      public static final TagKey<Item> DUSTS = tag("dusts");
      public static final TagKey<Item> DUSTS_REDSTONE = tag("dusts/redstone");
      public static final TagKey<Item> DUSTS_GLOWSTONE = tag("dusts/glowstone");
      public static final TagKey<Item> DYES = tag("dyes");
      public static final TagKey<Item> DYES_BLACK = DyeColor.BLACK.getTag();
      public static final TagKey<Item> DYES_RED = DyeColor.RED.getTag();
      public static final TagKey<Item> DYES_GREEN = DyeColor.GREEN.getTag();
      public static final TagKey<Item> DYES_BROWN = DyeColor.BROWN.getTag();
      public static final TagKey<Item> DYES_BLUE = DyeColor.BLUE.getTag();
      public static final TagKey<Item> DYES_PURPLE = DyeColor.PURPLE.getTag();
      public static final TagKey<Item> DYES_CYAN = DyeColor.CYAN.getTag();
      public static final TagKey<Item> DYES_LIGHT_GRAY = DyeColor.LIGHT_GRAY.getTag();
      public static final TagKey<Item> DYES_GRAY = DyeColor.GRAY.getTag();
      public static final TagKey<Item> DYES_PINK = DyeColor.PINK.getTag();
      public static final TagKey<Item> DYES_LIME = DyeColor.LIME.getTag();
      public static final TagKey<Item> DYES_YELLOW = DyeColor.YELLOW.getTag();
      public static final TagKey<Item> DYES_LIGHT_BLUE = DyeColor.LIGHT_BLUE.getTag();
      public static final TagKey<Item> DYES_MAGENTA = DyeColor.MAGENTA.getTag();
      public static final TagKey<Item> DYES_ORANGE = DyeColor.ORANGE.getTag();
      public static final TagKey<Item> DYES_WHITE = DyeColor.WHITE.getTag();
      public static final ColorCollection<TagKey<Item>> DYE_COLORS = new ColorCollection(
         DYES_WHITE,
         DYES_ORANGE,
         DYES_MAGENTA,
         DYES_LIGHT_BLUE,
         DYES_YELLOW,
         DYES_LIME,
         DYES_PINK,
         DYES_GRAY,
         DYES_LIGHT_GRAY,
         DYES_CYAN,
         DYES_PURPLE,
         DYES_BLUE,
         DYES_BROWN,
         DYES_GREEN,
         DYES_RED,
         DYES_BLACK
      );
      public static final TagKey<Item> EGGS = tag("eggs");
      public static final TagKey<Item> ENDER_PEARLS = tag("ender_pearls");
      public static final TagKey<Item> FEATHERS = tag("feathers");
      public static final TagKey<Item> FERTILIZERS = tag("fertilizers");
      public static final TagKey<Item> FOODS = tag("foods");
      public static final TagKey<Item> FOODS_FRUIT = tag("foods/fruit");
      public static final TagKey<Item> FOODS_VEGETABLE = tag("foods/vegetable");
      public static final TagKey<Item> FOODS_BERRY = tag("foods/berry");
      public static final TagKey<Item> FOODS_BREAD = tag("foods/bread");
      public static final TagKey<Item> FOODS_COOKIE = tag("foods/cookie");
      public static final TagKey<Item> FOODS_DOUGH = tag("foods/dough");
      public static final TagKey<Item> FOODS_RAW_MEAT = tag("foods/raw_meat");
      public static final TagKey<Item> FOODS_COOKED_MEAT = tag("foods/cooked_meat");
      public static final TagKey<Item> FOODS_RAW_FISH = tag("foods/raw_fish");
      public static final TagKey<Item> FOODS_COOKED_FISH = tag("foods/cooked_fish");
      public static final TagKey<Item> FOODS_SOUP = tag("foods/soup");
      public static final TagKey<Item> FOODS_CANDY = tag("foods/candy");
      public static final TagKey<Item> FOODS_PIE = tag("foods/pie");
      public static final TagKey<Item> FOODS_GOLDEN = tag("foods/golden");
      public static final TagKey<Item> FOODS_EDIBLE_WHEN_PLACED = tag("foods/edible_when_placed");
      public static final TagKey<Item> FOODS_FOOD_POISONING = tag("foods/food_poisoning");
      public static final TagKey<Item> ANIMAL_FOODS = tag("animal_foods");
      public static final TagKey<Item> GEMS = tag("gems");
      public static final TagKey<Item> GEMS_DIAMOND = tag("gems/diamond");
      public static final TagKey<Item> GEMS_EMERALD = tag("gems/emerald");
      public static final TagKey<Item> GEMS_AMETHYST = tag("gems/amethyst");
      public static final TagKey<Item> GEMS_LAPIS = tag("gems/lapis");
      public static final TagKey<Item> GEMS_PRISMARINE = tag("gems/prismarine");
      public static final TagKey<Item> GEMS_QUARTZ = tag("gems/quartz");
      public static final TagKey<Item> GUNPOWDERS = tag("gunpowders");
      public static final TagKey<Item> HIDDEN_FROM_RECIPE_VIEWERS = tag("hidden_from_recipe_viewers");
      public static final TagKey<Item> INGOTS = tag("ingots");
      public static final TagKey<Item> INGOTS_COPPER = tag("ingots/copper");
      public static final TagKey<Item> INGOTS_GOLD = tag("ingots/gold");
      public static final TagKey<Item> INGOTS_IRON = tag("ingots/iron");
      public static final TagKey<Item> INGOTS_NETHERITE = tag("ingots/netherite");
      public static final TagKey<Item> LEATHERS = tag("leathers");
      public static final TagKey<Item> MUSHROOMS = tag("mushrooms");
      public static final TagKey<Item> MUSIC_DISCS = tag("music_discs");
      public static final TagKey<Item> NETHER_STARS = tag("nether_stars");
      public static final TagKey<Item> NUGGETS = tag("nuggets");
      public static final TagKey<Item> NUGGETS_GOLD = tag("nuggets/gold");
      public static final TagKey<Item> NUGGETS_IRON = tag("nuggets/iron");
      public static final TagKey<Item> NUGGETS_COPPER = tag("nuggets/copper");
      public static final TagKey<Item> POTIONS = tag("potions");
      public static final TagKey<Item> POTIONS_BOTTLE = tag("potions/bottle");
      public static final TagKey<Item> RAW_MATERIALS = tag("raw_materials");
      public static final TagKey<Item> RAW_MATERIALS_COPPER = tag("raw_materials/copper");
      public static final TagKey<Item> RAW_MATERIALS_GOLD = tag("raw_materials/gold");
      public static final TagKey<Item> RAW_MATERIALS_IRON = tag("raw_materials/iron");
      public static final TagKey<Item> RODS = tag("rods");
      public static final TagKey<Item> RODS_BLAZE = tag("rods/blaze");
      public static final TagKey<Item> RODS_BREEZE = tag("rods/breeze");
      public static final TagKey<Item> RODS_WOODEN = tag("rods/wooden");
      public static final TagKey<Item> SEEDS = tag("seeds");
      public static final TagKey<Item> SEEDS_BEETROOT = tag("seeds/beetroot");
      public static final TagKey<Item> SEEDS_MELON = tag("seeds/melon");
      public static final TagKey<Item> SEEDS_PUMPKIN = tag("seeds/pumpkin");
      public static final TagKey<Item> SEEDS_TORCHFLOWER = tag("seeds/torchflower");
      public static final TagKey<Item> SEEDS_PITCHER_PLANT = tag("seeds/pitcher_plant");
      public static final TagKey<Item> SEEDS_WHEAT = tag("seeds/wheat");
      public static final TagKey<Item> SHULKER_BOXES = tag("shulker_boxes");
      public static final TagKey<Item> SLIME_BALLS = tag("slime_balls");
      public static final TagKey<Item> STRINGS = tag("strings");
      public static final TagKey<Item> VILLAGER_JOB_SITES = tag("villager_job_sites");
      public static final TagKey<Item> TOOLS = tag("tools");
      public static final TagKey<Item> TOOLS_SHIELD = tag("tools/shield");
      public static final TagKey<Item> TOOLS_BOW = tag("tools/bow");
      public static final TagKey<Item> TOOLS_CROSSBOW = tag("tools/crossbow");
      public static final TagKey<Item> TOOLS_FISHING_ROD = tag("tools/fishing_rod");
      public static final TagKey<Item> TOOLS_TRIDENT = tag("tools/trident");
      public static final TagKey<Item> TOOLS_SHEAR = tag("tools/shear");
      public static final TagKey<Item> TOOLS_BRUSH = tag("tools/brush");
      public static final TagKey<Item> TOOLS_IGNITER = tag("tools/igniter");
      public static final TagKey<Item> TOOLS_MACE = tag("tools/mace");
      public static final TagKey<Item> TOOLS_WRENCH = tag("tools/wrench");
      public static final TagKey<Item> MELEE_WEAPON_TOOLS = tag("tools/melee_weapon");
      public static final TagKey<Item> RANGED_WEAPON_TOOLS = tag("tools/ranged_weapon");
      public static final TagKey<Item> MINING_TOOL_TOOLS = tag("tools/mining_tool");
      public static final TagKey<Item> ARMORS = tag("armors");
      public static final TagKey<Item> ARMORS_HUMANOID = tag("armors/humanoid");
      public static final TagKey<Item> ARMORS_HORSE = tag("armors/horse");
      public static final TagKey<Item> ARMORS_NAUTILUS = tag("armors/nautilus");
      public static final TagKey<Item> ARMORS_WOLF = tag("armors/wolf");
      public static final TagKey<Item> ENCHANTABLES = tag("enchantables");
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> BARRELS = Tags.BlockItems.BARRELS.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> BARRELS_WOODEN = Tags.BlockItems.BARRELS_WOODEN.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> BARS = Tags.BlockItems.BARS.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> BARS_COPPER = Tags.BlockItems.BARS_COPPER.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> BARS_IRON = Tags.BlockItems.BARS_IRON.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> BOOKSHELVES = Tags.BlockItems.BOOKSHELVES.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> BUDDING_BLOCKS = Tags.BlockItems.BUDDING_BLOCKS.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> BUDS = Tags.BlockItems.BUDS.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> CHAINS = Tags.BlockItems.CHAINS.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> CHESTS = Tags.BlockItems.CHESTS.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> CHESTS_ENDER = Tags.BlockItems.CHESTS_ENDER.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> CHESTS_TRAPPED = Tags.BlockItems.CHESTS_TRAPPED.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> CHESTS_WOODEN = Tags.BlockItems.CHESTS_WOODEN.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> COBBLESTONES = Tags.BlockItems.COBBLESTONES.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> COBBLESTONES_NORMAL = Tags.BlockItems.COBBLESTONES_NORMAL.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> COBBLESTONES_INFESTED = Tags.BlockItems.COBBLESTONES_INFESTED.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> COBBLESTONES_MOSSY = Tags.BlockItems.COBBLESTONES_MOSSY.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> COBBLESTONES_DEEPSLATE = Tags.BlockItems.COBBLESTONES_DEEPSLATE.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> CONCRETES = Tags.BlockItems.CONCRETES.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> CLUSTERS = Tags.BlockItems.CLUSTERS.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> DYED = Tags.BlockItems.DYED.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> DYED_BLACK = Tags.BlockItems.DYED_BLACK.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> DYED_BLUE = Tags.BlockItems.DYED_BLUE.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> DYED_BROWN = Tags.BlockItems.DYED_BROWN.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> DYED_CYAN = Tags.BlockItems.DYED_CYAN.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> DYED_GRAY = Tags.BlockItems.DYED_GRAY.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> DYED_GREEN = Tags.BlockItems.DYED_GREEN.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> DYED_LIGHT_BLUE = Tags.BlockItems.DYED_LIGHT_BLUE.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> DYED_LIGHT_GRAY = Tags.BlockItems.DYED_LIGHT_GRAY.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> DYED_LIME = Tags.BlockItems.DYED_LIME.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> DYED_MAGENTA = Tags.BlockItems.DYED_MAGENTA.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> DYED_ORANGE = Tags.BlockItems.DYED_ORANGE.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> DYED_PINK = Tags.BlockItems.DYED_PINK.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> DYED_PURPLE = Tags.BlockItems.DYED_PURPLE.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> DYED_RED = Tags.BlockItems.DYED_RED.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> DYED_WHITE = Tags.BlockItems.DYED_WHITE.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> DYED_YELLOW = Tags.BlockItems.DYED_YELLOW.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final ColorCollection<TagKey<Item>> DYED_COLORS = Tags.BlockItems.DYED_COLORS.map(BlockItemTagId::item);
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> DYEABLE_UNDYED_SIMPLE = Tags.BlockItems.DYEABLE_UNDYED_SIMPLE.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> DYEABLE_REDYEABLE_SIMPLE = Tags.BlockItems.DYEABLE_REDYEABLE_SIMPLE.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> DYEABLE_SIMPLE = Tags.BlockItems.DYEABLE_SIMPLE.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> DYEABLE_DYNAMIC = Tags.BlockItems.DYEABLE_DYNAMIC.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> DYEABLE = Tags.BlockItems.DYEABLE.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> END_STONES = Tags.BlockItems.END_STONES.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> FENCE_GATES = Tags.BlockItems.FENCE_GATES.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> FENCE_GATES_WOODEN = Tags.BlockItems.FENCE_GATES_WOODEN.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> FENCES = Tags.BlockItems.FENCES.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> FENCES_NETHER_BRICK = Tags.BlockItems.FENCES_NETHER_BRICK.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> FENCES_WOODEN = Tags.BlockItems.FENCES_WOODEN.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> FLOWERS_SMALL = Tags.BlockItems.FLOWERS_SMALL.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> FLOWERS_TALL = Tags.BlockItems.FLOWERS_TALL.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> FLOWERS = Tags.BlockItems.FLOWERS.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> FROGLIGHTS = Tags.BlockItems.FROGLIGHTS.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> GLASS_BLOCKS = Tags.BlockItems.GLASS_BLOCKS.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> GLASS_BLOCKS_COLORLESS = Tags.BlockItems.GLASS_BLOCKS_COLORLESS.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> GLASS_BLOCKS_CHEAP = Tags.BlockItems.GLASS_BLOCKS_CHEAP.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> GLASS_BLOCKS_TINTED = Tags.BlockItems.GLASS_BLOCKS_TINTED.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> GLASS_PANES = Tags.BlockItems.GLASS_PANES.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> GLASS_PANES_COLORLESS = Tags.BlockItems.GLASS_PANES_COLORLESS.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> GLAZED_TERRACOTTAS = Tags.BlockItems.GLAZED_TERRACOTTAS.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> GRAVELS = Tags.BlockItems.GRAVELS.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> NETHERRACKS = Tags.BlockItems.NETHERRACKS.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> OBSIDIANS = Tags.BlockItems.OBSIDIANS.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> OBSIDIANS_NORMAL = Tags.BlockItems.OBSIDIANS_NORMAL.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> OBSIDIANS_CRYING = Tags.BlockItems.OBSIDIANS_CRYING.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> ORE_BEARING_GROUND_DEEPSLATE = Tags.BlockItems.ORE_BEARING_GROUND_DEEPSLATE.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> ORE_BEARING_GROUND_NETHERRACK = Tags.BlockItems.ORE_BEARING_GROUND_NETHERRACK.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> ORE_BEARING_GROUND_STONE = Tags.BlockItems.ORE_BEARING_GROUND_STONE.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> ORE_RATES_DENSE = Tags.BlockItems.ORE_RATES_DENSE.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> ORE_RATES_SINGULAR = Tags.BlockItems.ORE_RATES_SINGULAR.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> ORE_RATES_SPARSE = Tags.BlockItems.ORE_RATES_SPARSE.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> ORES = Tags.BlockItems.ORES.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> ORES_COAL = Tags.BlockItems.ORES_COAL.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> ORES_COPPER = Tags.BlockItems.ORES_COPPER.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> ORES_DIAMOND = Tags.BlockItems.ORES_DIAMOND.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> ORES_EMERALD = Tags.BlockItems.ORES_EMERALD.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> ORES_GOLD = Tags.BlockItems.ORES_GOLD.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> ORES_IRON = Tags.BlockItems.ORES_IRON.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> ORES_LAPIS = Tags.BlockItems.ORES_LAPIS.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> ORES_NETHERITE_SCRAP = Tags.BlockItems.ORES_NETHERITE_SCRAP.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> ORES_QUARTZ = Tags.BlockItems.ORES_QUARTZ.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> ORES_REDSTONE = Tags.BlockItems.ORES_REDSTONE.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> ORES_IN_GROUND_DEEPSLATE = Tags.BlockItems.ORES_IN_GROUND_DEEPSLATE.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> ORES_IN_GROUND_NETHERRACK = Tags.BlockItems.ORES_IN_GROUND_NETHERRACK.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> ORES_IN_GROUND_STONE = Tags.BlockItems.ORES_IN_GROUND_STONE.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> PLAYER_WORKSTATIONS_CRAFTING_TABLES = Tags.BlockItems.PLAYER_WORKSTATIONS_CRAFTING_TABLES.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> PLAYER_WORKSTATIONS_FURNACES = Tags.BlockItems.PLAYER_WORKSTATIONS_FURNACES.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> PUMPKINS = Tags.BlockItems.PUMPKINS.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> PUMPKINS_NORMAL = Tags.BlockItems.PUMPKINS_NORMAL.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> PUMPKINS_CARVED = Tags.BlockItems.PUMPKINS_CARVED.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> PUMPKINS_JACK_O_LANTERNS = Tags.BlockItems.PUMPKINS_JACK_O_LANTERNS.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> ROPES = Tags.BlockItems.ROPES.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> SANDS = Tags.BlockItems.SANDS.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> SANDS_COLORLESS = Tags.BlockItems.SANDS_COLORLESS.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> SANDS_RED = Tags.BlockItems.SANDS_RED.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> SANDSTONE_BLOCKS = Tags.BlockItems.SANDSTONE_BLOCKS.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> SANDSTONE_SLABS = Tags.BlockItems.SANDSTONE_SLABS.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> SANDSTONE_STAIRS = Tags.BlockItems.SANDSTONE_STAIRS.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> SANDSTONE_RED_BLOCKS = Tags.BlockItems.SANDSTONE_RED_BLOCKS.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> SANDSTONE_RED_SLABS = Tags.BlockItems.SANDSTONE_RED_SLABS.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> SANDSTONE_RED_STAIRS = Tags.BlockItems.SANDSTONE_RED_STAIRS.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> SANDSTONE_UNCOLORED_BLOCKS = Tags.BlockItems.SANDSTONE_UNCOLORED_BLOCKS.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> SANDSTONE_UNCOLORED_SLABS = Tags.BlockItems.SANDSTONE_UNCOLORED_SLABS.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> SANDSTONE_UNCOLORED_STAIRS = Tags.BlockItems.SANDSTONE_UNCOLORED_STAIRS.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> STONES = Tags.BlockItems.STONES.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> STORAGE_BLOCKS = Tags.BlockItems.STORAGE_BLOCKS.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> STORAGE_BLOCKS_BONE_MEAL = Tags.BlockItems.STORAGE_BLOCKS_BONE_MEAL.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> STORAGE_BLOCKS_COAL = Tags.BlockItems.STORAGE_BLOCKS_COAL.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> STORAGE_BLOCKS_COPPER = Tags.BlockItems.STORAGE_BLOCKS_COPPER.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> STORAGE_BLOCKS_DIAMOND = Tags.BlockItems.STORAGE_BLOCKS_DIAMOND.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> STORAGE_BLOCKS_DRIED_KELP = Tags.BlockItems.STORAGE_BLOCKS_DRIED_KELP.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> STORAGE_BLOCKS_EMERALD = Tags.BlockItems.STORAGE_BLOCKS_EMERALD.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> STORAGE_BLOCKS_GOLD = Tags.BlockItems.STORAGE_BLOCKS_GOLD.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> STORAGE_BLOCKS_IRON = Tags.BlockItems.STORAGE_BLOCKS_IRON.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> STORAGE_BLOCKS_LAPIS = Tags.BlockItems.STORAGE_BLOCKS_LAPIS.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> STORAGE_BLOCKS_NETHERITE = Tags.BlockItems.STORAGE_BLOCKS_NETHERITE.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> STORAGE_BLOCKS_RAW_COPPER = Tags.BlockItems.STORAGE_BLOCKS_RAW_COPPER.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> STORAGE_BLOCKS_RAW_GOLD = Tags.BlockItems.STORAGE_BLOCKS_RAW_GOLD.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> STORAGE_BLOCKS_RAW_IRON = Tags.BlockItems.STORAGE_BLOCKS_RAW_IRON.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> STORAGE_BLOCKS_REDSTONE = Tags.BlockItems.STORAGE_BLOCKS_REDSTONE.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> STORAGE_BLOCKS_RESIN = Tags.BlockItems.STORAGE_BLOCKS_RESIN.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> STORAGE_BLOCKS_SLIME = Tags.BlockItems.STORAGE_BLOCKS_SLIME.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> STORAGE_BLOCKS_WHEAT = Tags.BlockItems.STORAGE_BLOCKS_WHEAT.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> OVERWORLD_NATURAL_LOGS = Tags.BlockItems.OVERWORLD_NATURAL_LOGS.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> NETHER_NATURAL_LOGS = Tags.BlockItems.NETHER_NATURAL_LOGS.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> NATURAL_LOGS = Tags.BlockItems.NATURAL_LOGS.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> NATURAL_WOODS = Tags.BlockItems.NATURAL_WOODS.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> STRIPPED_LOGS = Tags.BlockItems.STRIPPED_LOGS.item();
      @Deprecated(
         forRemoval = true,
         since = "26.3"
      )
      public static final TagKey<Item> STRIPPED_WOODS = Tags.BlockItems.STRIPPED_WOODS.item();

      private static TagKey<Item> tag(String name) {
         return ItemTags.create(Identifier.fromNamespaceAndPath("c", name));
      }

      private static TagKey<Item> neoforgeTag(String name) {
         return ItemTags.create(Identifier.fromNamespaceAndPath("neoforge", name));
      }
   }

   public static class Potions {
      public static final TagKey<Potion> HIDDEN_FROM_RECIPE_VIEWERS = tag("hidden_from_recipe_viewers");

      private static TagKey<Potion> tag(String name) {
         return TagKey.create(Registries.POTION, Identifier.fromNamespaceAndPath("c", name));
      }
   }

   public static class Structures {
      public static final TagKey<Structure> HIDDEN_FROM_DISPLAYERS = tag("hidden_from_displayers");
      public static final TagKey<Structure> HIDDEN_FROM_LOCATOR_SELECTION = tag("hidden_from_locator_selection");

      private static TagKey<Structure> tag(String name) {
         return TagKey.create(Registries.STRUCTURE, Identifier.fromNamespaceAndPath("c", name));
      }
   }

   public static class WorldClocks {
      public static final TagKey<WorldClock> IGNORES_PAUSE_COMMAND = neoforgeTag("ignores/pause_command");
      public static final TagKey<WorldClock> IGNORES_ADVANCE_TIME_RULE = neoforgeTag("ignores/advance_time_rule");

      private static TagKey<WorldClock> neoforgeTag(String name) {
         return TagKey.create(Registries.WORLD_CLOCK, Identifier.fromNamespaceAndPath("neoforge", name));
      }
   }
}
