package net.neoforged.neoforge.client;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.multiplayer.SessionSearchTrees;
import net.minecraft.client.multiplayer.SessionSearchTrees.Key;
import net.minecraft.client.searchtree.SearchTree;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.CreativeModeTabRegistry;
import org.jspecify.annotations.Nullable;

public class CreativeModeTabSearchRegistry {
   private static final Map<CreativeModeTab, Key> NAME_SEARCH_KEYS = new IdentityHashMap<>();
   private static final Map<CreativeModeTab, Key> TAG_SEARCH_KEYS = new IdentityHashMap<>();
   private static final CompletableFuture<SearchTree<ItemStack>> DEFAULT_SEARCH = CompletableFuture.completedFuture(SearchTree.empty());
   private static final Map<Key, CompletableFuture<SearchTree<ItemStack>>> NAME_SEARCH_TREES = new IdentityHashMap<>();
   private static final Map<Key, CompletableFuture<SearchTree<ItemStack>>> TAG_SEARCH_TREES = new IdentityHashMap<>();

   public static Map<CreativeModeTab, Key> getNameSearchKeys() {
      Map<CreativeModeTab, Key> nameSearchKeys = new IdentityHashMap<>();
      nameSearchKeys.put(CreativeModeTabs.searchTab(), getNameSearchKey(CreativeModeTabs.searchTab()));

      for (CreativeModeTab tab : CreativeModeTabRegistry.getSortedCreativeModeTabs()) {
         Key nameSearchKey = getNameSearchKey(tab);
         if (nameSearchKey != null) {
            nameSearchKeys.put(tab, nameSearchKey);
         }
      }

      return nameSearchKeys;
   }

   public static Map<CreativeModeTab, Key> getTagSearchKeys() {
      Map<CreativeModeTab, Key> tagSearchKeys = new IdentityHashMap<>();
      tagSearchKeys.put(CreativeModeTabs.searchTab(), getTagSearchKey(CreativeModeTabs.searchTab()));

      for (CreativeModeTab tab : CreativeModeTabRegistry.getSortedCreativeModeTabs()) {
         Key tagSearchKey = getTagSearchKey(tab);
         if (tagSearchKey != null) {
            tagSearchKeys.put(tab, tagSearchKey);
         }
      }

      return tagSearchKeys;
   }

   @Nullable
   public static Key getNameSearchKey(CreativeModeTab tab) {
      if (tab == CreativeModeTabs.searchTab()) {
         return SessionSearchTrees.CREATIVE_NAMES;
      } else {
         return !tab.hasSearchBar() ? null : NAME_SEARCH_KEYS.computeIfAbsent(tab, k -> new Key());
      }
   }

   @Nullable
   public static Key getTagSearchKey(CreativeModeTab tab) {
      if (tab == CreativeModeTabs.searchTab()) {
         return SessionSearchTrees.CREATIVE_TAGS;
      } else {
         return !tab.hasSearchBar() ? null : TAG_SEARCH_KEYS.computeIfAbsent(tab, k -> new Key());
      }
   }

   public static CompletableFuture<SearchTree<ItemStack>> getNameSearchTree(Key key) {
      return NAME_SEARCH_TREES.getOrDefault(key, DEFAULT_SEARCH);
   }

   public static void putNameSearchTree(Key key, CompletableFuture<SearchTree<ItemStack>> future) {
      NAME_SEARCH_TREES.put(key, future);
   }

   public static CompletableFuture<SearchTree<ItemStack>> getTagSearchTree(Key key) {
      return TAG_SEARCH_TREES.getOrDefault(key, DEFAULT_SEARCH);
   }

   public static void putTagSearchTree(Key key, CompletableFuture<SearchTree<ItemStack>> future) {
      TAG_SEARCH_TREES.put(key, future);
   }
}
