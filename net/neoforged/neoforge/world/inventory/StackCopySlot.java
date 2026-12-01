package net.neoforged.neoforge.world.inventory;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

public abstract class StackCopySlot extends Slot {
   private static final Container emptyInventory = new SimpleContainer(0);
   @Nullable
   private ItemStack cachedReturnedStack = null;

   public StackCopySlot(int slot, int x, int y) {
      super(emptyInventory, slot, x, y);
   }

   protected abstract ItemStack getStackCopy();

   protected abstract void setStackCopy(ItemStack var1);

   public final ItemStack getItem() {
      return this.cachedReturnedStack = this.getStackCopy();
   }

   public final void set(ItemStack stack) {
      this.setStackCopy(stack);
      this.cachedReturnedStack = stack;
   }

   public final void setChanged() {
      if (this.cachedReturnedStack != null && !ItemStack.matches(this.cachedReturnedStack, this.getStackCopy())) {
         this.set(this.cachedReturnedStack);
      }
   }

   public ItemStack remove(int amount) {
      ItemStack stack = this.getStackCopy().copy();
      ItemStack ret = stack.split(amount);
      this.set(stack);
      this.clearCachedReturnStack();
      return ret;
   }

   protected void clearCachedReturnStack() {
      this.cachedReturnedStack = null;
   }
}
