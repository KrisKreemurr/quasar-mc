package net.neoforged.neoforge.event.level;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.neoforged.bus.api.ICancellableEvent;
import org.jspecify.annotations.Nullable;

public class BlockGrowFeatureEvent extends LevelEvent implements ICancellableEvent {
   private final RandomSource rand;
   private final BlockPos pos;
   @Nullable
   private Holder<Feature> feature;

   public BlockGrowFeatureEvent(LevelAccessor level, RandomSource rand, BlockPos pos, @Nullable Holder<Feature> feature) {
      super(level);
      this.rand = rand;
      this.pos = pos;
      this.feature = feature;
   }

   public RandomSource getRandom() {
      return this.rand;
   }

   public BlockPos getPos() {
      return this.pos;
   }

   @Nullable
   public Holder<Feature> getFeature() {
      return this.feature;
   }

   public void setFeature(@Nullable Holder<Feature> feature) {
      this.feature = feature;
   }

   public void setFeature(ResourceKey<Feature> featureKey) {
      this.feature = (Holder<Feature>)this.getLevel().registryAccess().lookupOrThrow(Registries.FEATURE).get(featureKey).orElse(null);
   }

   public void setCanceled(boolean canceled) {
      super.setCanceled(canceled);
   }
}
