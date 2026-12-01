package net.neoforged.neoforge.client.model.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.Object2ObjectMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.dispatch.BlockModelRotation;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemModels;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.ModelRenderProperties;
import net.minecraft.client.renderer.item.ItemModel.BakingContext;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelDebugName;
import net.minecraft.client.resources.model.ResolvedModel;
import net.minecraft.client.resources.model.ResolvableModel.Resolver;
import net.minecraft.client.resources.model.cuboid.ItemTransforms;
import net.minecraft.client.resources.model.cuboid.ItemModelGenerator.ItemLayerKey;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.client.resources.model.sprite.MaterialBaker;
import net.minecraft.client.resources.model.sprite.Material.Baked;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import net.minecraft.world.item.equipment.trim.TrimMaterial;
import net.minecraft.world.item.equipment.trim.TrimMaterials.Palette;
import org.joml.Matrix4fc;
import org.jspecify.annotations.Nullable;

public class TrimmedArmorModel implements ItemModel {
   private static final ModelDebugName DEBUG_NAME = () -> "TrimmedArmorModel";
   private final Object2ObjectMap<String, ItemModel> itemsWithTrims = new Object2ObjectOpenHashMap();
   private final ItemModel baseModel;
   private final Identifier baseTrimTexture;
   private final BakingContext bakingContext;
   private final Matrix4fc transformation;
   private final ItemTransforms itemTransforms;
   @Nullable
   private final TrimmedArmorModel.PaletteTransform paletteToReplace;

   private TrimmedArmorModel(
      ItemModel baseModel,
      Identifier baseTrimTexture,
      @Nullable TrimmedArmorModel.PaletteTransform paletteToReplace,
      BakingContext bakingContext,
      Matrix4fc transformation
   ) {
      this.baseModel = baseModel;
      this.baseTrimTexture = baseTrimTexture;
      this.paletteToReplace = paletteToReplace;
      this.bakingContext = bakingContext;
      this.transformation = transformation;
      ResolvedModel baseItemModel = bakingContext.blockModelBaker().getModel(Identifier.withDefaultNamespace("item/generated"));
      this.itemTransforms = baseItemModel.getTopTransforms();
   }

   public void update(
      ItemStackRenderState state,
      ItemStack stack,
      ItemModelResolver resolver,
      ItemDisplayContext context,
      @Nullable ClientLevel level,
      @Nullable ItemOwner owner,
      int seed
   ) {
      this.baseModel.update(state, stack, resolver, context, level, owner, seed);
      ArmorTrim armorTrim = (ArmorTrim)stack.get(DataComponents.TRIM);
      if (armorTrim != null) {
         Identifier palette = ((TrimMaterial)armorTrim.material().value()).paletteId();
         if (this.paletteToReplace != null && this.paletteToReplace.target().equals(palette)) {
            palette = this.paletteToReplace.replacement();
         }

         String suffix = palette.getPath().replaceFirst("trim/", "");
         ((ItemModel)this.itemsWithTrims.computeIfAbsent(suffix, this::createTrimLayer)).update(state, stack, resolver, context, level, owner, seed);
      }
   }

   private ItemModel createTrimLayer(String suffix) {
      ModelBaker baker = this.bakingContext.blockModelBaker();
      MaterialBaker materials = baker.materials();
      Baked overlayMat = materials.get(new Material(this.baseTrimTexture.withSuffix("_" + suffix)), DEBUG_NAME);
      ModelRenderProperties overlayRenderProps = new ModelRenderProperties(false, overlayMat, this.itemTransforms);
      QuadCollection overlayQuads = (QuadCollection)baker.compute(new ItemLayerKey(overlayMat, BlockModelRotation.IDENTITY, 0));
      return new CuboidItemModelWrapper(List.of(), overlayQuads, overlayRenderProps, this.transformation);
   }

   public record PaletteTransform(Identifier target, Identifier replacement) {
      public static final Codec<TrimmedArmorModel.PaletteTransform> CODEC = RecordCodecBuilder.create(
         instance -> instance.group(
               Identifier.CODEC.fieldOf("target").forGetter(TrimmedArmorModel.PaletteTransform::target),
               Identifier.CODEC.fieldOf("replacement").forGetter(TrimmedArmorModel.PaletteTransform::replacement)
            )
            .apply(instance, TrimmedArmorModel.PaletteTransform::new)
      );

      public PaletteTransform(Palette target, Palette replacement) {
         this(target.id(), replacement.id());
      }
   }

   public record Unbaked(
      net.minecraft.client.renderer.item.ItemModel.Unbaked baseModel, Identifier baseTrimTexture, Optional<TrimmedArmorModel.PaletteTransform> paletteToReplace
   ) implements net.minecraft.client.renderer.item.ItemModel.Unbaked {
      public static final MapCodec<TrimmedArmorModel.Unbaked> MAP_CODEC = RecordCodecBuilder.mapCodec(
         instance -> instance.group(
               ItemModels.CODEC.fieldOf("base_model").forGetter(TrimmedArmorModel.Unbaked::baseModel),
               Identifier.CODEC.fieldOf("base_trim_texture").forGetter(TrimmedArmorModel.Unbaked::baseTrimTexture),
               TrimmedArmorModel.PaletteTransform.CODEC.optionalFieldOf("palette_replacement").forGetter(TrimmedArmorModel.Unbaked::paletteToReplace)
            )
            .apply(instance, TrimmedArmorModel.Unbaked::new)
      );

      public ItemModel bake(BakingContext context, Matrix4fc transformation) {
         return new TrimmedArmorModel(
            this.baseModel().bake(context, transformation), this.baseTrimTexture(), this.paletteToReplace().orElse(null), context, transformation
         );
      }

      public void resolveDependencies(Resolver resolver) {
         this.baseModel.resolveDependencies(resolver);
      }

      public MapCodec<? extends net.minecraft.client.renderer.item.ItemModel.Unbaked> type() {
         return MAP_CODEC;
      }
   }
}
