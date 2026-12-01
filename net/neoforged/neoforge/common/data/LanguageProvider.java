package net.neoforged.neoforge.common.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.data.PackOutput.Target;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleCategory;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.fluids.FluidType;

public abstract class LanguageProvider implements DataProvider {
   private static final Codec<Map<String, Component>> CODEC = Codec.unboundedMap(Codec.STRING, ComponentSerialization.CODEC);
   private final Map<String, Component> data = new TreeMap<>();
   private final PackOutput output;
   private final String modid;
   private final String locale;

   public LanguageProvider(PackOutput output, String modid, String locale) {
      this.output = output;
      this.modid = modid;
      this.locale = locale;
   }

   protected abstract void addTranslations();

   public CompletableFuture<?> run(CachedOutput cache) {
      this.addTranslations();
      return !this.data.isEmpty()
         ? this.save(cache, this.output.getOutputFolder(Target.RESOURCE_PACK).resolve(this.modid).resolve("lang").resolve(this.locale + ".json"))
         : CompletableFuture.allOf();
   }

   public String getName() {
      return "Languages: " + this.locale + " for mod: " + this.modid;
   }

   private CompletableFuture<?> save(CachedOutput cache, Path target) {
      JsonElement json = (JsonElement)CODEC.encode(this.data, JsonOps.INSTANCE, new JsonObject()).getOrThrow();
      return DataProvider.saveStable(cache, json, target);
   }

   public void addBlock(Supplier<? extends Block> key, String name) {
      this.add(key.get(), name);
   }

   public void add(Block key, String name) {
      this.add(key.getDescriptionId(), name);
   }

   public void addItem(Supplier<? extends Item> key, String name) {
      this.add(key.get(), name);
   }

   public void add(Item key, String name) {
      this.add(key.getDescriptionId(), name);
   }

   public void addEffect(Supplier<? extends MobEffect> key, String name) {
      this.add(key.get(), name);
   }

   public void add(MobEffect key, String name) {
      this.add(key.getDescriptionId(), name);
   }

   public void addEntityType(Supplier<? extends EntityType<?>> key, String name) {
      this.add((EntityType<?>)key.get(), name);
   }

   public void add(EntityType<?> key, String name) {
      this.add(key.getDescriptionId(), name);
   }

   public void addTag(Supplier<? extends TagKey<?>> key, String name) {
      this.add((TagKey<?>)key.get(), name);
   }

   public void add(TagKey<?> tagKey, String name) {
      this.add(Tags.getTagTranslationKey(tagKey), name);
   }

   public void add(String key, String value) {
      this.add(key, Component.literal(value));
   }

   public void add(String key, Component value) {
      if (this.data.put(key, value) != null) {
         throw new IllegalStateException("Duplicate translation key " + key);
      }
   }

   public void addDimension(ResourceKey<Level> dimension, String value) {
      this.addKey(dimension, "dimension", value);
   }

   public void addBiome(ResourceKey<Biome> biome, String value) {
      this.addKey(biome, "biome", value);
   }

   public void add(GameRule<?> gameRule, String value) {
      this.add(gameRule.getDescriptionId(), value);
   }

   public void add(GameRule<?> gameRule, String value, String description) {
      this.add(gameRule, value);
      this.add(gameRule.getDescriptionId() + ".description", description);
   }

   public void add(GameRuleCategory gameRuleCategory, String value) {
      this.addTranslatableComponent(gameRuleCategory.label(), value);
   }

   public void addGameRule(Supplier<? extends GameRule<?>> gameRule, String value) {
      this.add((GameRule<?>)gameRule.get(), value);
   }

   public void addGameRule(Supplier<? extends GameRule<?>> gameRule, String value, String description) {
      this.add((GameRule<?>)gameRule.get(), value, description);
   }

   public void add(FluidType fluidType, String value) {
      this.add(fluidType.getDescriptionId(), value);
   }

   public void addFluidType(Supplier<? extends FluidType> fluidType, String value) {
      this.add(fluidType.get(), value);
   }

   public void addKey(ResourceKey<?> registryKey, String type, String value) {
      this.add(registryKey.identifier().toLanguageKey(type), value);
   }

   public void addTranslatableComponent(Component key, String value) {
      if (key.getContents() instanceof TranslatableContents translatable) {
         this.add(translatable.getKey(), value);
      } else {
         throw new IllegalArgumentException("Only TranslatableContents Components are allowed!");
      }
   }

   public void addConfigCategory(String key, String catValue, String catButtonValue, String catTooltipValue) {
      this.add(key, catValue);
      this.add(key + ".button", catButtonValue);
      this.add(key + ".tooltip", catTooltipValue);
   }

   public void addConfigValue(ModConfigSpec.ConfigValue<?> configValue, String value) {
      String translationKey = configValue.getSpec().getTranslationKey();
      if (translationKey != null) {
         this.add(translationKey, value);
         String comment = configValue.getSpec().getComment();
         if (comment != null) {
            this.add(translationKey + ".tooltip", comment);
         }
      }
   }
}
