package net.neoforged.neoforge.common.loot;

import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.item.ItemInstance;
import net.neoforged.neoforge.event.RegisterLootContextParamsEvent;

public final class NeoForgeLootContextParams {
   public static final ContextKey<ItemInstance> QUERIED_STACK = new ContextKey(Identifier.fromNamespaceAndPath("neoforge", "queried_stack"));

   private NeoForgeLootContextParams() {
   }

   public static void registerParams(RegisterLootContextParamsEvent event) {
      event.register(QUERIED_STACK);
   }
}
