package net.neoforged.neoforge.event.enchanting;

import com.google.common.base.Preconditions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.level.BlockEvent;
import org.jetbrains.annotations.ApiStatus.Internal;
import org.jspecify.annotations.Nullable;

public class EnchantedBlockLootEvent extends BlockEvent {
   private final ItemInstance tool;
   private final Holder<Enchantment> enchantment;
   private int enchantmentLevel;
   @Nullable
   private final Entity entity;

   @Internal
   public EnchantedBlockLootEvent(
      ServerLevel level, BlockPos pos, BlockState state, ItemInstance tool, Holder<Enchantment> enchantment, int enchantmentLevel, @Nullable Entity entity
   ) {
      super(level, pos, state);
      this.tool = tool;
      this.enchantment = enchantment;
      this.enchantmentLevel = enchantmentLevel;
      this.entity = entity;
   }

   public ItemInstance getTool() {
      return this.tool;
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
   public Entity getEntity() {
      return this.entity;
   }
}
