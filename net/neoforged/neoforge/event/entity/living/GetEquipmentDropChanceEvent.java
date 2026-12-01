package net.neoforged.neoforge.event.entity.living;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.apache.commons.lang3.mutable.MutableFloat;
import org.jetbrains.annotations.ApiStatus.Internal;
import org.jspecify.annotations.Nullable;

public class GetEquipmentDropChanceEvent extends LivingEvent {
   private final ServerLevel level;
   private final DamageSource killingBlow;
   private final MutableFloat chance;
   private final float originalChance;
   @Nullable
   private final EquipmentSlot slot;

   @Internal
   public GetEquipmentDropChanceEvent(
      ServerLevel level, LivingEntity entity, DamageSource killingBlow, MutableFloat chance, float originalChance, @Nullable EquipmentSlot slot
   ) {
      super(entity);
      this.level = level;
      this.killingBlow = killingBlow;
      this.chance = chance;
      this.originalChance = originalChance;
      this.slot = slot;
   }

   public ServerLevel getLevel() {
      return this.level;
   }

   public DamageSource getKillingBlow() {
      return this.killingBlow;
   }

   public float getOriginalChance() {
      return this.originalChance;
   }

   public boolean isPreserved() {
      return this.originalChance > 1.0F;
   }

   public float getChance() {
      return this.chance.floatValue();
   }

   public void setChance(float chance) {
      this.chance.setValue(chance);
   }

   @Nullable
   public EquipmentSlot getSlot() {
      return this.slot;
   }

   public ItemStack getStack() {
      return this.slot == null ? ItemStack.EMPTY : this.getEntity().getItemBySlot(this.slot);
   }
}
