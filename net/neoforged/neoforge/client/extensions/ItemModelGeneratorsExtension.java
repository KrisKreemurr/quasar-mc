package net.neoforged.neoforge.client.extensions;

import java.util.Optional;
import net.minecraft.client.color.item.Dye;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.data.models.model.ModelLocationUtils;
import net.minecraft.client.renderer.item.ItemModel.Unbaked;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.client.model.item.TrimmedArmorModel;
import org.jspecify.annotations.Nullable;

public interface ItemModelGeneratorsExtension {
   default void generateDynamicTrimmableArmorSet(
      Item helmet, Item chestplate, Item leggings, Item boots, @Nullable TrimmedArmorModel.PaletteTransform paletteTransform
   ) {
      this.generateDynamicTrimmableArmorSet(helmet, chestplate, leggings, boots, -1, paletteTransform);
   }

   default void generateDynamicTrimmableArmorSet(
      Item helmet, Item chestplate, Item leggings, Item boots, int color, @Nullable TrimmedArmorModel.PaletteTransform paletteTransform
   ) {
      this.generateDynamicTrimmableItem(helmet, ItemModelGenerators.TRIM_PREFIX_HELMET, color, paletteTransform);
      this.generateDynamicTrimmableItem(chestplate, ItemModelGenerators.TRIM_PREFIX_CHESTPLATE, color, paletteTransform);
      this.generateDynamicTrimmableItem(leggings, ItemModelGenerators.TRIM_PREFIX_LEGGINGS, color, paletteTransform);
      this.generateDynamicTrimmableItem(boots, ItemModelGenerators.TRIM_PREFIX_BOOTS, color, paletteTransform);
   }

   default void generateDynamicTrimmableItem(Item armor, Identifier slotTrimPrefix, @Nullable TrimmedArmorModel.PaletteTransform paletteTransform) {
      this.generateDynamicTrimmableItem(armor, slotTrimPrefix, -1, paletteTransform);
   }

   default void generateDynamicTrimmableItem(Item armor, Identifier slotTrimPrefix, int color, @Nullable TrimmedArmorModel.PaletteTransform paletteTransform) {
      this.generateDynamicTrimmableItem(armor, ModelLocationUtils.getModelLocation(armor), slotTrimPrefix, color, paletteTransform);
   }

   default void generateDynamicTrimmableItem(
      Item armor, Identifier baseArmorModel, Identifier slotTrimPrefix, @Nullable TrimmedArmorModel.PaletteTransform paletteTransform
   ) {
      this.generateDynamicTrimmableItem(armor, baseArmorModel, slotTrimPrefix, -1, paletteTransform);
   }

   default void generateDynamicTrimmableItem(
      Item armor, Identifier baseArmorModel, Identifier slotTrimPrefix, int color, @Nullable TrimmedArmorModel.PaletteTransform paletteTransform
   ) {
      Unbaked armorModel;
      if (color != -1) {
         armorModel = ItemModelUtils.tintedModel(baseArmorModel, new ItemTintSource[]{new Dye(color)});
      } else {
         armorModel = ItemModelUtils.plainModel(baseArmorModel);
      }

      this.self().itemModelOutput.accept(armor, new TrimmedArmorModel.Unbaked(armorModel, slotTrimPrefix, Optional.ofNullable(paletteTransform)));
   }

   private ItemModelGenerators self() {
      return (ItemModelGenerators)this;
   }
}
