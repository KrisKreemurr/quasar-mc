package net.neoforged.neoforge.client.model;

import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.client.resources.model.UnbakedModel.GuiLight;
import net.minecraft.client.resources.model.cuboid.ItemTransforms;
import net.minecraft.client.resources.model.sprite.TextureSlots.Data;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextMap.Builder;
import org.jspecify.annotations.Nullable;

public abstract class AbstractUnbakedModel implements UnbakedModel {
   protected final StandardModelParameters parameters;

   protected AbstractUnbakedModel(StandardModelParameters parameters) {
      this.parameters = parameters;
   }

   @Nullable
   public Boolean ambientOcclusion() {
      return this.parameters.ambientOcclusion();
   }

   @Nullable
   public GuiLight guiLight() {
      return this.parameters.guiLight();
   }

   @Nullable
   public ItemTransforms transforms() {
      return this.parameters.itemTransforms();
   }

   public Data textureSlots() {
      return this.parameters.textures();
   }

   @Nullable
   public Identifier parent() {
      return this.parameters.parent();
   }

   public void fillAdditionalProperties(Builder propertiesBuilder) {
      NeoForgeModelProperties.fillRootTransformProperty(propertiesBuilder, this.parameters.rootTransform());
      NeoForgeModelProperties.fillPartVisibilityProperty(propertiesBuilder, this.parameters.partVisibility());
   }
}
