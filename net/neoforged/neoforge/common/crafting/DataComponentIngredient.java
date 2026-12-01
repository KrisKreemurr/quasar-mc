package net.neoforged.neoforge.common.crafting;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Arrays;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.TypedDataComponent;
import net.minecraft.core.component.DataComponentPatch.Builder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.codec.HolderSetCodec;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay.Composite;
import net.minecraft.world.item.crafting.display.SlotDisplay.ItemStackSlotDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay.WithRemainder;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.common.NeoForgeMod;

public class DataComponentIngredient implements ICustomIngredient {
   public static final MapCodec<DataComponentIngredient> CODEC = RecordCodecBuilder.mapCodec(
      builder -> builder.group(
            HolderSetCodec.create(Registries.ITEM, BuiltInRegistries.ITEM.holderByNameCodec(), false)
               .fieldOf("items")
               .forGetter(DataComponentIngredient::itemSet),
            DataComponentPatch.CODEC.fieldOf("components").forGetter(DataComponentIngredient::components),
            Codec.BOOL.optionalFieldOf("strict", false).forGetter(DataComponentIngredient::componentsExhaustive)
         )
         .apply(builder, DataComponentIngredient::new)
   );
   private final HolderSet<Item> items;
   private final DataComponentPatch components;
   private final boolean exhaustive;

   public DataComponentIngredient(HolderSet<Item> items, DataComponentPatch components, boolean exhaustive) {
      this.items = items;
      this.components = components;
      this.exhaustive = exhaustive;
   }

   @Override
   public boolean test(ItemStack stack) {
      if (this.items.contains(stack.typeHolder()) && this.testComponents(stack)) {
         if (this.exhaustive) {
            for (DataComponentType<?> type : stack.getComponents().keySet()) {
               if (!this.components.isPatched(type)) {
                  return false;
               }
            }
         }

         return true;
      } else {
         return false;
      }
   }

   private boolean testComponents(DataComponentGetter getter) {
      for (DataComponentType<?> type : this.components.keySet()) {
         Object value = this.components.getPatch(type);
         if (value == null && getter.has(type) || value != null && !value.equals(getter.get(type))) {
            return false;
         }
      }

      return true;
   }

   @Override
   public Stream<Holder<Item>> items() {
      return this.items.stream();
   }

   @Override
   public boolean isSimple() {
      return false;
   }

   @Override
   public IngredientType<?> getType() {
      return NeoForgeMod.DATA_COMPONENT_INGREDIENT_TYPE.get();
   }

   @Override
   public SlotDisplay display() {
      return new Composite(this.items.stream().map(item -> {
         ItemStackTemplate template = new ItemStackTemplate(item, 1, this.components);
         ItemStackSlotDisplay display = new ItemStackSlotDisplay(template);
         ItemStackTemplate remainder = ((Item)item.value()).getCraftingRemainder(template);
         if (remainder != null) {
            SlotDisplay remainderDisplay = new ItemStackSlotDisplay(remainder);
            return new WithRemainder(display, remainderDisplay);
         } else {
            return display;
         }
      }).toList());
   }

   public HolderSet<Item> itemSet() {
      return this.items;
   }

   public DataComponentPatch components() {
      return this.components;
   }

   public boolean componentsExhaustive() {
      return this.exhaustive;
   }

   public static Ingredient of(boolean exhaustive, ItemStack stack) {
      return of(exhaustive, stack.getComponents(), stack.getItem());
   }

   public static Ingredient of(boolean exhaustive, ItemStackTemplate stack) {
      return of(exhaustive, stack.components(), stack.item());
   }

   public static <T> Ingredient of(DataComponentType<? super T> type, T value, ItemLike... items) {
      return of(false, DataComponentPatch.builder().set(type, value).build(), items);
   }

   public static <T> Ingredient of(boolean exhaustive, DataComponentType<? super T> type, T value, ItemLike... items) {
      return of(exhaustive, DataComponentPatch.builder().set(type, value).build(), items);
   }

   public static <T> Ingredient of(boolean exhaustive, Supplier<? extends DataComponentType<? super T>> type, T value, ItemLike... items) {
      return of(exhaustive, (DataComponentType<? super T>)type.get(), value, items);
   }

   public static Ingredient of(boolean exhaustive, DataComponentMap map, ItemLike... items) {
      return of(exhaustive, asPatch(map), items);
   }

   @SafeVarargs
   public static Ingredient of(boolean exhaustive, DataComponentMap map, Holder<Item>... items) {
      return of(exhaustive, asPatch(map), items);
   }

   public static Ingredient of(boolean exhaustive, DataComponentMap map, HolderSet<Item> items) {
      return of(exhaustive, asPatch(map), items);
   }

   private static DataComponentPatch asPatch(DataComponentMap map) {
      Builder builder = DataComponentPatch.builder();

      for (TypedDataComponent<?> type : map) {
         builder.set(type);
      }

      return builder.build();
   }

   @SafeVarargs
   public static Ingredient of(boolean exhaustive, DataComponentPatch predicate, Holder<Item>... items) {
      return of(exhaustive, predicate, HolderSet.direct(items));
   }

   public static Ingredient of(DataComponentPatch predicate, ItemLike... items) {
      return of(false, predicate, HolderSet.direct(Arrays.stream(items).map(ItemLike::asItem).map(Item::builtInRegistryHolder).toList()));
   }

   public static Ingredient of(boolean exhaustive, DataComponentPatch predicate, ItemLike... items) {
      return of(exhaustive, predicate, HolderSet.direct(Arrays.stream(items).map(ItemLike::asItem).map(Item::builtInRegistryHolder).toList()));
   }

   public static Ingredient of(boolean exhaustive, DataComponentPatch predicate, HolderSet<Item> items) {
      return new DataComponentIngredient(items, predicate, exhaustive).toVanilla();
   }
}
