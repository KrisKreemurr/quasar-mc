package net.neoforged.neoforge.client.model;

import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.client.resources.model.ResolvableModel.Resolver;
import net.minecraft.client.resources.model.UnbakedModel.GuiLight;
import net.minecraft.client.resources.model.cuboid.ItemTransforms;
import net.minecraft.client.resources.model.geometry.UnbakedGeometry;
import net.minecraft.client.resources.model.sprite.TextureSlots.Data;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextMap.Builder;
import org.jspecify.annotations.Nullable;

public abstract class DelegateUnbakedModel implements UnbakedModel {
   protected final UnbakedModel delegate;

   protected DelegateUnbakedModel(UnbakedModel delegate) {
      this.delegate = delegate;
   }

   @Nullable
   public Boolean ambientOcclusion() {
      return this.delegate.ambientOcclusion();
   }

   @Nullable
   public GuiLight guiLight() {
      return this.delegate.guiLight();
   }

   @Nullable
   public ItemTransforms transforms() {
      return this.delegate.transforms();
   }

   public Data textureSlots() {
      return this.delegate.textureSlots();
   }

   @Nullable
   public UnbakedGeometry geometry() {
      return this.delegate.geometry();
   }

   @Nullable
   public Identifier parent() {
      return this.delegate.parent();
   }

   public void fillAdditionalProperties(Builder propertiesBuilder) {
      this.delegate.fillAdditionalProperties(propertiesBuilder);
   }

   public void resolveDependencies(Resolver resolver) {
      this.delegate.resolveDependencies(resolver);
   }
}
