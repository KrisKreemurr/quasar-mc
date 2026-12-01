package net.neoforged.neoforge.transfer.item;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.BundleContents.Mutable;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.TransferPreconditions;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import org.apache.commons.lang3.math.Fraction;
import org.jspecify.annotations.Nullable;

public class BundleItemHandler implements ResourceHandler<ItemResource> {
   protected final ItemAccess itemAccess;
   protected final Item validItem;
   protected final DataComponentType<BundleContents> component;

   public BundleItemHandler(ItemAccess itemAccess, DataComponentType<BundleContents> component) {
      this.itemAccess = itemAccess;
      this.validItem = itemAccess.getResource().getItem();
      this.component = component;
   }

   @Override
   public int size() {
      BundleContents contents = (BundleContents)this.itemAccess.getResource().get(this.component);
      if (contents == null) {
         return 0;
      } else {
         Fraction weight = contents.weight().result().orElse(Fraction.ZERO);
         return contents.size() + (weight.intValue() < 1 ? 1 : 0);
      }
   }

   @Nullable
   protected ItemStackTemplate getStack(int index) {
      BundleContents contents = (BundleContents)this.itemAccess.getResource().get(this.component);
      return contents != null && index < contents.size() ? (ItemStackTemplate)contents.items().get(index) : null;
   }

   public ItemResource getResource(int index) {
      return this.itemAccess.getResource().is(this.validItem) ? ItemResource.of(this.getStack(index)) : ItemResource.EMPTY;
   }

   @Override
   public long getAmountAsLong(int index) {
      if (this.itemAccess.getResource().is(this.validItem)) {
         ItemStackTemplate stack = this.getStack(index);
         return stack == null ? 0L : (long)this.itemAccess.getAmount() * stack.count();
      } else {
         return 0L;
      }
   }

   public long getCapacityAsLong(int index, ItemResource resource) {
      return this.isValid(index, resource) ? (long)this.itemAccess.getAmount() * (resource.isEmpty() ? 99 : Math.min(resource.getMaxStackSize(), 99)) : 0L;
   }

   public boolean isValid(int index, ItemResource resource) {
      return this.itemAccess.getResource().is(this.validItem) && BundleContents.canItemBeInBundle(resource.toStack());
   }

   public int insert(int index, ItemResource resource, int amount, TransactionContext transaction) {
      TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
      TransferPreconditions.checkNonNegative(index);
      int accessAmount = this.itemAccess.getAmount();
      if (accessAmount == 0) {
         return 0;
      } else {
         int extractedPerItem = amount / accessAmount;
         ItemResource accessResource = this.itemAccess.getResource();
         BundleContents contents = (BundleContents)accessResource.get(this.component);
         if (contents != null && index <= contents.size()) {
            Mutable mutable = contents.asMutable();
            int inserted = 0;
            if (index == contents.size()) {
               inserted = mutable.tryInsert(resource.toStack(extractedPerItem));
            } else {
               ItemStackTemplate existing = (ItemStackTemplate)contents.items().get(index);
               if (!resource.matches(existing)) {
                  return 0;
               }

               inserted += mutable.tryInsert(resource.toStack(extractedPerItem));
            }

            return inserted * this.itemAccess.exchange(accessResource.with(this.component, mutable.toImmutable()), accessAmount, transaction);
         } else {
            return 0;
         }
      }
   }

   public int extract(int index, ItemResource resource, int amount, TransactionContext transaction) {
      TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
      TransferPreconditions.checkNonNegative(index);
      int accessAmount = this.itemAccess.getAmount();
      if (accessAmount == 0) {
         return 0;
      } else {
         int extractedPerItem = amount / accessAmount;
         ItemResource accessResource = this.itemAccess.getResource();
         BundleContents contents = (BundleContents)accessResource.get(this.component);
         if (contents != null && index < contents.size()) {
            ItemStackTemplate stack = (ItemStackTemplate)contents.items().get(index);
            if (!resource.matches(stack)) {
               return 0;
            } else {
               int toExtract = Math.min(extractedPerItem, stack.count());
               if (toExtract <= 0) {
                  return 0;
               } else {
                  List<ItemStackTemplate> items = new ObjectArrayList(contents.items());
                  if (toExtract == stack.count()) {
                     items.remove(index);
                  } else {
                     items.set(index, new ItemStackTemplate(stack.item(), stack.count() - toExtract, stack.components()));
                  }

                  return toExtract * this.itemAccess.exchange(accessResource.with(this.component, new BundleContents(items)), accessAmount, transaction);
               }
            }
         } else {
            return 0;
         }
      }
   }
}
