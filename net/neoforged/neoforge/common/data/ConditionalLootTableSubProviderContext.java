package net.neoforged.neoforge.common.data;

import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.Registry;
import net.minecraft.core.Holder.Reference;
import net.minecraft.data.loot.LootTableSubProvider.Context;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.LootTable.Builder;
import net.neoforged.neoforge.common.conditions.ICondition;

public record ConditionalLootTableSubProviderContext(Context wrapped, List<ICondition> conditions) implements Context {
   public Reference<LootTable> accept(ResourceKey<LootTable> key, Builder value) {
      return this.wrapped.accept(key, value.withConditions(this.conditions));
   }

   public <S> HolderGetter<S> lookup(ResourceKey<? extends Registry<? extends S>> key) {
      return this.wrapped.lookup(key);
   }

   @Deprecated
   public <S> Stream<Reference<S>> listContextElements(ResourceKey<? extends Registry<? extends S>> key) {
      return this.wrapped.listContextElements(key);
   }
}
