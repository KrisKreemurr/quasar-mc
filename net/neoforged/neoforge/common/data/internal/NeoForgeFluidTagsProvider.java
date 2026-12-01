package net.neoforged.neoforge.common.data.internal;

import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.FluidTagsProvider;
import net.minecraft.world.level.material.FluidIds;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.common.Tags;

public final class NeoForgeFluidTagsProvider extends FluidTagsProvider {
   public NeoForgeFluidTagsProvider(PackOutput output, CompletableFuture<Provider> lookupProvider) {
      super(output, lookupProvider, "neoforge");
   }

   public void addTags(Provider lookupProvider) {
      this.tag(Tags.Fluids.WATER).add(FluidIds.WATER).add(FluidIds.FLOWING_WATER);
      this.tag(Tags.Fluids.LAVA).add(FluidIds.LAVA).add(FluidIds.FLOWING_LAVA);
      this.tag(Tags.Fluids.MILK).addOptional(NeoForgeMod.MILK.key()).addOptional(NeoForgeMod.FLOWING_MILK.key());
      this.tag(Tags.Fluids.GASEOUS);
      this.tag(Tags.Fluids.HONEY);
      this.tag(Tags.Fluids.EXPERIENCE);
      this.tag(Tags.Fluids.POTION);
      this.tag(Tags.Fluids.SUSPICIOUS_STEW);
      this.tag(Tags.Fluids.MUSHROOM_STEW);
      this.tag(Tags.Fluids.RABBIT_STEW);
      this.tag(Tags.Fluids.BEETROOT_SOUP);
      this.tag(Tags.Fluids.HIDDEN_FROM_RECIPE_VIEWERS);
   }
}
