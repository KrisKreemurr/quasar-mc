package net.neoforged.neoforge.client.renderstate;

import it.unimi.dsi.fastutil.objects.Object2BooleanMap;
import it.unimi.dsi.fastutil.objects.Object2BooleanOpenHashMap;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import java.util.Map;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextKey;
import net.neoforged.neoforge.client.extensions.IRenderStateExtension;
import org.jetbrains.annotations.ApiStatus.Internal;
import org.jspecify.annotations.Nullable;

public abstract class BaseRenderState implements IRenderStateExtension {
   private static final ContextKey<Object2BooleanMap<String>> MODEL_PART_VISIBILITY = new ContextKey(
      Identifier.fromNamespaceAndPath("neoforge", "model_part_visibility")
   );
   protected final Map<ContextKey<?>, Object> extensions = new Reference2ObjectOpenHashMap();

   @Nullable
   @Override
   public <T> T getRenderData(ContextKey<T> key) {
      return (T)this.extensions.get(key);
   }

   @Override
   public <T> void setRenderData(ContextKey<T> key, @Nullable T data) {
      if (data != null) {
         this.extensions.put(key, data);
      } else {
         this.extensions.remove(key);
      }
   }

   @Internal
   public void resetRenderData() {
      this.extensions.clear();
   }

   public void overrideModelPartVisibility(String modelPart, boolean visible) {
      Object2BooleanMap<String> visibility = this.getRenderData(MODEL_PART_VISIBILITY);
      if (visibility == null) {
         visibility = new Object2BooleanOpenHashMap();
         this.setRenderData(MODEL_PART_VISIBILITY, visibility);
      }

      visibility.put(modelPart, visible);
   }

   @Internal
   @Nullable
   public Object2BooleanMap<String> getModelPartVisibility() {
      return this.getRenderData(MODEL_PART_VISIBILITY);
   }
}
