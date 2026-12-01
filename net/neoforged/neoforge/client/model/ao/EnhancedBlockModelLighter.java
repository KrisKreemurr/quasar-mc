package net.neoforged.neoforge.client.model.ao;

import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.logging.LogUtils;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.BlockModelLighter;
import net.minecraft.client.renderer.block.BlockModelLighter.SizeInfo;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.config.NeoForgeClientConfig;
import net.neoforged.neoforge.client.model.quad.BakedNormals;
import org.joml.Vector3fc;
import org.slf4j.Logger;

public class EnhancedBlockModelLighter extends BlockModelLighter {
   private static final boolean COMPARE_WITH_VANILLA = Boolean.getBoolean("neoforge.ao.compareWithVanilla");
   private static final Logger LOGGER = LogUtils.getLogger();
   private static final ThreadLocal<EnhancedBlockModelLighter.AoObjectCache> AO_OBJECT_CACHE = ThreadLocal.withInitial(
      () -> new EnhancedBlockModelLighter.AoObjectCache(new FullFaceCalculator(), new float[4])
   );
   private final FullFaceCalculator calculator;
   private final float[] weights;
   private static final float AO_EPS = 1.0E-4F;
   private static final float AVERAGE_WEIGHT = 0.75F;
   private static final float MAX_WEIGHT = 0.25F;

   public static BlockModelLighter newInstance() {
      return (BlockModelLighter)(NeoForgeClientConfig.INSTANCE.enhancedLighting.getAsBoolean() ? new EnhancedBlockModelLighter() : new BlockModelLighter());
   }

   public EnhancedBlockModelLighter() {
      EnhancedBlockModelLighter.AoObjectCache cache = AO_OBJECT_CACHE.get();
      this.calculator = cache.calculator;
      this.weights = cache.weights;
   }

   public void reset() {
      this.calculator.startBlock(this.cache);
   }

   public void prepareQuadAmbientOcclusion(BlockAndTintGetter level, BlockState state, BlockPos pos, BakedQuad quad, QuadInstance outputInstance) {
      this.prepareQuadShape(level, state, pos, quad, true);
      Direction direction = quad.direction();

      boolean isAxisAligned = switch (direction) {
         case DOWN, UP -> this.faceShape[SizeInfo.DOWN.index] == this.faceShape[SizeInfo.UP.index];
         case NORTH, SOUTH -> this.faceShape[SizeInfo.NORTH.index] == this.faceShape[SizeInfo.SOUTH.index];
         case WEST, EAST -> this.faceShape[SizeInfo.WEST.index] == this.faceShape[SizeInfo.EAST.index];
         default -> throw new MatchException(null, null);
      };
      if (isAxisAligned) {
         this.calculateAxisAligned(level, state, pos, direction, quad, outputInstance);
      } else {
         this.calculateIrregular(level, state, pos, quad, outputInstance);
      }
   }

   private void calculateAxisAligned(BlockAndTintGetter level, BlockState state, BlockPos pos, Direction direction, BakedQuad quad, QuadInstance outputInstance) {
      AoCalculatedFace fullFace = this.calculator.calculateFace(level, state, pos, direction, quad.materialInfo().shadeDirectionOverride(), this.faceCubic);
      AoFace aoFace = AoFace.fromDirection(direction);
      float[] weights = this.weights;

      for (int vertex = 0; vertex < 4; vertex++) {
         Vector3fc vertPos = quad.position(vertex);
         aoFace.computeCornerWeights(weights, vertPos.x(), vertPos.y(), vertPos.z());
         outputInstance.setColor(vertex, ARGB.gray(interpolateBrightness(fullFace, weights)));
         outputInstance.setLightCoords(vertex, interpolateLightmap(fullFace, weights));
      }

      if (COMPARE_WITH_VANILLA) {
         QuadInstance vanilla = new QuadInstance();
         super.prepareQuadAmbientOcclusion(level, state, pos, quad, vanilla);

         for (int vertex = 0; vertex < 4; vertex++) {
            if (!Mth.equal(vanilla.getColor(vertex), outputInstance.getColor(vertex))
               || vanilla.getLightCoords(vertex) != outputInstance.getLightCoords(vertex)) {
               LOGGER.warn(
                  "Emulated vanilla AO differs from actual AO at vertex {} of face {}, while lighting {}@{}\nVanilla: lightmap = {}, brightness = {}\nEmulated: lightmap = {}, brightness = {}\n",
                  new Object[]{
                     vertex,
                     direction,
                     state.getBlock(),
                     pos,
                     Integer.toHexString(vanilla.getLightCoords(vertex)),
                     Integer.toHexString(vanilla.getColor(vertex)),
                     Integer.toHexString(outputInstance.getLightCoords(vertex)),
                     Integer.toHexString(outputInstance.getColor(vertex))
                  }
               );
               break;
            }
         }
      }
   }

   private void calculateIrregular(BlockAndTintGetter level, BlockState state, BlockPos pos, BakedQuad quad, QuadInstance outputInstance) {
      Direction shadeOverride = quad.materialInfo().shadeDirectionOverride();
      int quadNormal = -1;

      for (int vertex = 0; vertex < 4; vertex++) {
         int normal = quad.bakedNormals().normal(vertex);
         if (BakedNormals.isUnspecified(normal)) {
            if (quadNormal == -1) {
               quadNormal = BakedNormals.computeQuadNormal(quad.position0(), quad.position1(), quad.position2(), quad.position3());
            }

            normal = quadNormal;
         }

         float weightedBrightness = 0.0F;
         int weightedLightmap = 0;
         float maxBrightness = 0.0F;
         int maxLightmap = 0;

         for (int axis = 0; axis < 3; axis++) {
            float normalComponent = BakedNormals.unpackComponent(normal, axis);
            if (normalComponent != 0.0F) {
               Direction direction = switch (axis) {
                  case 0 -> normalComponent > 0.0F ? Direction.EAST : Direction.WEST;
                  case 1 -> normalComponent > 0.0F ? Direction.UP : Direction.DOWN;
                  case 2 -> normalComponent > 0.0F ? Direction.SOUTH : Direction.NORTH;
                  default -> throw new AssertionError();
               };
               AoFace aoFace = AoFace.fromDirection(direction);
               Vector3fc vertPos = quad.position(vertex);
               float depth = aoFace.computeDepth(vertPos.x(), vertPos.y(), vertPos.z());
               boolean sampleOutside = depth < 1.0E-4F || state.isCollisionShapeFullBlock(level, pos);
               AoCalculatedFace fullFace = this.calculator.calculateFace(level, state, pos, direction, shadeOverride, sampleOutside);
               float[] weights = this.weights;
               aoFace.computeCornerWeights(weights, vertPos.x(), vertPos.y(), vertPos.z());
               float brightness = interpolateBrightness(fullFace, weights);
               int lightmap = interpolateLightmap(fullFace, weights);
               float axisWeight = normalComponent * normalComponent;
               weightedBrightness += brightness * axisWeight;
               weightedLightmap = lerpLightmap(weightedLightmap, 1.0F, lightmap, axisWeight);
               maxBrightness = Math.max(maxBrightness, brightness);
               maxLightmap = maxLightmap(maxLightmap, lightmap);
            }
         }

         outputInstance.setColor(vertex, ARGB.gray(Math.clamp(weightedBrightness * 0.75F + maxBrightness * 0.25F, 0.0F, 1.0F)));
         outputInstance.setLightCoords(vertex, lerpLightmap(weightedLightmap, 0.75F, maxLightmap, 0.25F));
      }
   }

   public void prepareQuadFlat(BlockAndTintGetter level, BlockState state, BlockPos pos, int lightCoords, BakedQuad quad, QuadInstance outputInstance) {
      if (quad.materialInfo().shadeDirectionOverride() != null) {
         super.prepareQuadFlat(level, state, pos, lightCoords, quad, outputInstance);
      } else {
         if (lightCoords == -1) {
            this.prepareQuadShape(level, state, pos, quad, false);
            BlockPos lightPos = (BlockPos)(this.faceCubic ? this.scratchPos.setWithOffset(pos, quad.direction()) : pos);
            outputInstance.setLightCoords(this.cache.getLightCoords(state, level, lightPos));
         } else {
            outputInstance.setLightCoords(lightCoords);
         }

         CardinalLighting cardinalLighting = level.cardinalLighting();
         int quadNormal = -1;

         for (int vertex = 0; vertex < 4; vertex++) {
            int normal = quad.bakedNormals().normal(vertex);
            if (BakedNormals.isUnspecified(normal)) {
               if (quadNormal == -1) {
                  quadNormal = BakedNormals.computeQuadNormal(quad.position0(), quad.position1(), quad.position2(), quad.position3());
               }

               normal = quadNormal;
            }

            float weightedBrightness = 0.0F;

            for (int axis = 0; axis < 3; axis++) {
               float normalComponent = BakedNormals.unpackComponent(normal, axis);
               if (normalComponent != 0.0F) {
                  Direction direction = switch (axis) {
                     case 0 -> normalComponent > 0.0F ? Direction.EAST : Direction.WEST;
                     case 1 -> normalComponent > 0.0F ? Direction.UP : Direction.DOWN;
                     case 2 -> normalComponent > 0.0F ? Direction.SOUTH : Direction.NORTH;
                     default -> throw new AssertionError();
                  };
                  float axisWeight = normalComponent * normalComponent;
                  weightedBrightness += cardinalLighting.byFace(direction) * axisWeight;
               }
            }

            outputInstance.setColor(vertex, ARGB.gray(Math.min(weightedBrightness, 1.0F)));
         }
      }
   }

   private static float interpolateBrightness(AoCalculatedFace in, float[] weights) {
      return Math.clamp(in.brightness0 * weights[0] + in.brightness1 * weights[1] + in.brightness2 * weights[2] + in.brightness3 * weights[3], 0.0F, 1.0F);
   }

   private static int interpolateLightmap(AoCalculatedFace in, float[] weights) {
      return LightCoordsUtil.smoothWeightedBlend(in.lightmap0, in.lightmap1, in.lightmap2, in.lightmap3, weights[0], weights[1], weights[2], weights[3]);
   }

   private static int lerpLightmap(int lightmap1, float w1, int lightmap2, float w2) {
      int block1 = LightCoordsUtil.smoothBlock(lightmap1);
      int block2 = LightCoordsUtil.smoothBlock(lightmap2);
      int block = 0xFF & Math.round(block1 * w1 + block2 * w2);
      int sky1 = LightCoordsUtil.smoothSky(lightmap1);
      int sky2 = LightCoordsUtil.smoothSky(lightmap2);
      int sky = 0xFF & Math.round(sky1 * w1 + sky2 * w2);
      return LightCoordsUtil.smoothPack(block, sky);
   }

   static int maxLightmap(int lightmap1, int lightmap2) {
      return LightCoordsUtil.smoothPack(
         Math.max(LightCoordsUtil.smoothBlock(lightmap1), LightCoordsUtil.smoothBlock(lightmap2)),
         Math.max(LightCoordsUtil.smoothSky(lightmap1), LightCoordsUtil.smoothSky(lightmap2))
      );
   }

   private record AoObjectCache(FullFaceCalculator calculator, float[] weights) {
   }
}
