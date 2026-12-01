package net.neoforged.neoforge.client.extensions;

import java.util.Objects;
import net.minecraft.Optionull;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelDebugName;
import net.minecraft.client.resources.model.ResolvedModel;
import net.minecraft.client.resources.model.UnbakedModel;
import org.jspecify.annotations.Nullable;

public interface ModelBakerExtension {
   default ResolvedModel resolveInlineModel(final UnbakedModel inlineModel, final ModelDebugName debugName) {
      final ResolvedModel resolvedParent = (ResolvedModel)Optionull.map(inlineModel.parent(), this.self()::getModel);
      return new ResolvedModel() {
         {
            Objects.requireNonNull(ModelBakerExtension.this);
         }

         public UnbakedModel wrapped() {
            return inlineModel;
         }

         @Nullable
         public ResolvedModel parent() {
            return resolvedParent;
         }

         public String debugName() {
            return debugName.debugName();
         }
      };
   }

   private ModelBaker self() {
      return (ModelBaker)this;
   }
}
