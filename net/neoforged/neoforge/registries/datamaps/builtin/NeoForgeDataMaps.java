package net.neoforged.neoforge.registries.datamaps.builtin;

import net.minecraft.core.component.BlockTransformer;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.registries.datamaps.AdvancedDataMapType;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.DataMapValueMerger;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

public class NeoForgeDataMaps {
   public static final DataMapType<EntityType<?>, AcceptableVillagerDistance> ACCEPTABLE_VILLAGER_DISTANCES = DataMapType.<AcceptableVillagerDistance, EntityType<?>>builder(
         id("acceptable_villager_distances"), Registries.ENTITY_TYPE, AcceptableVillagerDistance.CODEC
      )
      .synced(AcceptableVillagerDistance.DISTANCE_CODEC, false)
      .build();
   public static final DataMapType<BlockTransformer, BlockTransformAppender> BLOCK_TRANSFORM_APPENDERS = AdvancedDataMapType.builder(
         id("block_transform_appenders"), Registries.BLOCK_TRANSFORMER, BlockTransformAppender.CODEC
      )
      .synced(BlockTransformAppender.CODEC, false)
      .merger(DataMapValueMerger.wrappedListMerger(BlockTransformAppender::entries, BlockTransformAppender::new))
      .build();
   public static final DataMapType<EntityType<?>, MonsterRoomMob> MONSTER_ROOM_MOBS = DataMapType.<MonsterRoomMob, EntityType<?>>builder(
         id("monster_room_mobs"), Registries.ENTITY_TYPE, MonsterRoomMob.CODEC
      )
      .synced(MonsterRoomMob.WEIGHT_CODEC, false)
      .build();
   public static final DataMapType<Block, Oxidizable> OXIDIZABLES = DataMapType.<Oxidizable, Block>builder(
         id("oxidizables"), Registries.BLOCK, Oxidizable.CODEC
      )
      .synced(Oxidizable.CODEC, false)
      .build();
   public static final DataMapType<EntityType<?>, ParrotImitation> PARROT_IMITATIONS = DataMapType.<ParrotImitation, EntityType<?>>builder(
         id("parrot_imitations"), Registries.ENTITY_TYPE, ParrotImitation.CODEC
      )
      .synced(ParrotImitation.SOUND_CODEC, false)
      .build();
   public static final DataMapType<VillagerProfession, RaidHeroGift> RAID_HERO_GIFTS = DataMapType.<RaidHeroGift, VillagerProfession>builder(
         id("raid_hero_gifts"), Registries.VILLAGER_PROFESSION, RaidHeroGift.CODEC
      )
      .synced(RaidHeroGift.LOOT_TABLE_CODEC, false)
      .build();
   public static final DataMapType<Block, Transformable> TRANSFORMABLES = AdvancedDataMapType.builder(
         id("transformables"), Registries.BLOCK, Transformable.CODEC
      )
      .synced(Transformable.CODEC, false)
      .merger(DataMapValueMerger.wrappedMapMerger(Transformable::transformers, Transformable::new))
      .remover(Transformable.Remover.CODEC)
      .disableTagSupport(
         "A Transformable and its BlockTransformData must only target and attach to a single block to prevent duplicate transforms and support datamap removers"
      )
      .build();
   public static final DataMapType<GameEvent, VibrationFrequency> VIBRATION_FREQUENCIES = DataMapType.<VibrationFrequency, GameEvent>builder(
         id("vibration_frequencies"), Registries.GAME_EVENT, VibrationFrequency.CODEC
      )
      .synced(VibrationFrequency.FREQUENCY_CODEC, false)
      .build();
   public static final DataMapType<Item, VillagerCompostable> VILLAGER_COMPOSTABLES = DataMapType.<VillagerCompostable, Item>builder(
         id("villager_compostables"), Registries.ITEM, VillagerCompostable.CODEC
      )
      .build();
   public static final DataMapType<Biome, BiomeVillagerType> VILLAGER_TYPES = DataMapType.<BiomeVillagerType, Biome>builder(
         id("villager_types"), Registries.BIOME, BiomeVillagerType.CODEC
      )
      .synced(BiomeVillagerType.TYPE_CODEC, false)
      .build();
   public static final DataMapType<Block, Waxable> WAXABLES = DataMapType.<Waxable, Block>builder(id("waxables"), Registries.BLOCK, Waxable.CODEC)
      .synced(Waxable.CODEC, false)
      .build();
   public static final DataMapType<Block, Flammable> FLAMMABLE = DataMapType.<Flammable, Block>builder(id("flammable"), Registries.BLOCK, Flammable.CODEC)
      .synced(Flammable.CODEC, false)
      .build();

   private static Identifier id(String name) {
      return Identifier.fromNamespaceAndPath("neoforge", name);
   }

   @SubscribeEvent
   private static void register(RegisterDataMapTypesEvent event) {
      event.register(ACCEPTABLE_VILLAGER_DISTANCES);
      event.register(BLOCK_TRANSFORM_APPENDERS);
      event.register(MONSTER_ROOM_MOBS);
      event.register(OXIDIZABLES);
      event.register(PARROT_IMITATIONS);
      event.register(RAID_HERO_GIFTS);
      event.register(TRANSFORMABLES);
      event.register(VIBRATION_FREQUENCIES);
      event.register(VILLAGER_COMPOSTABLES);
      event.register(VILLAGER_TYPES);
      event.register(WAXABLES);
      event.register(FLAMMABLE);
   }
}
