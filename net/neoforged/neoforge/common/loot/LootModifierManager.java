package net.neoforged.neoforge.common.loot;

import com.google.common.collect.BiMap;
import com.google.common.collect.ImmutableBiMap;
import com.google.common.collect.ImmutableBiMap.Builder;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jspecify.annotations.Nullable;

public class LootModifierManager extends SimpleJsonResourceReloadListener<IGlobalLootModifier> {
   public static final Logger LOGGER = LogManager.getLogger();
   private static final String FOLDER = "loot_modifiers";
   private BiMap<Identifier, IGlobalLootModifier> registeredLootModifiers = ImmutableBiMap.of();
   private List<IGlobalLootModifier> sortedModifiers = List.of();

   public LootModifierManager() {
      super(IGlobalLootModifier.DIRECT_CODEC, FileToIdConverter.registry(ResourceKey.createRegistryKey(Identifier.withDefaultNamespace("loot_modifiers"))));
   }

   protected void apply(Map<Identifier, IGlobalLootModifier> resourceList, ResourceManager resourceManagerIn, ProfilerFiller profilerIn) {
      Builder<Identifier, IGlobalLootModifier> builder = ImmutableBiMap.builder();

      for (Entry<Identifier, IGlobalLootModifier> entry : resourceList.entrySet()) {
         builder.put(entry.getKey(), entry.getValue());
      }

      this.registeredLootModifiers = builder.build();
      this.sortedModifiers = this.registeredLootModifiers.values().stream().sorted(Comparator.comparingInt(glm -> -glm.priority())).toList();
   }

   public Iterable<IGlobalLootModifier> getSortedModifiers() {
      return this.sortedModifiers;
   }

   @Nullable
   public Identifier getId(IGlobalLootModifier modifier) {
      return (Identifier)this.registeredLootModifiers.inverse().get(modifier);
   }

   @Nullable
   public IGlobalLootModifier getModifier(Identifier id) {
      return (IGlobalLootModifier)this.registeredLootModifiers.get(id);
   }
}
