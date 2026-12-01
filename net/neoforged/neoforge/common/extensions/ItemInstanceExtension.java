package net.neoforged.neoforge.common.extensions;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.neoforged.neoforge.common.ItemAbility;
import net.neoforged.neoforge.event.EventHooks;
import org.jspecify.annotations.Nullable;

public interface ItemInstanceExtension {
   private ItemInstance self() {
      return (ItemInstance)this;
   }

   default boolean canPerformAction(ItemAbility itemAbility) {
      return ((Item)this.self().typeHolder().value()).canPerformAction(this.self(), itemAbility);
   }

   default ItemEnchantments getTagEnchantments() {
      return (ItemEnchantments)this.self().getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
   }

   default int getEnchantmentLevel(Holder<Enchantment> enchantment) {
      int level = ((Item)this.self().typeHolder().value()).getEnchantmentLevel(this.self(), enchantment);
      return EventHooks.getEnchantmentLevelSpecific(level, this.self(), enchantment);
   }

   @Nullable
   default ItemStackTemplate getCraftingRemainder() {
      return ((Item)this.self().typeHolder().value()).getCraftingRemainder(this.self());
   }
}
