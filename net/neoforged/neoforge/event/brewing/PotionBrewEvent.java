package net.neoforged.neoforge.event.brewing;

import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.ICancellableEvent;

public abstract class PotionBrewEvent extends Event {
   protected final NonNullList<ItemStack> stacks;

   protected PotionBrewEvent(NonNullList<ItemStack> stacks) {
      this.stacks = stacks;
   }

   public ItemStack getItem(int index) {
      return (ItemStack)this.stacks.get(index);
   }

   public int getLength() {
      return this.stacks.size();
   }

   public static class Post extends PotionBrewEvent {
      public Post(NonNullList<ItemStack> stacks) {
         super(stacks);
      }
   }

   public static class Pre extends PotionBrewEvent implements ICancellableEvent {
      public Pre(NonNullList<ItemStack> stacks) {
         super(stacks);
      }

      public void setItem(int index, ItemStack stack) {
         this.stacks.set(index, stack);
      }
   }
}
