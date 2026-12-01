package net.neoforged.neoforge.client.model.generators.loaders;

import com.google.common.base.Preconditions;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.JsonOps;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.data.models.model.ModelTemplate;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.resources.model.cuboid.MissingCuboidModel;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.model.ConditionalModelLoader;
import net.neoforged.neoforge.client.model.generators.template.CustomLoaderBuilder;
import net.neoforged.neoforge.common.conditions.ICondition;
import org.jspecify.annotations.Nullable;

public final class ConditionalModelBuilder extends CustomLoaderBuilder {
   private final List<ICondition> conditions = new ArrayList<>();
   @Nullable
   private ConditionalModelBuilder.InlineModel inlineModel = null;
   private Either<Identifier, ConditionalModelBuilder.InlineModel> fallback = Either.left(MissingCuboidModel.LOCATION);

   public ConditionalModelBuilder() {
      super(ConditionalModelLoader.ID, true);
   }

   public ConditionalModelBuilder addCondition(ICondition condition) {
      Preconditions.checkNotNull(condition, "Condition must not be null");
      this.conditions.add(condition);
      return this;
   }

   public ConditionalModelBuilder setInlineModel(ModelTemplate template, TextureMapping textures) {
      Preconditions.checkNotNull(template, "Template must not be null");
      Preconditions.checkNotNull(textures, "Textures must not be null");
      this.inlineModel = new ConditionalModelBuilder.InlineModel(template, textures);
      return this;
   }

   public ConditionalModelBuilder setFallback(Identifier fallback) {
      Preconditions.checkNotNull(fallback, "Fallback must not be null");
      this.fallback = Either.left(fallback);
      return this;
   }

   public ConditionalModelBuilder setInlineFallback(ModelTemplate template, TextureMapping textures) {
      Preconditions.checkNotNull(template, "Template must not be null");
      Preconditions.checkNotNull(textures, "Textures must not be null");
      this.fallback = Either.right(new ConditionalModelBuilder.InlineModel(template, textures));
      return this;
   }

   @Override
   protected CustomLoaderBuilder copyInternal() {
      ConditionalModelBuilder builder = new ConditionalModelBuilder();
      builder.conditions.addAll(this.conditions);
      builder.fallback = this.fallback;
      return builder;
   }

   @Override
   public JsonObject toJson(JsonObject json) {
      Preconditions.checkState(!this.conditions.isEmpty(), "No conditions specified");
      JsonObject jsonObj = super.toJson(json);
      jsonObj.add("neoforge:conditions", (JsonElement)ICondition.LIST_CODEC.encodeStart(JsonOps.INSTANCE, this.conditions).getOrThrow());
      if (this.inlineModel != null) {
         serializeNestedTemplate(this.inlineModel.template, this.inlineModel.textures, inlineJson -> jsonObj.add("model", inlineJson));
      }

      this.fallback
         .ifLeft(id -> jsonObj.addProperty("fallback", id.toString()))
         .ifRight(inline -> serializeNestedTemplate(inline.template, inline.textures, inlineJson -> jsonObj.add("fallback", inlineJson)));
      return jsonObj;
   }

   private record InlineModel(ModelTemplate template, TextureMapping textures) {
   }
}
