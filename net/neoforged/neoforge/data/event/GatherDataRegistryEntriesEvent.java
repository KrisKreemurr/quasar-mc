package net.neoforged.neoforge.data.event;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.MultiRegistryBootstrap;
import net.minecraft.core.registries.SingleRegistryBootstrap;
import net.minecraft.resources.ResourceKey;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.event.IModBusEvent;
import org.jetbrains.annotations.ApiStatus.Internal;

public final class GatherDataRegistryEntriesEvent extends Event implements IModBusEvent, GlobalDatapackRegistryGatherer {
   private final ModContainer modContainer;
   private final GlobalDatapackRegistryGatherer delegate;

   @Internal
   public GatherDataRegistryEntriesEvent(ModContainer mc, GlobalDatapackRegistryGatherer delegate) {
      this.modContainer = mc;
      this.delegate = delegate;
   }

   public ModContainer getModContainer() {
      return this.modContainer;
   }

   @Override
   public DatapackRegistryGatherer gatherFor(String modId, String... modIds) {
      return this.delegate.gatherFor(modId, modIds);
   }

   @Override
   public <T> DatapackRegistryGatherer add(ResourceKey<? extends Registry<T>> registryKey, SingleRegistryBootstrap<T> bootstrap) throws IllegalArgumentException {
      return this.delegate.add(registryKey, bootstrap);
   }

   @Override
   public DatapackRegistryGatherer add(MultiRegistryBootstrap bootstrap) throws IllegalArgumentException {
      return this.delegate.add(bootstrap);
   }
}
