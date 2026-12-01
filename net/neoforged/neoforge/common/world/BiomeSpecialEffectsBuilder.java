package net.neoforged.neoforge.common.world;

import java.util.Optional;
import net.minecraft.world.level.biome.BiomeSpecialEffects;
import net.minecraft.world.level.biome.BiomeSpecialEffects.Builder;
import net.minecraft.world.level.biome.BiomeSpecialEffects.GrassColorModifier;

public class BiomeSpecialEffectsBuilder extends Builder {
   public static BiomeSpecialEffectsBuilder copyOf(BiomeSpecialEffects baseEffects) {
      BiomeSpecialEffectsBuilder builder = create(baseEffects.waterColor());
      builder.grassColorModifier = baseEffects.grassColorModifier();
      baseEffects.foliageColorOverride().ifPresent(builder::foliageColorOverride);
      baseEffects.dryFoliageColorOverride().ifPresent(builder::dryFoliageColorOverride);
      baseEffects.grassColorOverride().ifPresent(builder::grassColorOverride);
      return builder;
   }

   public static BiomeSpecialEffectsBuilder create(int waterColor) {
      return new BiomeSpecialEffectsBuilder(waterColor);
   }

   protected BiomeSpecialEffectsBuilder(int waterColor) {
      this.waterColor(waterColor);
   }

   public BiomeSpecialEffectsBuilder foliageColorOverride(Optional<Integer> foliageColor) {
      this.foliageColorOverride = foliageColor;
      return this;
   }

   public BiomeSpecialEffectsBuilder dryFoliageColorOverride(Optional<Integer> dryFoliageColor) {
      this.dryFoliageColorOverride = dryFoliageColor;
      return this;
   }

   public BiomeSpecialEffectsBuilder grassColorOverride(Optional<Integer> grassColor) {
      this.grassColorOverride = grassColor;
      return this;
   }

   public int waterColor() {
      return this.waterColor.getAsInt();
   }

   public GrassColorModifier getGrassColorModifier() {
      return this.grassColorModifier;
   }

   public Optional<Integer> getFoliageColorOverride() {
      return this.foliageColorOverride;
   }

   public Optional<Integer> getDryFoliageColorOverride() {
      return this.dryFoliageColorOverride;
   }

   public Optional<Integer> getGrassColorOverride() {
      return this.grassColorOverride;
   }
}
