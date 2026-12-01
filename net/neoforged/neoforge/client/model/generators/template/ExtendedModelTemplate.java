package net.neoforged.neoforge.client.model.generators.template;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.math.Quadrant;
import com.mojang.serialization.JsonOps;
import java.lang.runtime.SwitchBootstraps;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Map.Entry;
import net.minecraft.client.data.models.model.ModelTemplate;
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.client.resources.model.UnbakedModel.GuiLight;
import net.minecraft.client.resources.model.cuboid.CuboidFace;
import net.minecraft.client.resources.model.cuboid.FaceBakery;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.client.resources.model.cuboid.CuboidFace.UVs;
import net.minecraft.client.resources.model.cuboid.CuboidRotation.EulerXYZRotation;
import net.minecraft.client.resources.model.cuboid.CuboidRotation.RotationValue;
import net.minecraft.client.resources.model.cuboid.CuboidRotation.SingleAxisRotation;
import net.minecraft.client.resources.model.cuboid.ItemTransform.Deserializer;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import net.neoforged.neoforge.client.model.ExtraFaceData;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

public final class ExtendedModelTemplate extends ModelTemplate {
   final Map<ItemDisplayContext, TransformVecBuilder> transforms;
   final List<ElementBuilder> elements;
   @Nullable
   final CustomLoaderBuilder customLoader;
   final RootTransformsBuilder rootTransforms;
   final Map<String, Boolean> partVisibilities;
   @Nullable
   final Boolean ambientOcclusion;
   @Nullable
   final GuiLight guiLight;
   final Map<String, ExtraFaceData> itemLayerFaceData;

   ExtendedModelTemplate(ExtendedModelTemplateBuilder builder) {
      super(builder.parent, builder.suffix, builder.requiredSlots.toArray(TextureSlot[]::new));
      this.transforms = Map.copyOf(builder.transforms);
      this.elements = List.copyOf(builder.elements);
      this.customLoader = builder.customLoader;
      this.rootTransforms = builder.rootTransforms;
      this.partVisibilities = builder.partVisibilities;
      this.ambientOcclusion = builder.ambientOcclusion;
      this.guiLight = builder.guiLight;
      this.itemLayerFaceData = builder.itemLayerFaceData;
   }

   public JsonObject createBaseTemplate(Identifier modelPath, Map<TextureSlot, Material> textureMap) {
      JsonObject root = super.createBaseTemplate(modelPath, textureMap);
      if (this.ambientOcclusion != null) {
         root.addProperty("ambientocclusion", this.ambientOcclusion);
      }

      if (this.guiLight != null) {
         root.addProperty("gui_light", this.guiLight.getSerializedName());
      }

      if (!this.transforms.isEmpty()) {
         JsonObject display = new JsonObject();

         for (Entry<ItemDisplayContext, TransformVecBuilder> e : this.transforms.entrySet()) {
            JsonObject transform = new JsonObject();
            ItemTransform vec = e.getValue().build();
            if (!vec.equals(ItemTransform.NO_TRANSFORM)) {
               boolean hasRightRotation = !vec.rightRotation().equals(Deserializer.DEFAULT_ROTATION);
               if (!vec.translation().equals(Deserializer.DEFAULT_TRANSLATION)) {
                  transform.add("translation", serializeVector3f(vec.translation()));
               }

               if (!vec.rotation().equals(Deserializer.DEFAULT_ROTATION)) {
                  transform.add(hasRightRotation ? "left_rotation" : "rotation", serializeVector3f(vec.rotation()));
               }

               if (!vec.scale().equals(Deserializer.DEFAULT_SCALE)) {
                  transform.add("scale", serializeVector3f(vec.scale()));
               }

               if (hasRightRotation) {
                  transform.add("right_rotation", serializeVector3f(vec.rightRotation()));
               }

               display.add(e.getKey().getSerializedName(), transform);
            }
         }

         root.add("display", display);
      }

      if (!this.elements.isEmpty()) {
         JsonArray elements = new JsonArray();
         this.elements.stream().map(ElementBuilder::build).forEach(part -> {
            JsonObject partObj = new JsonObject();
            partObj.add("from", serializeVector3f(part.from()));
            partObj.add("to", serializeVector3f(part.to()));
            if (part.rotation() != null) {
               JsonObject rotation = new JsonObject();
               rotation.add("origin", serializeVector3f(part.rotation().origin()));
               RotationValue var10000 = part.rotation().value();
               Objects.requireNonNull(var10000);
               RotationValue selector2$temp = var10000;
               int index$3 = 0;

               while (true) {
                  switch (SwitchBootstraps.typeSwitch<"typeSwitch",SingleAxisRotation,EulerXYZRotation>(selector2$temp, index$3)) {
                     case 0:
                        SingleAxisRotation $b$0 = (SingleAxisRotation)selector2$temp;
                        SingleAxisRotation var38 = $b$0;

                        try {
                           var39 = var38.axis();
                        } catch (Throwable var16) {
                           throw new MatchException(var16.toString(), var16);
                        }

                        Axis patt4$temp = var39;
                        SingleAxisRotation var40 = $b$0;

                        try {
                           var41 = var40.angle();
                        } catch (Throwable var15x) {
                           throw new MatchException(var15x.toString(), var15x);
                        }

                        float patt5$temp = var41;
                        if (false) {
                           index$3 = 1;
                           continue;
                        }

                        rotation.addProperty("axis", patt4$temp.getSerializedName());
                        rotation.addProperty("angle", patt5$temp);
                        break;
                     case 1:
                        EulerXYZRotation $b$1 = (EulerXYZRotation)selector2$temp;
                        EulerXYZRotation var32 = $b$1;

                        try {
                           var33 = var32.x();
                        } catch (Throwable var19) {
                           throw new MatchException(var19.toString(), var19);
                        }

                        float patt6$temp = var33;
                        if (true) {
                           EulerXYZRotation var34 = $b$1;

                           try {
                              var35 = var34.y();
                           } catch (Throwable var18) {
                              throw new MatchException(var18.toString(), var18);
                           }

                           patt6$temp = var35;
                           if (true) {
                              EulerXYZRotation var36 = $b$1;

                              try {
                                 var37 = var36.z();
                              } catch (Throwable var17) {
                                 throw new MatchException(var17.toString(), var17);
                              }

                              patt6$temp = var37;
                              if (true) {
                                 rotation.addProperty("x", patt6$temp);
                                 rotation.addProperty("y", patt6$temp);
                                 rotation.addProperty("z", patt6$temp);
                                 break;
                              }
                           }
                        }

                        index$3 = 2;
                        continue;
                     default:
                        throw new IllegalArgumentException("Unrecognized BlockElementRotation.RotationValue: " + part.rotation().value());
                  }

                  if (part.rotation().rescale()) {
                     rotation.addProperty("rescale", true);
                  }

                  partObj.add("rotation", rotation);
                  break;
               }
            }

            if (part.shadeDirectionOverride() != null) {
               partObj.addProperty("shade_direction_override", part.shadeDirectionOverride().getSerializedName());
            }

            if (part.lightEmission() != 0) {
               partObj.addProperty("light_emission", part.lightEmission());
            }

            if (!part.faceData().equals(ExtraFaceData.DEFAULT)) {
               partObj.add("neoforge_data", (JsonElement)ExtraFaceData.CODEC.encodeStart(JsonOps.INSTANCE, part.faceData()).result().get());
            }

            JsonObject faces = new JsonObject();

            for (Direction dir : Direction.values()) {
               CuboidFace face = (CuboidFace)part.faces().get(dir);
               if (face != null) {
                  JsonObject faceObj = new JsonObject();
                  faceObj.addProperty("texture", serializeLocOrKey(face.texture()));
                  UVs uvs = face.uvs();
                  if (uvs != null && !uvs.equals(FaceBakery.defaultFaceUV(part.from(), part.to(), dir))) {
                     JsonArray uvArr = new JsonArray();
                     uvArr.add(uvs.minU());
                     uvArr.add(uvs.minV());
                     uvArr.add(uvs.maxU());
                     uvArr.add(uvs.maxV());
                     faceObj.add("uv", uvArr);
                  }

                  if (face.cullForDirection() != null) {
                     faceObj.addProperty("cullface", face.cullForDirection().getSerializedName());
                  }

                  if (face.rotation() != Quadrant.R0) {
                     faceObj.addProperty("rotation", face.rotation().shift * 90);
                  }

                  if (face.tintIndex() != -1) {
                     faceObj.addProperty("tintindex", face.tintIndex());
                  }

                  if (!face.faceData().equals(ExtraFaceData.DEFAULT)) {
                     faceObj.add("neoforge_data", (JsonElement)ExtraFaceData.CODEC.encodeStart(JsonOps.INSTANCE, face.faceData()).result().orElseThrow());
                  }

                  faces.add(dir.getSerializedName(), faceObj);
               }
            }

            if (!part.faces().isEmpty()) {
               partObj.add("faces", faces);
            }

            elements.add(partObj);
         });
         root.add("elements", elements);
      }

      JsonObject transform = this.rootTransforms.toJson();
      if (!transform.isEmpty()) {
         root.add("transform", transform);
      }

      if (!this.itemLayerFaceData.isEmpty()) {
         JsonObject textures = root.getAsJsonObject("textures");
         this.itemLayerFaceData.forEach((layer, data) -> {
            if (!data.equals(ExtraFaceData.DEFAULT)) {
               if (!textures.has(layer)) {
                  throw new IllegalStateException("Cannot serialize item layer face data for missing item model layer '" + layer + "'");
               } else {
                  JsonElement texEntry = textures.get(layer);
                  JsonObject texObject;
                  if (texEntry.isJsonObject()) {
                     texObject = (JsonObject)texEntry;
                  } else {
                     texObject = new JsonObject();
                     texObject.addProperty("sprite", texEntry.getAsString());
                     textures.add(layer, texObject);
                  }

                  texObject.add("neoforge_data", (JsonElement)ExtraFaceData.CODEC.encodeStart(JsonOps.INSTANCE, data).getOrThrow());
               }
            }
         });
      }

      if (!this.partVisibilities.isEmpty()) {
         JsonObject visibilityJson = new JsonObject();

         for (Entry<String, Boolean> entry : this.partVisibilities.entrySet()) {
            visibilityJson.addProperty(entry.getKey(), entry.getValue());
         }

         root.add("visibility", visibilityJson);
      }

      return this.customLoader != null ? this.customLoader.toJson(root) : root;
   }

   private static String serializeLocOrKey(String tex) {
      return tex.charAt(0) == '#' ? tex : Identifier.parse(tex).toString();
   }

   private static JsonArray serializeVector3f(Vector3fc vec) {
      JsonArray ret = new JsonArray();
      ret.add(serializeFloat(vec.x()));
      ret.add(serializeFloat(vec.y()));
      ret.add(serializeFloat(vec.z()));
      return ret;
   }

   private static Number serializeFloat(float f) {
      return (Number)((int)f == f ? (int)f : f);
   }
}
