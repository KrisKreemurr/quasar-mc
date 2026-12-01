package net.neoforged.neoforge.common.world;

import java.util.Collections;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.util.random.Weighted;
import net.minecraft.util.random.WeightedList.Builder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.biome.MobSpawnSettings.MobSpawnCost;
import net.minecraft.world.level.biome.MobSpawnSettings.SpawnerData;
import org.jspecify.annotations.Nullable;

public class MobSpawnSettingsBuilder extends net.minecraft.world.level.biome.MobSpawnSettings.Builder {
   private final Set<MobCategory> typesView = Collections.unmodifiableSet(this.spawnsByCategory.keySet());
   private final Set<EntityType<?>> costView = Collections.unmodifiableSet(this.mobSpawnCosts.keySet());

   public MobSpawnSettingsBuilder(MobSpawnSettings orig) {
      orig.definedCategories().forEach(k -> this.forCategory(k).addAll(orig.getMobsInCategory(k)));
      this.mobSpawnCosts.putAll(orig.allSpawnCosts());
   }

   public Set<MobCategory> getSpawnerTypes() {
      return this.typesView;
   }

   @Nullable
   public Builder<SpawnerData> getSpawner(MobCategory type) {
      return (Builder<SpawnerData>)this.spawnsByCategory.get(type);
   }

   public Set<EntityType<?>> getEntityTypes() {
      return this.costView;
   }

   @Nullable
   public MobSpawnCost getCost(EntityType<?> type) {
      return (MobSpawnCost)this.mobSpawnCosts.get(type);
   }

   public MobSpawnSettingsBuilder disablePlayerSpawn() {
      return this;
   }

   public MobSpawnSettingsBuilder removeSpawns(Predicate<Weighted<SpawnerData>> filter) {
      for (Builder<SpawnerData> list : this.spawnsByCategory.values()) {
         list.removeIf(filter);
      }

      return this;
   }

   public MobSpawnSettingsBuilder removeSpawnCost(EntityType<?>... entityTypes) {
      for (EntityType<?> entityType : entityTypes) {
         this.mobSpawnCosts.remove(entityType);
      }

      return this;
   }
}
