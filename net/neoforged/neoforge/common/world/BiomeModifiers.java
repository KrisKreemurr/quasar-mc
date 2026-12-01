package net.neoforged.neoforge.common.world;

import com.mojang.serialization.MapCodec;
import java.util.EnumSet;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.random.Weighted;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings.MobSpawnCost;
import net.minecraft.world.level.biome.MobSpawnSettings.SpawnerData;
import net.minecraft.world.level.levelgen.GenerationStep.Decoration;
import net.minecraft.world.level.levelgen.carver.WorldCarver;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.neoforged.neoforge.common.NeoForgeMod;

public final class BiomeModifiers {
   private BiomeModifiers() {
   }

   public record AddCarversBiomeModifier(HolderSet<Biome> biomes, HolderSet<WorldCarver> carvers) implements BiomeModifier {
      @Override
      public void modify(RegistryAccess registries, Holder<Biome> biome, BiomeModifier.Phase phase, ModifiableBiomeInfo.BiomeInfo.Builder builder) {
         if (phase == BiomeModifier.Phase.ADD && this.biomes.contains(biome)) {
            BiomeGenerationSettingsBuilder generationSettings = builder.getGenerationSettings();
            this.carvers.forEach(generationSettings::addCarver);
         }
      }

      @Override
      public MapCodec<? extends BiomeModifier> codec() {
         return NeoForgeMod.ADD_CARVERS_BIOME_MODIFIER_TYPE.get();
      }
   }

   public record AddFeaturesBiomeModifier(HolderSet<Biome> biomes, HolderSet<PlacedFeature> features, Decoration step) implements BiomeModifier {
      @Override
      public void modify(RegistryAccess registries, Holder<Biome> biome, BiomeModifier.Phase phase, ModifiableBiomeInfo.BiomeInfo.Builder builder) {
         if (phase == BiomeModifier.Phase.ADD && this.biomes.contains(biome)) {
            BiomeGenerationSettingsBuilder generationSettings = builder.getGenerationSettings();
            this.features.forEach(holder -> generationSettings.addFeature(this.step, holder));
         }
      }

      @Override
      public MapCodec<? extends BiomeModifier> codec() {
         return NeoForgeMod.ADD_FEATURES_BIOME_MODIFIER_TYPE.get();
      }
   }

   public record AddSpawnCostsBiomeModifier(HolderSet<Biome> biomes, HolderSet<EntityType<?>> entityTypes, MobSpawnCost spawnCost) implements BiomeModifier {
      @Override
      public void modify(RegistryAccess registries, Holder<Biome> biome, BiomeModifier.Phase phase, ModifiableBiomeInfo.BiomeInfo.Builder builder) {
         if (phase == BiomeModifier.Phase.ADD) {
            MobSpawnSettingsBuilder spawnBuilder = builder.getMobSpawnSettings();

            for (Holder<EntityType<?>> entityType : this.entityTypes) {
               spawnBuilder.addMobSpawnCost((EntityType)entityType.value(), this.spawnCost.charge(), this.spawnCost.energyBudget());
            }
         }
      }

      @Override
      public MapCodec<? extends BiomeModifier> codec() {
         return NeoForgeMod.ADD_SPAWN_COSTS_BIOME_MODIFIER_TYPE.get();
      }
   }

   public record AddSpawnsBiomeModifier(HolderSet<Biome> biomes, WeightedList<SpawnerData> spawners) implements BiomeModifier {
      public static BiomeModifiers.AddSpawnsBiomeModifier singleSpawn(HolderSet<Biome> biomes, Weighted<SpawnerData> spawner) {
         return new BiomeModifiers.AddSpawnsBiomeModifier(biomes, WeightedList.of(new Weighted[]{spawner}));
      }

      @Override
      public void modify(RegistryAccess registries, Holder<Biome> biome, BiomeModifier.Phase phase, ModifiableBiomeInfo.BiomeInfo.Builder builder) {
         if (phase == BiomeModifier.Phase.ADD && this.biomes.contains(biome)) {
            MobSpawnSettingsBuilder spawns = builder.getMobSpawnSettings();

            for (Weighted<SpawnerData> spawner : this.spawners.unwrap()) {
               EntityType<?> type = ((SpawnerData)spawner.value()).type();
               spawns.addSpawn(type, spawner.weight(), ((SpawnerData)spawner.value()).count());
            }
         }
      }

      @Override
      public MapCodec<? extends BiomeModifier> codec() {
         return NeoForgeMod.ADD_SPAWNS_BIOME_MODIFIER_TYPE.get();
      }
   }

   public record RemoveCarversBiomeModifier(HolderSet<Biome> biomes, HolderSet<WorldCarver> carvers) implements BiomeModifier {
      @Override
      public void modify(RegistryAccess registries, Holder<Biome> biome, BiomeModifier.Phase phase, ModifiableBiomeInfo.BiomeInfo.Builder builder) {
         if (phase == BiomeModifier.Phase.REMOVE && this.biomes.contains(biome)) {
            BiomeGenerationSettingsBuilder generationSettings = builder.getGenerationSettings();
            generationSettings.getCarvers().removeIf(this.carvers::contains);
         }
      }

      @Override
      public MapCodec<? extends BiomeModifier> codec() {
         return NeoForgeMod.REMOVE_CARVERS_BIOME_MODIFIER_TYPE.get();
      }
   }

   public record RemoveFeaturesBiomeModifier(HolderSet<Biome> biomes, HolderSet<PlacedFeature> features, Set<Decoration> steps) implements BiomeModifier {
      public static BiomeModifiers.RemoveFeaturesBiomeModifier allSteps(HolderSet<Biome> biomes, HolderSet<PlacedFeature> features) {
         return new BiomeModifiers.RemoveFeaturesBiomeModifier(biomes, features, EnumSet.allOf(Decoration.class));
      }

      @Override
      public void modify(RegistryAccess registries, Holder<Biome> biome, BiomeModifier.Phase phase, ModifiableBiomeInfo.BiomeInfo.Builder builder) {
         if (phase == BiomeModifier.Phase.REMOVE && this.biomes.contains(biome)) {
            BiomeGenerationSettingsBuilder generationSettings = builder.getGenerationSettings();

            for (Decoration step : this.steps) {
               generationSettings.getFeatures(step).removeIf(this.features::contains);
            }
         }
      }

      @Override
      public MapCodec<? extends BiomeModifier> codec() {
         return NeoForgeMod.REMOVE_FEATURES_BIOME_MODIFIER_TYPE.get();
      }
   }

   public record RemoveSpawnCostsBiomeModifier(HolderSet<Biome> biomes, HolderSet<EntityType<?>> entityTypes) implements BiomeModifier {
      @Override
      public void modify(RegistryAccess registries, Holder<Biome> biome, BiomeModifier.Phase phase, ModifiableBiomeInfo.BiomeInfo.Builder builder) {
         if (phase == BiomeModifier.Phase.REMOVE) {
            MobSpawnSettingsBuilder spawnBuilder = builder.getMobSpawnSettings();

            for (Holder<EntityType<?>> entityType : this.entityTypes) {
               spawnBuilder.removeSpawnCost((EntityType)entityType.value());
            }
         }
      }

      @Override
      public MapCodec<? extends BiomeModifier> codec() {
         return NeoForgeMod.REMOVE_SPAWN_COSTS_BIOME_MODIFIER_TYPE.get();
      }
   }

   public record RemoveSpawnsBiomeModifier(HolderSet<Biome> biomes, HolderSet<EntityType<?>> entityTypes) implements BiomeModifier {
      @Override
      public void modify(RegistryAccess registries, Holder<Biome> biome, BiomeModifier.Phase phase, ModifiableBiomeInfo.BiomeInfo.Builder builder) {
         if (phase == BiomeModifier.Phase.REMOVE && this.biomes.contains(biome)) {
            MobSpawnSettingsBuilder spawnBuilder = builder.getMobSpawnSettings();
            spawnBuilder.removeSpawns(data -> this.entityTypes.contains(BuiltInRegistries.ENTITY_TYPE.wrapAsHolder(((SpawnerData)data.value()).type())));
         }
      }

      @Override
      public MapCodec<? extends BiomeModifier> codec() {
         return NeoForgeMod.REMOVE_SPAWNS_BIOME_MODIFIER_TYPE.get();
      }
   }
}
