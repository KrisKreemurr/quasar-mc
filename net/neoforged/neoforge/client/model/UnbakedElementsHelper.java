package net.neoforged.neoforge.client.model;

import com.mojang.math.Quadrant;
import com.mojang.math.Transformation;
import java.util.BitSet;
import java.util.List;
import java.util.function.Function;
import java.util.function.UnaryOperator;
import net.minecraft.client.renderer.block.dispatch.ModelState;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelBaker.Interner;
import net.minecraft.client.resources.model.cuboid.CuboidModelElement;
import net.minecraft.client.resources.model.cuboid.FaceBakery;
import net.minecraft.client.resources.model.cuboid.ItemModelGenerator;
import net.minecraft.client.resources.model.cuboid.CuboidFace.UVs;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.client.resources.model.geometry.BakedQuad.MaterialInfo;
import net.minecraft.client.resources.model.geometry.QuadCollection.Builder;
import net.minecraft.client.resources.model.sprite.Material.Baked;
import net.minecraft.core.Direction;
import org.joml.Vector3f;

public final class UnbakedElementsHelper {
   private UnbakedElementsHelper() {
   }

   public static QuadCollection bakeItemMaskQuads(ModelBaker baker, int layerIndex, Baked maskMaterial, Baked outputMaterial, ModelState modelState) {
      return bakeItemMaskQuads(baker, layerIndex, maskMaterial, outputMaterial, modelState, ExtraFaceData.DEFAULT);
   }

   public static QuadCollection bakeItemMaskQuads(
      ModelBaker baker, int layerIndex, Baked maskMaterial, Baked outputMaterial, ModelState modelState, ExtraFaceData faceData
   ) {
      return bakeItemMaskQuads(baker, layerIndex, maskMaterial, outputMaterial, modelState, faceData, UnaryOperator.identity());
   }

   public static QuadCollection bakeItemMaskQuads(
      ModelBaker baker,
      int layerIndex,
      Baked maskMaterial,
      Baked outputMaterial,
      ModelState modelState,
      ExtraFaceData faceData,
      UnaryOperator<MaterialInfo> materialModifier
   ) {
      Interner interner = baker.interner();
      MaterialInfo outMaterialInfo = interner.materialInfo(
         materialModifier.apply(
            MaterialInfo.of(outputMaterial, outputMaterial.sprite().transparency(), layerIndex, null, faceData.lightEmission(), faceData.ambientOcclusion())
         )
      );
      return bakeItemMaskQuads(baker, maskMaterial, outMaterialInfo, modelState, faceData);
   }

   public static QuadCollection bakeItemMaskQuads(
      ModelBaker baker, Baked maskMaterial, MaterialInfo outMaterialInfo, ModelState modelState, ExtraFaceData faceData
   ) {
      Interner interner = baker.interner();
      Builder builder = new Builder();
      MaterialInfo maskMaterialInfo = interner.materialInfo(MaterialInfo.of(maskMaterial, maskMaterial.sprite().transparency(), -1, null, 0, true));
      ItemModelGenerator.bakeSideFaces(builder, interner, modelState, maskMaterialInfo, faceData);
      SpriteContents spriteContents = maskMaterialInfo.sprite().contents();
      int width = spriteContents.width();
      int height = spriteContents.height();
      BitSet bits = new BitSet(width * height);
      spriteContents.getUniqueFrames().forEach(frame -> {
         for (int xx = 0; xx < width; xx++) {
            for (int yx = 0; yx < height; yx++) {
               if (!spriteContents.isTransparent(frame, xx, yx)) {
                  bits.set(xx + yx * width);
               }
            }
         }
      });

      for (int y = 0; y < height; y++) {
         int xStart = -1;

         for (int x = 0; x < width; x++) {
            boolean opaque = bits.get(x + y * width);
            if (opaque == (xStart == -1)) {
               if (xStart == -1) {
                  xStart = x;
               } else {
                  int yEnd;
                  label63:
                  for (yEnd = y + 1; yEnd < height; yEnd++) {
                     for (int x2 = xStart; x2 <= x; x2++) {
                        if (!bits.get(x2 + yEnd * width)) {
                           break label63;
                        }
                     }
                  }

                  for (int i = xStart; i < x; i++) {
                     for (int j = y; j < yEnd; j++) {
                        bits.clear(i + j * width);
                     }
                  }

                  Vector3f from = new Vector3f((float)(16 * xStart) / width, 16.0F - (float)(16 * yEnd) / height, 7.5F);
                  Vector3f to = new Vector3f((float)(16 * x) / width, 16.0F - (float)(16 * y) / height, 8.5F);
                  UVs northUvs = FaceBakery.defaultFaceUV(from, to, Direction.NORTH);
                  UVs southUvs = FaceBakery.defaultFaceUV(from, to, Direction.SOUTH);
                  builder.addUnculledFace(
                     FaceBakery.bakeQuad(interner, from, to, northUvs, Quadrant.R0, outMaterialInfo, Direction.SOUTH, modelState, null, faceData)
                  );
                  builder.addUnculledFace(
                     FaceBakery.bakeQuad(interner, from, to, southUvs, Quadrant.R0, outMaterialInfo, Direction.NORTH, modelState, null, faceData)
                  );
                  xStart = -1;
               }
            }
         }
      }

      return builder.build();
   }

   public static void bakeElements(
      ModelBaker baker, Builder builder, List<CuboidModelElement> elements, Function<String, Baked> materialGetter, ModelState modelState
   ) {
      for (CuboidModelElement element : elements) {
         element.faces()
            .forEach(
               (side, face) -> {
                  Baked material = materialGetter.apply(face.texture());
                  BakedQuad quad = FaceBakery.bakeQuad(
                     baker,
                     element.from(),
                     element.to(),
                     face,
                     material,
                     side,
                     modelState,
                     element.rotation(),
                     element.shadeDirectionOverride(),
                     element.lightEmission()
                  );
                  if (face.cullForDirection() == null) {
                     builder.addUnculledFace(quad);
                  } else {
                     builder.addCulledFace(Direction.rotate(modelState.transformation().getMatrix(), face.cullForDirection()), quad);
                  }
               }
            );
      }
   }

   public static List<BakedQuad> bakeElements(
      ModelBaker baker, List<CuboidModelElement> elements, Function<String, Baked> materialGetter, ModelState modelState
   ) {
      if (elements.isEmpty()) {
         return List.of();
      } else {
         Builder builder = new Builder();
         bakeElements(baker, builder, elements, materialGetter, modelState);
         return builder.build().getAll();
      }
   }

   public static ModelState composeRootTransformIntoModelState(ModelState modelState, Transformation rootTransform) {
      if (rootTransform.isIdentity()) {
         return modelState;
      } else {
         rootTransform = rootTransform.applyOrigin(new Vector3f(-0.5F, -0.5F, -0.5F));
         return new ComposedModelState(modelState, rootTransform);
      }
   }
}
