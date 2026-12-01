package net.neoforged.neoforge.internal;

import com.google.common.base.Joiner;
import com.google.common.collect.Sets;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.context.ContextKey;
import net.minecraft.util.context.ContextKeySet;
import net.minecraft.util.context.ContextKeySet.Builder;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.neoforged.fml.ModLoader;
import net.neoforged.neoforge.event.RegisterLootContextParamsEvent;
import org.jetbrains.annotations.ApiStatus.Internal;
import org.jspecify.annotations.Nullable;

@Internal
public final class AllParamsKeySet extends ContextKeySet {
   @Nullable
   private Set<ContextKey<?>> modded;

   protected AllParamsKeySet(ContextKeySet original) {
      super(original.required(), original.allowed());
   }

   void init() {
      if (this.modded == null) {
         Map<Identifier, ContextKey<?>> lootContextParams = new HashMap<>();
         ModLoader.postEvent(new RegisterLootContextParamsEvent(lootContextParams));
         this.modded = Set.copyOf(Sets.union(this.required(), Set.copyOf(lootContextParams.values())));
         LootContextParamSets.validate();
      }
   }

   public Set<ContextKey<?>> required() {
      return this.modded != null ? this.modded : super.required();
   }

   public Set<ContextKey<?>> allowed() {
      return this.modded != null ? this.modded : super.allowed();
   }

   public String toString() {
      return "[" + Joiner.on(", ").join(this.allowed().stream().map(k -> (this.required().contains(k) ? "!" : "") + k.name()).iterator()) + "]";
   }

   public static ContextKeySet wrapAndRegister(String name, Consumer<Builder> consumer) {
      Builder builder = new Builder();
      consumer.accept(builder);
      return (ContextKeySet)Registry.register(
         BuiltInRegistries.CONTEXT_KEY_SET,
         ResourceKey.create(Registries.CONTEXT_KEY_SET, Identifier.withDefaultNamespace(name)),
         new AllParamsKeySet(builder.build())
      );
   }
}
