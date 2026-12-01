package net.neoforged.neoforge.client.model.ao;

import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.BlockModelLighter.AdjacencyInfo;
import net.minecraft.client.renderer.block.BlockModelLighter.Cache;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

class FullFaceCalculator {
   private static final boolean DISABLE_LIGHTMAP_BLENDING_FIX = Boolean.getBoolean("neoforge.ao.disableLightmapBlendingFix");
   private static final int SHADE_VARIANTS = (Direction.values().length + 1) * 12;
   final MutableBlockPos scratchPos = new MutableBlockPos();
   private Cache cache;
   private final AoCalculatedFace[] aoFaces = new AoCalculatedFace[SHADE_VARIANTS];
   private int calculatedAoFaces;

   FullFaceCalculator() {
      for (int i = 0; i < SHADE_VARIANTS; i++) {
         this.aoFaces[i] = new AoCalculatedFace();
      }

      this.calculatedAoFaces = 0;
   }

   void startBlock(Cache cache) {
      this.calculatedAoFaces = 0;
      this.cache = cache;
   }

   AoCalculatedFace calculateFace(
      BlockAndTintGetter level, BlockState renderedState, BlockPos renderedPos, Direction direction, @Nullable Direction shadeOverride, boolean sampleOutside
   ) {
      int cacheIndex = direction.get3DDataValue();
      if (sampleOutside) {
         cacheIndex += 6;
      }

      if (shadeOverride != null) {
         cacheIndex += (shadeOverride.ordinal() + 1) * 12;
      }

      if ((this.calculatedAoFaces & 1 << cacheIndex) != 0) {
         return this.aoFaces[cacheIndex];
      } else {
         AoCalculatedFace fullFace = this.aoFaces[cacheIndex];
         this.calculateFaceUncached(fullFace, level, renderedState, renderedPos, direction, shadeOverride, sampleOutside);
         this.calculatedAoFaces |= 1 << cacheIndex;
         return fullFace;
      }
   }

   private void calculateFaceUncached(
      AoCalculatedFace out,
      BlockAndTintGetter level,
      BlockState renderedState,
      BlockPos renderedPos,
      Direction direction,
      @Nullable Direction shadeOverride,
      boolean sampleOutside
   ) {
      BlockPos samplePos = sampleOutside ? renderedPos.relative(direction) : renderedPos;
      AdjacencyInfo adjacencyInfo = AdjacencyInfo.fromFacing(direction);
      MutableBlockPos scratchPos = this.scratchPos;
      scratchPos.setWithOffset(samplePos, adjacencyInfo.corners[0]);
      BlockState sideState0 = level.getBlockState(scratchPos);
      int sideLightmap0 = this.cache.getLightCoords(sideState0, level, scratchPos);
      float sideBrightness0 = this.cache.getShadeBrightness(sideState0, level, scratchPos);
      boolean sideClear0 = sideState0.isLightPermeable();
      scratchPos.setWithOffset(samplePos, adjacencyInfo.corners[1]);
      BlockState sideState1 = level.getBlockState(scratchPos);
      int sideLightmap1 = this.cache.getLightCoords(sideState1, level, scratchPos);
      float sideBrightness1 = this.cache.getShadeBrightness(sideState1, level, scratchPos);
      boolean sideClear1 = sideState1.isLightPermeable();
      scratchPos.setWithOffset(samplePos, adjacencyInfo.corners[2]);
      BlockState sideState2 = level.getBlockState(scratchPos);
      int sideLightmap2 = this.cache.getLightCoords(sideState2, level, scratchPos);
      float sideBrightness2 = this.cache.getShadeBrightness(sideState2, level, scratchPos);
      boolean sideClear2 = sideState2.isLightPermeable();
      scratchPos.setWithOffset(samplePos, adjacencyInfo.corners[3]);
      BlockState sideState3 = level.getBlockState(scratchPos);
      int sideLightmap3 = this.cache.getLightCoords(sideState3, level, scratchPos);
      float sideBrightness3 = this.cache.getShadeBrightness(sideState3, level, scratchPos);
      boolean sideClear3 = sideState3.isLightPermeable();
      float cornerBrightness0;
      int cornerLightmap0;
      boolean cornerClear0;
      if (!sideClear2 && !sideClear0) {
         cornerBrightness0 = sideBrightness0;
         cornerLightmap0 = sideLightmap0;
         cornerClear0 = false;
      } else {
         scratchPos.setWithOffset(samplePos, adjacencyInfo.corners[0]).move(adjacencyInfo.corners[2]);
         BlockState cornerState0 = level.getBlockState(scratchPos);
         cornerBrightness0 = this.cache.getShadeBrightness(cornerState0, level, scratchPos);
         cornerLightmap0 = this.cache.getLightCoords(cornerState0, level, scratchPos);
         cornerClear0 = cornerState0.isLightPermeable();
      }

      int cornerLightmap1;
      boolean cornerClear1;
      float cornerBrightness1;
      if (!sideClear3 && !sideClear0) {
         cornerBrightness1 = sideBrightness0;
         cornerLightmap1 = sideLightmap0;
         cornerClear1 = false;
      } else {
         scratchPos.setWithOffset(samplePos, adjacencyInfo.corners[0]).move(adjacencyInfo.corners[3]);
         BlockState cornerState1 = level.getBlockState(scratchPos);
         cornerBrightness1 = this.cache.getShadeBrightness(cornerState1, level, scratchPos);
         cornerLightmap1 = this.cache.getLightCoords(cornerState1, level, scratchPos);
         cornerClear1 = cornerState1.isLightPermeable();
      }

      int cornerLightmap2;
      boolean cornerClear2;
      float cornerBrightness2;
      if (!sideClear2 && !sideClear1) {
         cornerBrightness2 = sideBrightness1;
         cornerLightmap2 = sideLightmap1;
         cornerClear2 = false;
      } else {
         scratchPos.setWithOffset(samplePos, adjacencyInfo.corners[1]).move(adjacencyInfo.corners[2]);
         BlockState cornerState2 = level.getBlockState(scratchPos);
         cornerBrightness2 = this.cache.getShadeBrightness(cornerState2, level, scratchPos);
         cornerLightmap2 = this.cache.getLightCoords(cornerState2, level, scratchPos);
         cornerClear2 = cornerState2.isLightPermeable();
      }

      int cornerLightmap3;
      boolean cornerClear3;
      float cornerBrightness3;
      if (!sideClear3 && !sideClear1) {
         cornerBrightness3 = sideBrightness1;
         cornerLightmap3 = sideLightmap1;
         cornerClear3 = false;
      } else {
         scratchPos.setWithOffset(samplePos, adjacencyInfo.corners[1]).move(adjacencyInfo.corners[3]);
         BlockState cornerState3 = level.getBlockState(scratchPos);
         cornerBrightness3 = this.cache.getShadeBrightness(cornerState3, level, scratchPos);
         cornerLightmap3 = this.cache.getLightCoords(cornerState3, level, scratchPos);
         cornerClear3 = cornerState3.isLightPermeable();
      }

      BlockState insideState = sampleOutside ? level.getBlockState(samplePos) : renderedState;
      float insideBrightness = this.cache.getShadeBrightness(insideState, level, samplePos);
      int insideLightmap = this.cache.getLightCoords(insideState, level, samplePos);
      boolean insideClear = insideState.isLightPermeable();
      CardinalLighting cardinalLighting = level.cardinalLighting();
      float levelBrightness = shadeOverride != null ? cardinalLighting.byFace(shadeOverride) : cardinalLighting.byFace(direction);
      out.brightness0 = (sideBrightness3 + sideBrightness0 + cornerBrightness1 + insideBrightness) * 0.25F * levelBrightness;
      out.brightness1 = (sideBrightness2 + sideBrightness0 + cornerBrightness0 + insideBrightness) * 0.25F * levelBrightness;
      out.brightness2 = (sideBrightness2 + sideBrightness1 + cornerBrightness2 + insideBrightness) * 0.25F * levelBrightness;
      out.brightness3 = (sideBrightness3 + sideBrightness1 + cornerBrightness3 + insideBrightness) * 0.25F * levelBrightness;
      out.lightmap0 = blend(sideLightmap3, sideLightmap0, cornerLightmap1, insideLightmap, sideClear3, sideClear0, cornerClear1, insideClear);
      out.lightmap1 = blend(sideLightmap2, sideLightmap0, cornerLightmap0, insideLightmap, sideClear2, sideClear0, cornerClear0, insideClear);
      out.lightmap2 = blend(sideLightmap2, sideLightmap1, cornerLightmap2, insideLightmap, sideClear2, sideClear1, cornerClear2, insideClear);
      out.lightmap3 = blend(sideLightmap3, sideLightmap1, cornerLightmap3, insideLightmap, sideClear3, sideClear1, cornerClear3, insideClear);
   }

   private static int blend(
      int sideLightmapA,
      int sideLightmapB,
      int cornerLightmap,
      int insideLightmap,
      boolean sideClearA,
      boolean sideClearB,
      boolean cornerClear,
      boolean insideClear
   ) {
      if (DISABLE_LIGHTMAP_BLENDING_FIX) {
         if (sideLightmapA == 0) {
            sideLightmapA = insideLightmap;
         }

         if (sideLightmapB == 0) {
            sideLightmapB = insideLightmap;
         }

         if (cornerLightmap == 0) {
            cornerLightmap = insideLightmap;
         }
      } else {
         int sideBlockA = LightCoordsUtil.smoothBlock(sideLightmapA);
         int sideBlockB = LightCoordsUtil.smoothBlock(sideLightmapB);
         int cornerBlock = LightCoordsUtil.smoothBlock(cornerLightmap);
         int insideBlock = LightCoordsUtil.smoothBlock(insideLightmap);
         int sideSkyA = LightCoordsUtil.smoothSky(sideLightmapA);
         int sideSkyB = LightCoordsUtil.smoothSky(sideLightmapB);
         int cornerSky = LightCoordsUtil.smoothSky(cornerLightmap);
         int insideSky = LightCoordsUtil.smoothSky(insideLightmap);
         int minBlock = 65536;
         int minSky = 65536;
         if (sideClearA) {
            minBlock = sideBlockA;
            minSky = sideSkyA;
         }

         if (sideClearB) {
            minBlock = Math.min(minBlock, sideBlockB);
            minSky = Math.min(minSky, sideSkyB);
         }

         if (cornerClear) {
            minBlock = Math.min(minBlock, cornerBlock);
            minSky = Math.min(minSky, cornerSky);
         }

         if (insideClear) {
            minBlock = Math.min(minBlock, insideBlock);
            minSky = Math.min(minSky, insideSky);
         }

         minBlock &= 65535;
         minSky &= 65535;
         sideLightmapA = LightCoordsUtil.smoothPack(Math.max(minBlock, sideBlockA), Math.max(minSky, sideSkyA));
         sideLightmapB = LightCoordsUtil.smoothPack(Math.max(minBlock, sideBlockB), Math.max(minSky, sideSkyB));
         cornerLightmap = LightCoordsUtil.smoothPack(Math.max(minBlock, cornerBlock), Math.max(minSky, cornerSky));
         insideLightmap = LightCoordsUtil.smoothPack(Math.max(minBlock, insideBlock), Math.max(minSky, insideSky));
      }

      return sideLightmapA + sideLightmapB + cornerLightmap + insideLightmap >> 2 & 16711935;
   }
}
