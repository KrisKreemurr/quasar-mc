package net.neoforged.neoforge.common.data;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.core.Registry;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.HolderLookup.RegistryLookup;
import net.minecraft.resources.ResourceKey;
import net.neoforged.neoforge.common.conditions.ICondition;

public record RegistriesWithConditions(Provider registries, Map<ResourceKey<? extends Registry<?>>, Map<ResourceKey<?>, List<ICondition>>> conditionsByRegistry)
   implements Provider {
   public RegistriesWithConditions(Provider registries) {
      this(registries, Map.of());
   }

   public Stream<ResourceKey<? extends Registry<?>>> listRegistryKeys() {
      return this.registries.listRegistryKeys();
   }

   public <T> Optional<? extends RegistryLookup<T>> lookup(ResourceKey<? extends Registry<? extends T>> key) {
      return this.registries.lookup(key);
   }
}
