package net.neoforged.neoforge.client.model.standalone;

import net.minecraft.client.renderer.block.dispatch.BlockModelRotation;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.block.dispatch.ModelState;
import net.minecraft.client.renderer.block.dispatch.SingleVariant;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelDebugName;
import net.minecraft.client.resources.model.ResolvedModel;
import net.minecraft.client.resources.model.SimpleModelWrapper;
import net.minecraft.client.resources.model.ResolvableModel.Resolver;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.resources.Identifier;

public final class SimpleUnbakedStandaloneModel<T> implements UnbakedStandaloneModel<T> {
   private final Identifier modelId;
   private final SimpleUnbakedStandaloneModel.SimpleBaker<T> bake;

   public SimpleUnbakedStandaloneModel(Identifier modelId, SimpleUnbakedStandaloneModel.SimpleBaker<T> bake) {
      this.modelId = modelId;
      this.bake = bake;
   }

   @Override
   public T bake(ModelBaker baker, ModelDebugName name) {
      return this.bake.bake(baker.getModel(this.modelId), baker, name);
   }

   public void resolveDependencies(Resolver resolver) {
      resolver.markDependency(this.modelId);
   }

   public static SimpleUnbakedStandaloneModel<BlockStateModelPart> simpleModelWrapper(Identifier modelId) {
      return new SimpleUnbakedStandaloneModel<>(modelId, (model, baker, var2) -> SimpleModelWrapper.bake(baker, model, BlockModelRotation.IDENTITY));
   }

   public static SimpleUnbakedStandaloneModel<BlockStateModelPart> simpleModelWrapper(Identifier modelId, ModelState modelState) {
      return new SimpleUnbakedStandaloneModel<>(modelId, (model, baker, var3) -> SimpleModelWrapper.bake(baker, model, modelState));
   }

   public static SimpleUnbakedStandaloneModel<BlockStateModel> blockStateModel(Identifier modelId) {
      return new SimpleUnbakedStandaloneModel<>(
         modelId, (model, baker, var2) -> new SingleVariant(SimpleModelWrapper.bake(baker, model, BlockModelRotation.IDENTITY))
      );
   }

   public static SimpleUnbakedStandaloneModel<BlockStateModel> blockStateModel(Identifier modelId, ModelState modelState) {
      return new SimpleUnbakedStandaloneModel<>(modelId, (model, baker, var3) -> new SingleVariant(SimpleModelWrapper.bake(baker, model, modelState)));
   }

   public static SimpleUnbakedStandaloneModel<QuadCollection> quadCollection(Identifier modelId) {
      return new SimpleUnbakedStandaloneModel<>(
         modelId, (model, baker, var2) -> model.bakeTopGeometry(model.getTopTextureSlots(), baker, BlockModelRotation.IDENTITY)
      );
   }

   public static SimpleUnbakedStandaloneModel<QuadCollection> quadCollection(Identifier modelId, ModelState modelState) {
      return new SimpleUnbakedStandaloneModel<>(modelId, (model, baker, var3) -> model.bakeTopGeometry(model.getTopTextureSlots(), baker, modelState));
   }

   @FunctionalInterface
   public interface SimpleBaker<T> {
      T bake(ResolvedModel var1, ModelBaker var2, ModelDebugName var3);
   }
}
