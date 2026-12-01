package net.neoforged.neoforge.client.model;

import com.google.gson.JsonArray;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonSyntaxException;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.io.Reader;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.client.resources.model.cuboid.CuboidModel;
import net.minecraft.client.resources.model.cuboid.MissingCuboidModel;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.GsonHelper;
import net.neoforged.neoforge.common.conditions.ICondition;

public final class ConditionalModelLoader implements UnbakedModelLoader<UnbakedModel> {
   public static final Identifier ID = Identifier.fromNamespaceAndPath("neoforge", "conditional");
   public static final ConditionalModelLoader INSTANCE = new ConditionalModelLoader();
   public static final String INLINE_KEY = "model";
   public static final String FALLBACK_KEY = "fallback";
   private static final FileToIdConverter MODEL_LISTER = FileToIdConverter.json("models");

   private ConditionalModelLoader() {
   }

   @Override
   public UnbakedModel read(JsonObject json, JsonDeserializationContext ctx) throws JsonParseException {
      JsonArray conditionArray = GsonHelper.getAsJsonArray(json, "neoforge:conditions");
      List<ICondition> conditions = (List<ICondition>)((Pair)ICondition.LIST_CODEC
            .decode(JsonOps.INSTANCE, conditionArray)
            .getOrThrow(err -> new JsonParseException("Failed to parse conditions: " + err)))
         .getFirst();
      if (conditions.stream().allMatch(cond -> cond.test(ICondition.IContext.EMPTY))) {
         if (json.has("model")) {
            return (UnbakedModel)GsonHelper.getAsObject(json, "model", ctx, UnbakedModel.class);
         } else {
            json.remove("loader");
            return (UnbakedModel)ctx.deserialize(json, CuboidModel.class);
         }
      } else {
         JsonElement fallbackElem = GsonHelper.getNonNull(json, "fallback");
         if (fallbackElem.isJsonObject()) {
            return (UnbakedModel)ctx.deserialize(fallbackElem, UnbakedModel.class);
         } else if (!fallbackElem.isJsonPrimitive()) {
            throw new JsonSyntaxException("Expected fallback to be a string or JsonObject, was " + GsonHelper.getType(fallbackElem));
         } else {
            Identifier fallback = Identifier.parse(GsonHelper.getAsString(json, "fallback"));
            if (fallback.equals(MissingCuboidModel.LOCATION)) {
               return MissingCuboidModel.missingModel();
            } else {
               fallback = MODEL_LISTER.idToFile(fallback);

               try {
                  Resource resource = Minecraft.getInstance().getResourceManager().getResourceOrThrow(fallback);

                  UnbakedModel var9;
                  try (Reader reader = resource.openAsReader()) {
                     var9 = UnbakedModelParser.parse(reader);
                  }

                  return var9;
               } catch (IOException var13) {
                  throw new JsonParseException("Failed to parse fallback model", var13);
               }
            }
         }
      }
   }
}
