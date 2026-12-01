package net.neoforged.neoforge.internal;

import net.minecraft.core.cauldron.CauldronInteractions;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.neoforged.neoforge.capabilities.CapabilityHooks;
import net.neoforged.neoforge.common.world.chunk.ForcedChunkManager;
import net.neoforged.neoforge.common.world.poi.PoiTypeExtender;
import net.neoforged.neoforge.fluids.CauldronFluidContent;
import net.neoforged.neoforge.registries.RegistryManager;

public class RegistrationEvents {
   static void init() {
      CauldronFluidContent.init();
      CauldronInteractions.registerCustomInteractions();
      CapabilityHooks.init();
      ForcedChunkManager.init();
      RegistryManager.initDataMaps();
      DataComponentModifiers.init();
      PoiTypeExtender.extendPoiTypes();
      ((AllParamsKeySet)LootContextParamSets.ALL_PARAMS).init();
   }
}
