package net.neoforged.neoforge.common.world;

import com.google.gson.JsonElement;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import java.util.List;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.Holder.Reference;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.attribute.EnvironmentAttributeMap;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.attribute.EnvironmentAttributeMap.Entry;
import net.minecraft.world.attribute.modifier.MobSpawnSettingsModifier;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeGenerationSettings;
import net.minecraft.world.level.biome.BiomeSpecialEffects;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.biome.Biome.ClimateSettings;
import org.jetbrains.annotations.ApiStatus.Internal;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

public class ModifiableBiomeInfo {
   private static final Logger LOGGER = LogUtils.getLogger();
   private final ModifiableBiomeInfo.BiomeInfo originalBiomeInfo;
   @Nullable
   private ModifiableBiomeInfo.BiomeInfo modifiedBiomeInfo = null;

   public ModifiableBiomeInfo(ModifiableBiomeInfo.BiomeInfo originalBiomeInfo) {
      this.originalBiomeInfo = originalBiomeInfo;
   }

   public ModifiableBiomeInfo.BiomeInfo get() {
      return this.modifiedBiomeInfo == null ? this.originalBiomeInfo : this.modifiedBiomeInfo;
   }

   public ModifiableBiomeInfo.BiomeInfo getOriginalBiomeInfo() {
      return this.originalBiomeInfo;
   }

   @Nullable
   public ModifiableBiomeInfo.BiomeInfo getModifiedBiomeInfo() {
      return this.modifiedBiomeInfo;
   }

   @Internal
   public boolean applyBiomeModifiers(Reference<Biome> biome, List<BiomeModifier> biomeModifiers, RegistryAccess registryAccess) {
      if (this.modifiedBiomeInfo != null) {
         return true;
      } else {
         ModifiableBiomeInfo.BiomeInfo original = this.getOriginalBiomeInfo();
         ModifiableBiomeInfo.BiomeInfo.Builder builder = ModifiableBiomeInfo.BiomeInfo.Builder.copyOf(biome.key(), original);

         for (BiomeModifier.Phase phase : BiomeModifier.Phase.values()) {
            for (BiomeModifier modifier : biomeModifiers) {
               modifier.modify(registryAccess, biome, phase, builder);
            }
         }

         DynamicOps<JsonElement> ops = RegistryOps.create(JsonOps.INSTANCE, registryAccess);
         JsonElement originalJson = (JsonElement)Biome.NETWORK_CODEC.encodeStart(ops, (Biome)biome.value()).result().orElse(null);
         this.modifiedBiomeInfo = builder.build();
         JsonElement modifiedJson = (JsonElement)Biome.NETWORK_CODEC.encodeStart(ops, (Biome)biome.value()).result().orElse(null);
         if (originalJson != null && modifiedJson != null) {
            return !originalJson.equals(modifiedJson);
         } else {
            LOGGER.warn("Failed to determine whether biome {} was modified", biome);
            return true;
         }
      }
   }

   public record BiomeInfo(
      ClimateSettings climateSettings, EnvironmentAttributeMap attributes, BiomeSpecialEffects effects, BiomeGenerationSettings generationSettings
   ) {
      public static class Builder {
         private final ClimateSettingsBuilder climateSettings;
         private final EnvironmentAttributeMapBuilder attributes;
         private final boolean canModifySpawnSettings;
         private final MobSpawnSettingsBuilder mobSpawnSettings;
         private final BiomeSpecialEffectsBuilder effects;
         private final BiomeGenerationSettingsBuilder generationSettings;

         public static ModifiableBiomeInfo.BiomeInfo.Builder copyOf(ResourceKey<Biome> biomeKey, ModifiableBiomeInfo.BiomeInfo original) {
            ClimateSettingsBuilder climateBuilder = ClimateSettingsBuilder.copyOf(original.climateSettings());
            EnvironmentAttributeMapBuilder attributesBuilder = EnvironmentAttributeMapBuilder.copyOf(original.attributes());
            BiomeSpecialEffectsBuilder effectsBuilder = BiomeSpecialEffectsBuilder.copyOf(original.effects());
            BiomeGenerationSettingsBuilder generationBuilder = new BiomeGenerationSettingsBuilder(original.generationSettings());
            return new ModifiableBiomeInfo.BiomeInfo.Builder(biomeKey, climateBuilder, attributesBuilder, effectsBuilder, generationBuilder);
         }

         private Builder(
            ResourceKey<Biome> biomeKey,
            ClimateSettingsBuilder climateSettings,
            EnvironmentAttributeMapBuilder attributes,
            BiomeSpecialEffectsBuilder effects,
            BiomeGenerationSettingsBuilder generationSettings
         ) {
            this.climateSettings = climateSettings;
            this.attributes = attributes;
            Entry<MobSpawnSettings, ?> entry = attributes.get(EnvironmentAttributes.NATURAL_MOB_SPAWNS);
            this.canModifySpawnSettings = entry == null || entry.modifier() == MobSpawnSettingsModifier.overlay();
            if (!this.canModifySpawnSettings) {
               ModifiableBiomeInfo.LOGGER.warn("Cannot modify spawn settings of biome {}, found unexpected attribute modifier {}", biomeKey, entry.modifier());
            }

            if (entry != null && this.canModifySpawnSettings) {
               this.mobSpawnSettings = new MobSpawnSettingsBuilder((MobSpawnSettings)entry.argument());
            } else {
               this.mobSpawnSettings = new MobSpawnSettingsBuilder(MobSpawnSettings.EMPTY);
            }

            this.effects = effects;
            this.generationSettings = generationSettings;
         }

         public ModifiableBiomeInfo.BiomeInfo build() {
            if (this.canModifySpawnSettings) {
               this.attributes.modify(EnvironmentAttributes.NATURAL_MOB_SPAWNS, MobSpawnSettingsModifier.overlay(), this.mobSpawnSettings.build());
            }

            return new ModifiableBiomeInfo.BiomeInfo(
               this.climateSettings.build(), this.attributes.build(), this.effects.build(), this.generationSettings.build()
            );
         }

         public ClimateSettingsBuilder getClimateSettings() {
            return this.climateSettings;
         }

         public EnvironmentAttributeMapBuilder getAttributes() {
            return this.attributes;
         }

         public BiomeSpecialEffectsBuilder getSpecialEffects() {
            return this.effects;
         }

         public BiomeGenerationSettingsBuilder getGenerationSettings() {
            return this.generationSettings;
         }

         public MobSpawnSettingsBuilder getMobSpawnSettings() {
            return this.mobSpawnSettings;
         }
      }
   }
}
