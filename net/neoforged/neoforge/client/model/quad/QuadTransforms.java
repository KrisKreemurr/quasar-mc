package net.neoforged.neoforge.client.model.quad;

import com.mojang.math.Transformation;
import java.lang.runtime.SwitchBootstraps;
import java.util.Objects;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.joml.Vector4f;

public final class QuadTransforms {
   private QuadTransforms() {
   }

   public static BakedQuad applyTransformation(BakedQuad quad, Transformation transformation) {
      if (transformation.isIdentity()) {
         return quad;
      } else {
         BakedNormals updatedNormals;
         if (quad.bakedNormals() == BakedNormals.UNSPECIFIED) {
            updatedNormals = BakedNormals.UNSPECIFIED;
         } else {
            Vector3f normalTemp = new Vector3f();
            BakedNormals var10000 = quad.bakedNormals();
            Objects.requireNonNull(var10000);
            BakedNormals var4 = var10000;
            byte var5 = 0;

            while (true) {
               switch (SwitchBootstraps.typeSwitch<"typeSwitch",BakedNormals.PerQuad,BakedNormals.PerVertex>(var4, var5)) {
                  case 0:
                     BakedNormals.PerQuad var6 = (BakedNormals.PerQuad)var4;
                     BakedNormals.PerQuad var34 = var6;

                     try {
                        var35 = var34.normal();
                     } catch (Throwable var19) {
                        throw new MatchException(var19.toString(), var19);
                     }

                     int var21 = var35;
                     if (false) {
                        var5 = 1;
                        continue;
                     }

                     var10000 = BakedNormals.of(transformNormal(normalTemp, var21, transformation));
                     break;
                  case 1:
                     BakedNormals.PerVertex var8 = (BakedNormals.PerVertex)var4;
                     BakedNormals.PerVertex var25 = var8;

                     try {
                        var26 = var25.normal0();
                     } catch (Throwable var18) {
                        throw new MatchException(var18.toString(), var18);
                     }

                     int var13 = var26;
                     if (true) {
                        BakedNormals.PerVertex var27 = var8;

                        try {
                           var28 = var27.normal1();
                        } catch (Throwable var17) {
                           throw new MatchException(var17.toString(), var17);
                        }

                        var13 = var28;
                        if (true) {
                           BakedNormals.PerVertex var29 = var8;

                           try {
                              var30 = var29.normal2();
                           } catch (Throwable var16) {
                              throw new MatchException(var16.toString(), var16);
                           }

                           var13 = var30;
                           if (true) {
                              BakedNormals.PerVertex var31 = var8;

                              try {
                                 var32 = var31.normal3();
                              } catch (Throwable var15) {
                                 throw new MatchException(var15.toString(), var15);
                              }

                              var13 = var32;
                              if (true) {
                                 var10000 = BakedNormals.of(
                                    transformNormal(normalTemp, var13, transformation),
                                    transformNormal(normalTemp, var13, transformation),
                                    transformNormal(normalTemp, var13, transformation),
                                    transformNormal(normalTemp, var13, transformation)
                                 );
                                 break;
                              }
                           }
                        }
                     }

                     var5 = 2;
                     continue;
                  default:
                     throw new MatchException(null, null);
               }

               updatedNormals = var10000;
               break;
            }
         }

         Vector4f posTemp = new Vector4f();
         return new BakedQuad(
            transformPosition(posTemp, quad.position0(), transformation),
            transformPosition(posTemp, quad.position1(), transformation),
            transformPosition(posTemp, quad.position2(), transformation),
            transformPosition(posTemp, quad.position3(), transformation),
            quad.packedUV0(),
            quad.packedUV1(),
            quad.packedUV2(),
            quad.packedUV3(),
            quad.direction(),
            quad.materialInfo(),
            updatedNormals,
            quad.bakedColors()
         );
      }
   }

   private static Vector3fc transformPosition(Vector4f temp, Vector3fc pos, Transformation transformation) {
      temp.set(pos.x(), pos.y(), pos.z(), 1.0F);
      transformation.transformPosition(temp);
      temp.div(temp.w);
      return new Vector3f(temp.x(), temp.y(), temp.z());
   }

   private static int transformNormal(Vector3f temp, int packedNormal, Transformation transformation) {
      BakedNormals.unpack(packedNormal, temp);
      transformation.transformNormal(temp);
      return BakedNormals.pack(temp);
   }
}
