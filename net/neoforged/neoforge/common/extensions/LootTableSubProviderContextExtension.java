package net.neoforged.neoforge.common.extensions;

import java.util.List;
import net.minecraft.data.loot.LootTableSubProvider.Context;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.common.data.ConditionalLootTableSubProviderContext;

public interface LootTableSubProviderContextExtension {
   default Context withConditions(List<ICondition> conditions) {
      return (Context)(conditions.isEmpty() ? this.self() : new ConditionalLootTableSubProviderContext(this.self(), conditions));
   }

   private Context self() {
      return (Context)this;
   }
}
