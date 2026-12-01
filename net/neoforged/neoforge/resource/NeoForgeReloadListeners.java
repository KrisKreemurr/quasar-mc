package net.neoforged.neoforge.resource;

import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.common.loot.LootModifierManager;
import net.neoforged.neoforge.registries.DataMapLoader;

public class NeoForgeReloadListeners {
   public static final Identifier LOOT_MODIFIERS = key("loot_modifiers");
   public static final ListenerKey<LootModifierManager> LOOT_MODIFIERS_KEY = ListenerKey.create(LOOT_MODIFIERS);
   public static final Identifier RECIPE_PRIORITIES = key("recipe_priorities");
   public static final Identifier DATA_MAPS = key("data_maps");
   public static final ListenerKey<DataMapLoader> DATA_MAPS_KEY = ListenerKey.create(DATA_MAPS);
   public static final Identifier CREATIVE_TABS = key("creative_tabs");
   public static final Identifier BRANDING = key("branding");
   public static final Identifier OBJ_LOADER = key("obj_loader");
   public static final Identifier ENTITY_ANIMATIONS = key("entity_animations");

   private static Identifier key(String path) {
      return Identifier.fromNamespaceAndPath("neoforge", path);
   }
}
