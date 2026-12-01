package net.neoforged.neoforge.event.enchanting;

import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.Holder.Reference;
import net.minecraft.core.HolderLookup.RegistryLookup;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments.Mutable;
import net.neoforged.bus.api.Event;
import org.jspecify.annotations.Nullable;

public class GetEnchantmentLevelEvent extends Event {
   protected final ItemInstance stack;
   protected final Mutable enchantments;
   @Nullable
   protected final Holder<Enchantment> targetEnchant;
   protected final RegistryLookup<Enchantment> lookup;

   public GetEnchantmentLevelEvent(ItemInstance stack, Mutable enchantments, @Nullable Holder<Enchantment> targetEnchant, RegistryLookup<Enchantment> lookup) {
      this.stack = stack;
      this.enchantments = enchantments;
      this.targetEnchant = targetEnchant;
      this.lookup = lookup;
   }

   public ItemInstance getStack() {
      return this.stack;
   }

   public Mutable getEnchantments() {
      return this.enchantments;
   }

   @Nullable
   public Holder<Enchantment> getTargetEnchant() {
      return this.targetEnchant;
   }

   public boolean isTargetting(Holder<Enchantment> ench) {
      return this.targetEnchant == null || this.targetEnchant.is(ench);
   }

   public boolean isTargetting(ResourceKey<Enchantment> ench) {
      return this.targetEnchant == null || this.targetEnchant.is(ench);
   }

   public Optional<Reference<Enchantment>> getHolder(ResourceKey<Enchantment> key) {
      return this.lookup.get(key);
   }

   public RegistryLookup<Enchantment> getLookup() {
      return this.lookup;
   }
}
