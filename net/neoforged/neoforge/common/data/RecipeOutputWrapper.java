package net.neoforged.neoforge.common.data;

import it.unimi.dsi.fastutil.Stack;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.Advancement.Builder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.Registry;
import net.minecraft.core.Holder.Reference;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.Recipe;
import net.neoforged.neoforge.common.conditions.ICondition;
import org.apache.commons.lang3.ArrayUtils;
import org.jetbrains.annotations.ApiStatus.Internal;
import org.jspecify.annotations.Nullable;

@Internal
public final class RecipeOutputWrapper implements ScopedRecipeOutput {
   static final ICondition[] EMPTY = new ICondition[0];
   private final RecipeOutput output;
   private final Stack<RecipeOutputWrapper.Context> context;

   public RecipeOutputWrapper(RecipeOutput output, @Nullable String defaultModId, ICondition[] defaultConditions) {
      this.output = output;
      this.context = new ObjectArrayList();
      this.context.push(new RecipeOutputWrapper.Context(defaultModId, defaultConditions));
   }

   private RecipeOutputWrapper(RecipeOutput output, RecipeOutputWrapper.Context context) {
      this(output, context.modId(), context.conditions());
   }

   public static RecipeOutputWrapper withContext(RecipeOutput output, UnaryOperator<RecipeContextBuilder> builder) {
      if (output instanceof RecipeOutputWrapper wrapper) {
         wrapper.context.push(builder.apply(new RecipeContextBuilder(wrapper.modId())).build(wrapper.conditions()));
         return wrapper;
      } else {
         return new RecipeOutputWrapper(output, builder.apply(new RecipeContextBuilder(null)).build(EMPTY));
      }
   }

   public static RecipeOutput singleUse(RecipeOutput output, UnaryOperator<RecipeContextBuilder> builder) {
      return output instanceof RecipeOutputWrapper wrapper
         ? new RecipeOutputWrapper(wrapper.output, builder.apply(new RecipeContextBuilder(wrapper.modId())).build(wrapper.conditions()))
         : new RecipeOutputWrapper(output, builder.apply(new RecipeContextBuilder(null)).build(EMPTY));
   }

   public static ResourceKey<Recipe<?>> modifyKey(RecipeOutput output, ResourceKey<Recipe<?>> original) {
      return output instanceof RecipeOutputWrapper wrapper && wrapper.modId() != null
         ? ResourceKey.create(original.registryKey(), Identifier.fromNamespaceAndPath(wrapper.modId(), original.identifier().getPath()))
         : original;
   }

   public Builder advancement() {
      return this.output.advancement();
   }

   public <S> HolderGetter<S> lookup(ResourceKey<? extends Registry<? extends S>> key) {
      return this.output.lookup(key);
   }

   public <S> Stream<Reference<S>> listContextElements(ResourceKey<? extends Registry<? extends S>> key) {
      return this.output.listContextElements(key);
   }

   public void accept(ResourceKey<Recipe<?>> key, Recipe<?> recipe, @Nullable AdvancementHolder advancement, ICondition... conditions) {
      this.output.accept(key, recipe, advancement, mergeConditions(this.conditions(), conditions));
   }

   @Override
   public void close() {
      if (!this.context.isEmpty()) {
         this.context.pop();
      }
   }

   @Nullable
   private String modId() {
      return this.context.isEmpty() ? null : ((RecipeOutputWrapper.Context)this.context.top()).modId();
   }

   private ICondition[] conditions() {
      return this.context.isEmpty() ? EMPTY : ((RecipeOutputWrapper.Context)this.context.top()).conditions();
   }

   static ICondition[] mergeConditions(ICondition[] originalConditions, ICondition... newConditions) {
      if (newConditions.length == 0) {
         return originalConditions;
      } else {
         return originalConditions.length == 0 ? newConditions : (ICondition[])ArrayUtils.addAll(originalConditions, newConditions);
      }
   }

   record Context(@Nullable String modId, ICondition[] conditions) {
   }
}
