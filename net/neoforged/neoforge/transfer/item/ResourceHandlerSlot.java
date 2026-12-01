package net.neoforged.neoforge.transfer.item;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.IndexModifier;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.world.inventory.StackCopySlot;

public class ResourceHandlerSlot extends StackCopySlot {
   private final ResourceHandler<ItemResource> handler;
   private final IndexModifier<ItemResource> slotModifier;

   public ResourceHandlerSlot(ResourceHandler<ItemResource> handler, IndexModifier<ItemResource> slotModifier, int handlerSlot, int xPosition, int yPosition) {
      super(handlerSlot, xPosition, yPosition);
      this.handler = handler;
      this.slotModifier = slotModifier;
   }

   public boolean mayPlace(ItemStack stack) {
      return stack.isEmpty() ? false : this.handler.isValid(this.getSlotIndex(), ItemResource.of(stack));
   }

   @Override
   protected ItemStack getStackCopy() {
      return this.handler.getResource(this.getSlotIndex()).toStack(this.handler.getAmountAsInt(this.getSlotIndex()));
   }

   @Override
   protected void setStackCopy(ItemStack stack) {
      this.slotModifier.set(this.getSlotIndex(), ItemResource.of(stack), stack.getCount());
   }

   public void onQuickCraft(ItemStack oldStackIn, ItemStack newStackIn) {
   }

   public int getMaxStackSize() {
      return this.handler.getCapacityAsInt(this.getSlotIndex(), ItemResource.EMPTY);
   }

   public int getMaxStackSize(ItemStack stack) {
      return this.handler.getCapacityAsInt(this.getSlotIndex(), ItemResource.of(stack));
   }

   public boolean mayPickup(Player player) {
      ItemResource resource = this.handler.getResource(this.getSlotIndex());
      if (resource.isEmpty()) {
         return false;
      } else {
         boolean var4;
         try (Transaction tx = Transaction.openRoot()) {
            var4 = this.handler.extract(this.getSlotIndex(), resource, 1, tx) == 1;
         }

         return var4;
      }
   }

   public ResourceHandler<ItemResource> getResourceHandler() {
      return this.handler;
   }

   public boolean isSameInventory(Slot other) {
      return other instanceof ResourceHandlerSlot rhs && rhs.handler == this.handler;
   }
}
