package net.neoforged.neoforge.common.data;

import com.google.common.collect.ImmutableList.Builder;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Map.Entry;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.data.PackOutput.Target;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.common.conditions.WithConditions;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;

public abstract class GlobalLootModifierProvider implements DataProvider {
   private final PackOutput output;
   private final CompletableFuture<Provider> registriesLookup;
   protected Provider registries;
   private final String modid;
   private final Map<String, WithConditions<IGlobalLootModifier>> toSerialize = new LinkedHashMap<>();

   public GlobalLootModifierProvider(PackOutput output, CompletableFuture<Provider> registries, String modid) {
      this.output = output;
      this.registriesLookup = registries;
      this.modid = modid;
   }

   protected abstract void start();

   public final CompletableFuture<?> run(CachedOutput cache) {
      return this.registriesLookup.thenCompose(registries -> this.run(cache, registries));
   }

   protected CompletableFuture<?> run(CachedOutput cache, Provider registries) {
      this.registries = registries;
      this.start();
      Path modifierFolderPath = this.output.getOutputFolder(Target.DATA_PACK).resolve(this.modid).resolve("loot_modifiers");
      List<Identifier> entries = new ArrayList<>();
      Builder<CompletableFuture<?>> futuresBuilder = new Builder();

      for (Entry<String, WithConditions<IGlobalLootModifier>> entry : this.toSerialize.entrySet()) {
         String name = entry.getKey();
         WithConditions<IGlobalLootModifier> lootModifier = entry.getValue();
         entries.add(Identifier.fromNamespaceAndPath(this.modid, name));
         Path modifierPath = modifierFolderPath.resolve(name + ".json");
         futuresBuilder.add(DataProvider.saveStable(cache, registries, IGlobalLootModifier.CONDITIONAL_CODEC, Optional.of(lootModifier), modifierPath));
      }

      return CompletableFuture.allOf((CompletableFuture<?>[])futuresBuilder.build().toArray(CompletableFuture[]::new));
   }

   public <T extends IGlobalLootModifier> void add(String modifier, T instance, List<ICondition> conditions) {
      this.toSerialize.put(modifier, new WithConditions<>(conditions, instance));
   }

   public <T extends IGlobalLootModifier> void add(String modifier, T instance, ICondition... conditions) {
      this.add(modifier, instance, Arrays.asList(conditions));
   }

   public String getName() {
      return "Global Loot Modifiers : " + this.modid;
   }
}
