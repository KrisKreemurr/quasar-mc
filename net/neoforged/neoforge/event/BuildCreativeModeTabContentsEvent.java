package net.neoforged.neoforge.event;

import it.unimi.dsi.fastutil.objects.ObjectSortedSet;
import it.unimi.dsi.fastutil.objects.ObjectSortedSets;
import java.util.function.Predicate;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.CreativeModeTab.ItemDisplayParameters;
import net.minecraft.world.item.CreativeModeTab.Output;
import net.minecraft.world.item.CreativeModeTab.TabVisibility;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;
import net.neoforged.neoforge.common.util.InsertableLinkedOpenCustomHashSet;
import org.jetbrains.annotations.ApiStatus.Internal;

public final class BuildCreativeModeTabContentsEvent extends Event implements IModBusEvent, Output {
   private final CreativeModeTab tab;
   private final ItemDisplayParameters parameters;
   private final InsertableLinkedOpenCustomHashSet<ItemStack> parentEntries;
   private final InsertableLinkedOpenCustomHashSet<ItemStack> searchEntries;
   private final ResourceKey<CreativeModeTab> tabKey;

   @Internal
   public BuildCreativeModeTabContentsEvent(
      CreativeModeTab tab,
      ResourceKey<CreativeModeTab> tabKey,
      ItemDisplayParameters parameters,
      InsertableLinkedOpenCustomHashSet<ItemStack> parentEntries,
      InsertableLinkedOpenCustomHashSet<ItemStack> searchEntries
   ) {
      this.tab = tab;
      this.tabKey = tabKey;
      this.parameters = parameters;
      this.parentEntries = parentEntries;
      this.searchEntries = searchEntries;
   }

   public CreativeModeTab getTab() {
      return this.tab;
   }

   public ResourceKey<CreativeModeTab> getTabKey() {
      return this.tabKey;
   }

   public FeatureFlagSet getFlags() {
      return this.parameters.enabledFeatures();
   }

   public ItemDisplayParameters getParameters() {
      return this.parameters;
   }

   public boolean hasPermissions() {
      return this.parameters.hasPermissions();
   }

   public ObjectSortedSet<ItemStack> getParentEntries() {
      return ObjectSortedSets.unmodifiable(this.parentEntries);
   }

   public ObjectSortedSet<ItemStack> getSearchEntries() {
      return ObjectSortedSets.unmodifiable(this.searchEntries);
   }

   public void accept(ItemStack newEntry, TabVisibility visibility) {
      assertStackCount(newEntry);
      if (isParentTab(visibility)) {
         this.assertNewEntryDoesNotAlreadyExists(this.parentEntries, newEntry);
         this.parentEntries.add(newEntry);
      }

      if (isSearchTab(visibility)) {
         this.assertNewEntryDoesNotAlreadyExists(this.searchEntries, newEntry);
         this.searchEntries.add(newEntry);
      }
   }

   public void insertAfter(ItemStack existingEntry, ItemStack newEntry, TabVisibility visibility) {
      assertStackCount(newEntry);
      if (isParentTab(visibility)) {
         this.assertTargetExists(this.parentEntries, existingEntry);
         this.assertNewEntryDoesNotAlreadyExists(this.parentEntries, newEntry);
         this.parentEntries.addAfter(existingEntry, newEntry);
      }

      if (isSearchTab(visibility)) {
         this.assertTargetExists(this.searchEntries, existingEntry);
         this.assertNewEntryDoesNotAlreadyExists(this.searchEntries, newEntry);
         this.searchEntries.addAfter(existingEntry, newEntry);
      }
   }

   public void insertBefore(ItemStack existingEntry, ItemStack newEntry, TabVisibility visibility) {
      assertStackCount(newEntry);
      if (isParentTab(visibility)) {
         this.assertTargetExists(this.parentEntries, existingEntry);
         this.assertNewEntryDoesNotAlreadyExists(this.parentEntries, newEntry);
         this.parentEntries.addBefore(existingEntry, newEntry);
      }

      if (isSearchTab(visibility)) {
         this.assertTargetExists(this.searchEntries, existingEntry);
         this.assertNewEntryDoesNotAlreadyExists(this.searchEntries, newEntry);
         this.searchEntries.addBefore(existingEntry, newEntry);
      }
   }

   public void insertFirst(ItemStack newEntry, TabVisibility visibility) {
      assertStackCount(newEntry);
      if (isParentTab(visibility)) {
         this.assertNewEntryDoesNotAlreadyExists(this.parentEntries, newEntry);
         this.parentEntries.addFirst(newEntry);
      }

      if (isSearchTab(visibility)) {
         this.assertNewEntryDoesNotAlreadyExists(this.searchEntries, newEntry);
         this.searchEntries.addFirst(newEntry);
      }
   }

   public void remove(ItemStack existingEntry, TabVisibility visibility) {
      if (isParentTab(visibility)) {
         this.parentEntries.remove(existingEntry);
      }

      if (isSearchTab(visibility)) {
         this.searchEntries.remove(existingEntry);
      }
   }

   public void removeIf(Predicate<? super ItemStack> predicate, TabVisibility visibility) {
      if (isParentTab(visibility)) {
         this.parentEntries.removeIf(predicate);
      }

      if (isSearchTab(visibility)) {
         this.searchEntries.removeIf(predicate);
      }
   }

   static boolean isParentTab(TabVisibility visibility) {
      return visibility == TabVisibility.PARENT_TAB_ONLY || visibility == TabVisibility.PARENT_AND_SEARCH_TABS;
   }

   static boolean isSearchTab(TabVisibility visibility) {
      return visibility == TabVisibility.SEARCH_TAB_ONLY || visibility == TabVisibility.PARENT_AND_SEARCH_TABS;
   }

   private void assertTargetExists(InsertableLinkedOpenCustomHashSet<ItemStack> setToCheck, ItemStack existingEntry) {
      if (!setToCheck.contains(existingEntry)) {
         throw new IllegalArgumentException("Itemstack " + existingEntry + " does not exist in tab's list");
      }
   }

   private void assertNewEntryDoesNotAlreadyExists(InsertableLinkedOpenCustomHashSet<ItemStack> setToCheck, ItemStack newEntry) {
      if (setToCheck.contains(newEntry)) {
         throw new IllegalArgumentException("Itemstack " + newEntry + " already exists in the tab's list");
      }
   }

   private static void assertStackCount(ItemStack newEntry) {
      if (newEntry.getCount() != 1) {
         throw new IllegalArgumentException("The stack count must be 1 for " + newEntry);
      }
   }
}
