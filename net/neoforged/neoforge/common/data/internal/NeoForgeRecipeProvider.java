package net.neoforged.neoforge.common.data.internal;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.advancements.Advancement;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.Registry;
import net.minecraft.core.Holder.Reference;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.packs.VanillaRecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern.Data;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ColorCollection;
import net.neoforged.fml.util.ObfuscationReflectionHelper;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.crafting.DifferenceIngredient;
import org.jspecify.annotations.Nullable;

public final class NeoForgeRecipeProvider extends VanillaRecipeProvider {
   private final NeoForgeRecipeProvider.InterceptingRecipeOutput output;

   public NeoForgeRecipeProvider(BootstrapContext<Recipe<?>> recipeOutput, final BootstrapContext<Advancement> advancementOutput) {
      NeoForgeRecipeProvider.InterceptingRecipeOutput wrappedRecipeOutput = new NeoForgeRecipeProvider.InterceptingRecipeOutput(recipeOutput);
      super(wrappedRecipeOutput, new BootstrapContext<Advancement>() {
         public Reference<Advancement> register(ResourceKey<Advancement> key, Advancement value) {
            return Reference.createStandAlone(advancementOutput.lookup(Registries.ADVANCEMENT), key);
         }

         public <S> HolderGetter<S> lookup(ResourceKey<? extends Registry<? extends S>> key) {
            return advancementOutput.lookup(key);
         }

         @Deprecated
         public <S> Stream<Reference<S>> listContextElements(ResourceKey<? extends Registry<? extends S>> key) {
            return advancementOutput.listContextElements(key);
         }
      });
      this.output = wrappedRecipeOutput;
   }

   private void exclude(ItemLike item) {
      this.output.excludes.add(ResourceKey.create(Registries.RECIPE, BuiltInRegistries.ITEM.getKey(item.asItem())));
   }

   private void exclude(String name) {
      this.output.excludes.add(ResourceKey.create(Registries.RECIPE, Identifier.parse(name)));
   }

   private void replace(ItemLike item, TagKey<Item> tag) {
      this.output.replacements.put(item.asItem(), tag);
   }

   protected void buildRecipes() {
      this.replace(Items.STICK, Tags.Items.RODS_WOODEN);
      this.replace(Items.GOLD_INGOT, Tags.Items.INGOTS_GOLD);
      this.replace(Items.GOLD_NUGGET, Tags.Items.NUGGETS_GOLD);
      this.replace(Items.IRON_INGOT, Tags.Items.INGOTS_IRON);
      this.replace(Items.IRON_NUGGET, Tags.Items.NUGGETS_IRON);
      this.replace(Items.NETHERITE_INGOT, Tags.Items.INGOTS_NETHERITE);
      this.replace(Items.COPPER_INGOT, Tags.Items.INGOTS_COPPER);
      this.replace(Items.AMETHYST_SHARD, Tags.Items.GEMS_AMETHYST);
      this.replace(Items.DIAMOND, Tags.Items.GEMS_DIAMOND);
      this.replace(Items.EMERALD, Tags.Items.GEMS_EMERALD);
      ColorCollection.zipApply(Items.DYE, ColorCollection.VALUES.map(DyeColor::getTag), this::replace);
      this.replace(Blocks.COBBLESTONE, Tags.BlockItems.COBBLESTONES_NORMAL.item());
      this.replace(Blocks.COBBLED_DEEPSLATE, Tags.BlockItems.COBBLESTONES_DEEPSLATE.item());
      this.replace(Items.EGG, Tags.Items.EGGS);
      this.replace(Items.STRING, Tags.Items.STRINGS);
      this.exclude(getConversionRecipeName((ItemLike)Blocks.WOOL.pick(DyeColor.WHITE), Items.STRING));
      this.replace(Items.LEATHER, Tags.Items.LEATHERS);
      this.exclude(Blocks.GOLD_BLOCK);
      this.exclude(Items.GOLD_NUGGET);
      this.exclude(Blocks.IRON_BLOCK);
      this.exclude(Items.IRON_NUGGET);
      this.exclude(Blocks.DIAMOND_BLOCK);
      this.exclude(Blocks.EMERALD_BLOCK);
      this.exclude(Blocks.NETHERITE_BLOCK);
      this.exclude((ItemLike)Blocks.COPPER_BLOCK.weathering().unaffected());
      this.exclude(Blocks.AMETHYST_BLOCK);
      this.exclude(Blocks.COBBLESTONE_STAIRS);
      this.exclude(Blocks.COBBLESTONE_SLAB);
      this.exclude(Blocks.COBBLESTONE_WALL);
      this.exclude(Blocks.COBBLED_DEEPSLATE_STAIRS);
      this.exclude(Blocks.COBBLED_DEEPSLATE_SLAB);
      this.exclude(Blocks.COBBLED_DEEPSLATE_WALL);
      this.output
         .specialReplacements
         .put(Items.CHEST, DifferenceIngredient.of(this.tag(Tags.BlockItems.CHESTS_WOODEN.item()), this.tag(Tags.BlockItems.CHESTS_TRAPPED.item())));
      super.buildRecipes();
   }

   private static class InterceptingRecipeOutput implements BootstrapContext<Recipe<?>> {
      private final HolderGetter<Item> items;
      private final BootstrapContext<Recipe<?>> output;
      private final Map<Item, TagKey<Item>> replacements = new HashMap<>();
      private final Map<Item, Ingredient> specialReplacements = new HashMap<>();
      private final Set<ResourceKey<Recipe<?>>> excludes = new HashSet<>();

      private InterceptingRecipeOutput(BootstrapContext<Recipe<?>> output) {
         this.items = output.lookup(Registries.ITEM);
         this.output = output;
      }

      public Reference<Recipe<?>> register(ResourceKey<Recipe<?>> id, Recipe<?> recipe) {
         Recipe<?> modified = this.enhance(id, recipe);
         return modified != null ? this.output.register(id, modified) : Reference.createStandAlone(this.output.lookup(Registries.RECIPE), id);
      }

      public <S> HolderGetter<S> lookup(ResourceKey<? extends Registry<? extends S>> key) {
         return this.output.lookup(key);
      }

      @Deprecated
      public <S> Stream<Reference<S>> listContextElements(ResourceKey<? extends Registry<? extends S>> key) {
         return this.output.listContextElements(key);
      }

      @Nullable
      private Recipe<?> enhance(ResourceKey<Recipe<?>> id, Recipe<?> vanilla) {
         if (vanilla instanceof ShapelessRecipe shapeless) {
            return this.enhance(id, shapeless);
         } else {
            return vanilla instanceof ShapedRecipe shaped ? this.enhance(id, shaped) : null;
         }
      }

      @Nullable
      private ShapelessRecipe enhance(ResourceKey<Recipe<?>> id, ShapelessRecipe vanilla) {
         List<Ingredient> ingredients = (List<Ingredient>)ObfuscationReflectionHelper.getPrivateValue(ShapelessRecipe.class, vanilla, "ingredients");
         boolean modified = false;

         for (int x = 0; x < ingredients.size(); x++) {
            Ingredient ing = this.enhance(id, ingredients.get(x));
            if (ing != null) {
               ingredients.set(x, ing);
               modified = true;
            }
         }

         return modified ? vanilla : null;
      }

      @Nullable
      private ShapedRecipe enhance(ResourceKey<Recipe<?>> id, ShapedRecipe vanilla) {
         ShapedRecipePattern pattern = (ShapedRecipePattern)ObfuscationReflectionHelper.getPrivateValue(ShapedRecipe.class, vanilla, "pattern");
         if (pattern == null) {
            throw new IllegalStateException(ShapedRecipe.class.getName() + " has no field pattern");
         } else {
            Data data = (Data)((Optional)ObfuscationReflectionHelper.getPrivateValue(ShapedRecipePattern.class, pattern, "data"))
               .orElseThrow(() -> new IllegalArgumentException("recipe " + id + " does not have pattern data"));
            Map<Character, Ingredient> ingredients = data.key();
            boolean modified = false;

            for (Character x : ingredients.keySet()) {
               Ingredient ing = this.enhance(id, ingredients.get(x));
               if (ing != null) {
                  ingredients.put(x, ing);
                  modified = true;
               }
            }

            return modified ? vanilla : null;
         }
      }

      @Nullable
      private Ingredient enhance(ResourceKey<Recipe<?>> name, Ingredient vanilla) {
         return this.excludes.contains(name) ? null : (Ingredient)vanilla.getValues().unwrap().map(tagKey -> null, items -> {
            if (items.size() == 1) {
               Ingredient specialReplacement = this.specialReplacements.get(((Holder)items.getFirst()).value());
               if (specialReplacement != null) {
                  return specialReplacement;
               }

               TagKey<Item> replacement = this.replacements.get(((Holder)items.getFirst()).value());
               if (replacement != null) {
                  return Ingredient.of(this.items.getOrThrow(replacement));
               }
            }

            for (Holder<Item> holder : items) {
               if (this.replacements.containsKey(holder.value())) {
                  throw new IllegalArgumentException("Cannot replace '%s' which is part of a multi-item ingredient.".formatted(holder.value()));
               }
            }

            return null;
         });
      }
   }
}
