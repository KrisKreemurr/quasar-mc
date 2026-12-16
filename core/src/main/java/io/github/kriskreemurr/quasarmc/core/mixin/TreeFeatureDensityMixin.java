package io.github.kriskreemurr.quasarmc.core.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.TreeFeature;

import io.github.kriskreemurr.quasarmc.core.world.TreeDensity;

/** Quasar MC tree density: skip some trees in dense biomes during world generation (see TreeDensity). */
@Mixin(TreeFeature.class)
public abstract class TreeFeatureDensityMixin {
    @Inject(method = "place", at = @At("HEAD"), cancellable = true)
    private void quasar$thinTrees(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin,
                                  CallbackInfoReturnable<Boolean> cir) {
        if (TreeDensity.skip(level, origin)) cir.setReturnValue(false);
    }
}
