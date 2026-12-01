package net.neoforged.neoforge.common.data.internal;

import com.google.common.collect.BiMap;
import com.google.common.collect.ImmutableMap;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Reference2IntMap;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.behavior.GiveGiftToHero;
import net.minecraft.world.entity.ai.behavior.WorkAtComposter;
import net.minecraft.world.entity.ai.sensing.VillagerHostilesSensor;
import net.minecraft.world.entity.animal.parrot.Parrot;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.npc.villager.VillagerType;
import net.minecraft.world.item.HoneycombItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.vibrations.VibrationSystem;
import net.minecraft.world.level.levelgen.feature.MonsterRoomFeature;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.fml.util.ObfuscationReflectionHelper;
import net.neoforged.neoforge.common.data.DataMapProvider;
import net.neoforged.neoforge.registries.datamaps.builtin.AcceptableVillagerDistance;
import net.neoforged.neoforge.registries.datamaps.builtin.BiomeVillagerType;
import net.neoforged.neoforge.registries.datamaps.builtin.Flammable;
import net.neoforged.neoforge.registries.datamaps.builtin.MonsterRoomMob;
import net.neoforged.neoforge.registries.datamaps.builtin.NeoForgeDataMaps;
import net.neoforged.neoforge.registries.datamaps.builtin.Oxidizable;
import net.neoforged.neoforge.registries.datamaps.builtin.ParrotImitation;
import net.neoforged.neoforge.registries.datamaps.builtin.RaidHeroGift;
import net.neoforged.neoforge.registries.datamaps.builtin.VibrationFrequency;
import net.neoforged.neoforge.registries.datamaps.builtin.VillagerCompostable;
import net.neoforged.neoforge.registries.datamaps.builtin.Waxable;

public class NeoForgeDataMapsProvider extends DataMapProvider {
   public NeoForgeDataMapsProvider(PackOutput packOutput, CompletableFuture<Provider> lookupProvider) {
      super(packOutput, lookupProvider);
   }

   @Override
   protected void gather(Provider provider) {
      DataMapProvider.Builder<BiomeVillagerType, Biome> biomeVillagers = this.builder(NeoForgeDataMaps.VILLAGER_TYPES);
      ((Map)ObfuscationReflectionHelper.getPrivateValue(VillagerType.class, null, "BY_BIOME"))
         .forEach((biome, type) -> biomeVillagers.add((ResourceKey<Biome>)biome, new BiomeVillagerType((ResourceKey<VillagerType>)type), false));
      DataMapProvider.Builder<AcceptableVillagerDistance, EntityType<?>> acceptableVillagerDistances = this.builder(
         NeoForgeDataMaps.ACCEPTABLE_VILLAGER_DISTANCES
      );
      ((ImmutableMap)ObfuscationReflectionHelper.getPrivateValue(VillagerHostilesSensor.class, null, "ACCEPTABLE_DISTANCE_FROM_HOSTILES"))
         .forEach(
            (entityType, distance) -> acceptableVillagerDistances.add(
               BuiltInRegistries.ENTITY_TYPE.getKey(entityType), new AcceptableVillagerDistance(distance), false
            )
         );
      DataMapProvider.Builder<VibrationFrequency, GameEvent> vibrationFrequencies = this.builder(NeoForgeDataMaps.VIBRATION_FREQUENCIES);
      ((Reference2IntMap)VibrationSystem.VIBRATION_FREQUENCY_FOR_EVENT)
         .forEach((event, frequency) -> vibrationFrequencies.add(event, new VibrationFrequency(frequency), false));
      DataMapProvider.Builder<ParrotImitation, EntityType<?>> imitations = this.builder(NeoForgeDataMaps.PARROT_IMITATIONS);
      ((Map)ObfuscationReflectionHelper.getPrivateValue(Parrot.class, null, "MOB_SOUND_MAP"))
         .forEach((type, sound) -> imitations.add(type.builtInRegistryHolder(), new ParrotImitation(sound), false));
      DataMapProvider.Builder<RaidHeroGift, VillagerProfession> raidHeroGifts = this.builder(NeoForgeDataMaps.RAID_HERO_GIFTS);
      ((Map)ObfuscationReflectionHelper.getPrivateValue(GiveGiftToHero.class, null, "GIFTS"))
         .forEach(
            (type, lootTable) -> raidHeroGifts.add(
               BuiltInRegistries.VILLAGER_PROFESSION.getOrThrow(type), new RaidHeroGift((ResourceKey<LootTable>)lootTable), false
            )
         );
      DataMapProvider.Builder<MonsterRoomMob, EntityType<?>> monsterRoomMobs = this.builder(NeoForgeDataMaps.MONSTER_ROOM_MOBS);
      Arrays.stream((EntityType[])ObfuscationReflectionHelper.getPrivateValue(MonsterRoomFeature.class, null, "MOBS"))
         .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()))
         .forEach((type, weight) -> monsterRoomMobs.add(BuiltInRegistries.ENTITY_TYPE.wrapAsHolder(type), new MonsterRoomMob((int)(weight * 100L)), false));
      DataMapProvider.Builder<Oxidizable, Block> oxidizables = this.builder(NeoForgeDataMaps.OXIDIZABLES);
      ((BiMap)WeatheringCopper.NEXT_BY_BLOCK.get()).forEach((now, after) -> oxidizables.add(now.builtInRegistryHolder(), new Oxidizable(after, false), false));
      DataMapProvider.Builder<VillagerCompostable, Item> compostables = this.builder(NeoForgeDataMaps.VILLAGER_COMPOSTABLES);
      List<Item> villagerCompostables = (List<Item>)ObfuscationReflectionHelper.getPrivateValue(WorkAtComposter.class, null, "COMPOSTABLE_ITEMS");
      villagerCompostables.forEach(item -> compostables.add(item.builtInRegistryHolder(), new VillagerCompostable(true), false));
      DataMapProvider.Builder<Waxable, Block> waxables = this.builder(NeoForgeDataMaps.WAXABLES);
      ((BiMap)HoneycombItem.WAXABLES.get()).forEach((now, after) -> waxables.add(now.builtInRegistryHolder(), new Waxable(after, false), false));
      DataMapProvider.Builder<Flammable, Block> flammables = this.builder(NeoForgeDataMaps.FLAMMABLE);
      FireBlock fire = (FireBlock)Blocks.FIRE;
      Object2IntMap<Block> igniteOdds = (Object2IntMap<Block>)ObfuscationReflectionHelper.getPrivateValue(FireBlock.class, fire, "igniteOdds");
      Object2IntMap<Block> burnOdds = (Object2IntMap<Block>)ObfuscationReflectionHelper.getPrivateValue(FireBlock.class, fire, "burnOdds");
      igniteOdds.forEach((block, value) -> {
         int burnOddsValue = burnOdds.getOrDefault(block, 0);
         flammables.add(block.builtInRegistryHolder(), new Flammable(value, burnOddsValue), false);
      });
   }
}
