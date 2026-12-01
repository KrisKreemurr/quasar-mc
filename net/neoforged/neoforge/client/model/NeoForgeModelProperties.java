package net.neoforged.neoforge.client.model;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.math.Transformation;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectMaps;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.resources.model.cuboid.ItemModelGenerator;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.context.ContextKey;
import net.minecraft.util.context.ContextMap;
import net.minecraft.util.context.ContextMap.Builder;
import org.jspecify.annotations.Nullable;

public final class NeoForgeModelProperties {
   public static final ContextKey<Transformation> TRANSFORM = ContextKey.vanilla("transform");
   public static final ContextKey<Map<String, Boolean>> PART_VISIBILITY = ContextKey.vanilla("part_visibility");
   public static final ContextKey<Int2ObjectMap<ExtraFaceData>> ITEM_LAYER_FACE_DATA = ContextKey.vanilla("item_layer_face_data");

   private NeoForgeModelProperties() {
   }

   @Nullable
   public static Transformation deserializeRootTransform(JsonObject jsonObject, JsonDeserializationContext context) {
      if (jsonObject.has("transform")) {
         JsonElement transform = jsonObject.get("transform");
         return (Transformation)context.deserialize(transform, Transformation.class);
      } else {
         return null;
      }
   }

   public static Map<String, Boolean> deserializePartVisibility(JsonObject jsonObject) {
      Map<String, Boolean> partVisibility = new HashMap<>();
      if (jsonObject.has("visibility")) {
         JsonObject visibility = GsonHelper.getAsJsonObject(jsonObject, "visibility");

         for (Entry<String, JsonElement> part : visibility.entrySet()) {
            partVisibility.put(part.getKey(), part.getValue().getAsBoolean());
         }
      }

      return Map.copyOf(partVisibility);
   }

   public static Int2ObjectMap<ExtraFaceData> deserializeItemLayerFaceData(JsonObject jsonObject) {
      if (!jsonObject.has("textures")) {
         return Int2ObjectMaps.emptyMap();
      } else {
         JsonObject textures = GsonHelper.getAsJsonObject(jsonObject, "textures");
         Int2ObjectMap<ExtraFaceData> layerData = new Int2ObjectOpenHashMap();

         for (int layerIndex = 0; layerIndex < ItemModelGenerator.LAYERS.size(); layerIndex++) {
            String key = (String)ItemModelGenerator.LAYERS.get(layerIndex);
            if (textures.has(key) && textures.get(key).isJsonObject()) {
               JsonObject textureEntry = textures.getAsJsonObject(key);
               if (textureEntry.has("neoforge_data")) {
                  JsonObject dataEntry = GsonHelper.getAsJsonObject(textureEntry, "neoforge_data");
                  ExtraFaceData faceData = ExtraFaceData.read(dataEntry, ExtraFaceData.DEFAULT);
                  if (!faceData.equals(ExtraFaceData.DEFAULT)) {
                     layerData.put(layerIndex, faceData);
                  }
               }
            }
         }

         return layerData.isEmpty() ? Int2ObjectMaps.emptyMap() : Int2ObjectMaps.unmodifiable(layerData);
      }
   }

   public static void fillRootTransformProperty(Builder propertiesBuilder, @Nullable Transformation rootTransform) {
      if (rootTransform != null) {
         propertiesBuilder.set(TRANSFORM, rootTransform);
      }
   }

   public static void fillPartVisibilityProperty(Builder propertiesBuilder, Map<String, Boolean> partVisibility) {
      if (!partVisibility.isEmpty()) {
         Map<String, Boolean> visibility = (Map<String, Boolean>)propertiesBuilder.get(PART_VISIBILITY);
         if (visibility != null) {
            visibility = new HashMap<>(visibility);
            visibility.putAll(partVisibility);
         } else {
            visibility = partVisibility;
         }

         visibility = Map.copyOf(visibility);
         propertiesBuilder.set(PART_VISIBILITY, visibility);
      }
   }

   public static void fillItemLayerFaceData(Builder propertiesBuilder, Int2ObjectMap<ExtraFaceData> layerFaceData) {
      if (!layerFaceData.isEmpty()) {
         Int2ObjectMap<ExtraFaceData> faceData = (Int2ObjectMap<ExtraFaceData>)propertiesBuilder.get(ITEM_LAYER_FACE_DATA);
         if (faceData != null) {
            Int2ObjectMap<ExtraFaceData> var3 = new Int2ObjectOpenHashMap(faceData);
            var3.putAll(layerFaceData);
            faceData = Int2ObjectMaps.unmodifiable(var3);
         } else {
            faceData = layerFaceData;
         }

         propertiesBuilder.set(ITEM_LAYER_FACE_DATA, faceData);
      }
   }

   public static ExtraFaceData getItemLayerFaceData(ContextMap additionalProperties, int layer) {
      return (ExtraFaceData)((Int2ObjectMap)additionalProperties.getOrDefault(ITEM_LAYER_FACE_DATA, Int2ObjectMaps.emptyMap()))
         .getOrDefault(layer, ExtraFaceData.DEFAULT);
   }
}
