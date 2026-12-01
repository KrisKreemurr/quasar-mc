package net.neoforged.neoforge.event.enchanting;

import com.google.common.base.Preconditions;
import net.minecraft.core.Holder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.Enchantment;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import org.jetbrains.annotations.ApiStatus.Internal;
import org.jspecify.annotations.Nullable;

public class EnchantedEntityLootEvent extends LivingEvent {
   private final DamageSource damageSource;
   private final Holder<Enchantment> enchantment;
   private int enchantmentLevel;

   @Internal
   public EnchantedEntityLootEvent(LivingEntity entity, DamageSource damageSource, Holder<Enchantment> enchantment, int enchantmentLevel) {
      super(entity);
      this.damageSource = damageSource;
      this.enchantment = enchantment;
      this.enchantmentLevel = enchantmentLevel;
   }

   @Override
   public LivingEntity getEntity() {
      return super.getEntity();
   }

   public DamageSource getDamageSource() {
      return this.damageSource;
   }

   public Holder<Enchantment> getEnchantment() {
      return this.enchantment;
   }

   public int getEnchantmentLevel() {
      return this.enchantmentLevel;
   }

   public void setEnchantmentLevel(int enchantmentLevel) {
      Preconditions.checkArgument(enchantmentLevel >= 0, "Enchantment level cannot be negative");
      this.enchantmentLevel = enchantmentLevel;
   }

   @Nullable
   public Entity getAttacker() {
      return this.damageSource.getEntity();
   }
}
