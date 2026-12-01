package net.neoforged.neoforge.client.model.item;

import com.mojang.math.Transformation;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.block.dispatch.BlockModelRotation;
import net.minecraft.client.renderer.block.dispatch.ModelState;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.item.CompositeModel;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.ModelRenderProperties;
import net.minecraft.client.renderer.item.ItemModel.BakingContext;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelDebugName;
import net.minecraft.client.resources.model.ResolvedModel;
import net.minecraft.client.resources.model.ModelBaker.Interner;
import net.minecraft.client.resources.model.ResolvableModel.Resolver;
import net.minecraft.client.resources.model.cuboid.ItemTransforms;
import net.minecraft.client.resources.model.cuboid.ItemModelGenerator.ItemLayerKey;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.client.resources.model.geometry.BakedQuad.MaterialInfo;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.client.resources.model.sprite.MaterialBaker;
import net.minecraft.client.resources.model.sprite.Material.Baked;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.client.NeoForgeRenderTypes;
import net.neoforged.neoforge.client.color.item.FluidContentsTint;
import net.neoforged.neoforge.client.model.ComposedModelState;
import net.neoforged.neoforge.client.model.ExtraFaceData;
import net.neoforged.neoforge.client.model.UnbakedElementsHelper;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.fluid.FluidUtil;
import org.joml.Matrix4fc;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

public class DynamicFluidContainerModel implements ItemModel {
   private static final Transformation FLUID_TRANSFORM = new Transformation(
      new Vector3f(), new Quaternionf(), new Vector3f(1.0F, 1.0F, 1.002F), new Quaternionf()
   );
   private static final Transformation COVER_TRANSFORM = new Transformation(
      new Vector3f(), new Quaternionf(), new Vector3f(1.0F, 1.0F, 1.004F), new Quaternionf()
   );
   private static final ModelDebugName DEBUG_NAME = () -> "DynamicFluidContainerModel";
   private static final DynamicFluidContainerModel.ItemRenderTypes RENDER_TYPES_CUTOUT_BLOCK = new DynamicFluidContainerModel.ItemRenderTypes(
      Sheets.cutoutBlockItemSheet(), Sheets.cutoutBlockItemGlintSheet(), Sheets.cutoutBlockItemGlintSpecialSheet()
   );
   private static final DynamicFluidContainerModel.ItemRenderTypes RENDER_TYPES_CUTOUT_ITEM = new DynamicFluidContainerModel.ItemRenderTypes(
      Sheets.cutoutItemSheet(), Sheets.cutoutItemGlintSheet(), Sheets.cutoutItemGlintSpecialSheet()
   );
   private static final DynamicFluidContainerModel.ItemRenderTypes RENDER_TYPES_TRANSLUCENT_BLOCK = new DynamicFluidContainerModel.ItemRenderTypes(
      Sheets.translucentBlockItemSheet(), Sheets.translucentBlockItemGlintSheet(), Sheets.translucentBlockItemGlintSpecialSheet()
   );
   private static final DynamicFluidContainerModel.ItemRenderTypes RENDER_TYPES_TRANSLUCENT_ITEM = new DynamicFluidContainerModel.ItemRenderTypes(
      Sheets.translucentItemSheet(), Sheets.translucentItemGlintSheet(), Sheets.translucentItemGlintSpecialSheet()
   );
   private static final DynamicFluidContainerModel.ItemRenderTypes RENDER_TYPES_CUTOUT_UNLIT_BLOCK = new DynamicFluidContainerModel.ItemRenderTypes(
      NeoForgeRenderTypes.getItemCutoutUnlit(TextureAtlas.LOCATION_BLOCKS),
      NeoForgeRenderTypes.getItemGlintCutoutUnlit(TextureAtlas.LOCATION_BLOCKS),
      NeoForgeRenderTypes.getItemGlintSpecialCutoutUnlit(TextureAtlas.LOCATION_BLOCKS)
   );
   private static final DynamicFluidContainerModel.ItemRenderTypes RENDER_TYPES_CUTOUT_UNLIT_ITEM = new DynamicFluidContainerModel.ItemRenderTypes(
      NeoForgeRenderTypes.getItemCutoutUnlit(TextureAtlas.LOCATION_ITEMS),
      NeoForgeRenderTypes.getItemGlintCutoutUnlit(TextureAtlas.LOCATION_ITEMS),
      NeoForgeRenderTypes.getItemGlintSpecialCutoutUnlit(TextureAtlas.LOCATION_ITEMS)
   );
   private static final DynamicFluidContainerModel.ItemRenderTypes RENDER_TYPES_TRANSLUCENT_UNLIT_BLOCK = new DynamicFluidContainerModel.ItemRenderTypes(
      NeoForgeRenderTypes.getItemTranslucentUnlit(TextureAtlas.LOCATION_BLOCKS),
      NeoForgeRenderTypes.getItemGlintTranslucentUnlit(TextureAtlas.LOCATION_BLOCKS),
      NeoForgeRenderTypes.getItemGlintSpecialTranslucentUnlit(TextureAtlas.LOCATION_BLOCKS)
   );
   private static final DynamicFluidContainerModel.ItemRenderTypes RENDER_TYPES_TRANSLUCENT_UNLIT_ITEM = new DynamicFluidContainerModel.ItemRenderTypes(
      NeoForgeRenderTypes.getItemTranslucentUnlit(TextureAtlas.LOCATION_ITEMS),
      NeoForgeRenderTypes.getItemGlintTranslucentUnlit(TextureAtlas.LOCATION_ITEMS),
      NeoForgeRenderTypes.getItemGlintSpecialTranslucentUnlit(TextureAtlas.LOCATION_ITEMS)
   );
   private final DynamicFluidContainerModel.Unbaked unbakedModel;
   private final BakingContext bakingContext;
   private final Matrix4fc transformation;
   private final ItemTransforms itemTransforms;
   private final Map<Fluid, ItemModel> cache = new IdentityHashMap<>();

   private DynamicFluidContainerModel(DynamicFluidContainerModel.Unbaked unbakedModel, BakingContext bakingContext, Matrix4fc transformation) {
      this.unbakedModel = unbakedModel;
      this.bakingContext = bakingContext;
      this.transformation = transformation;
      ResolvedModel baseItemModel = bakingContext.blockModelBaker().getModel(Identifier.withDefaultNamespace("item/generated"));
      this.itemTransforms = baseItemModel.getTopTransforms();
   }

   private ItemModel bakeModelForFluid(Fluid fluid) {
      ModelBaker baker = this.bakingContext.blockModelBaker();
      MaterialBaker materials = baker.materials();
      FluidModel fluidModel = Minecraft.getInstance().getModelManager().getFluidStateModelSet().get(fluid.defaultFluidState());
      Material particleLocation = this.unbakedModel.textures.particle.orElse(null);
      Material baseLocation = this.unbakedModel.textures.base.orElse(null);
      Material fluidMaskLocation = this.unbakedModel.textures.fluid.orElse(null);
      Material coverLocation = this.unbakedModel.textures.cover.orElse(null);
      Baked baseSprite = baseLocation != null ? materials.get(baseLocation, DEBUG_NAME) : null;
      Baked fluidSprite = fluid != Fluids.EMPTY ? fluidModel.stillMaterial() : null;
      Baked coverSprite = coverLocation == null || this.unbakedModel.coverIsMask && baseLocation == null ? null : materials.get(coverLocation, DEBUG_NAME);
      Baked particleSprite = particleLocation != null ? materials.get(particleLocation, DEBUG_NAME) : null;
      if (particleSprite == null) {
         particleSprite = fluidSprite;
      }

      if (particleSprite == null) {
         particleSprite = baseSprite;
      }

      if (particleSprite == null && !this.unbakedModel.coverIsMask) {
         particleSprite = coverSprite;
      }

      ModelState state = BlockModelRotation.IDENTITY;
      if (this.unbakedModel.flipGas && fluid != Fluids.EMPTY && fluid.getFluidType().isLighterThanAir()) {
         state = new ComposedModelState(state, new Transformation(null, new Quaternionf(0.0F, 0.0F, 1.0F, 0.0F), null, null));
      }

      List<ItemModel> subModels = new ArrayList<>();
      ModelRenderProperties renderProperties = new ModelRenderProperties(false, particleSprite, this.itemTransforms);
      if (baseLocation != null) {
         QuadCollection quads = (QuadCollection)baker.compute(new ItemLayerKey(baseSprite, state, 0));
         subModels.add(new CuboidItemModelWrapper(List.of(), quads, renderProperties, this.transformation));
      }

      if (fluidMaskLocation != null && fluidSprite != null) {
         Baked templateSprite = materials.get(fluidMaskLocation, DEBUG_NAME);
         ModelState transformedState = new ComposedModelState(state, FLUID_TRANSFORM);
         boolean opaque = this.unbakedModel.forceOpaqueFluid;
         boolean emissive = this.unbakedModel.applyFluidLuminosity && fluid.getFluidType().getLightLevel() > 0;
         Interner interner = baker.interner();
         DynamicFluidContainerModel.ItemRenderTypes renderTypes = computeFluidItemRenderType(fluidSprite, opaque, emissive);
         Direction shadeDir = emissive ? Direction.UP : null;
         MaterialInfo fluidInfo = interner.materialInfo(
            new MaterialInfo(
               fluidSprite.sprite(),
               ChunkSectionLayer.SOLID,
               renderTypes.item,
               renderTypes.itemGlint,
               renderTypes.itemGlintSpecial,
               0,
               shadeDir,
               emissive ? 15 : 0,
               !emissive
            )
         );
         QuadCollection quads = UnbakedElementsHelper.bakeItemMaskQuads(baker, templateSprite, fluidInfo, transformedState, ExtraFaceData.DEFAULT);
         subModels.add(new CuboidItemModelWrapper(List.of(FluidContentsTint.INSTANCE), quads, renderProperties, this.transformation));
      }

      if (coverSprite != null) {
         Baked sprite = this.unbakedModel.coverIsMask ? baseSprite : coverSprite;
         ModelState transformedState = new ComposedModelState(state, COVER_TRANSFORM);
         QuadCollection quads = UnbakedElementsHelper.bakeItemMaskQuads(baker, 0, coverSprite, sprite, transformedState);
         subModels.add(new CuboidItemModelWrapper(List.of(), quads, renderProperties, this.transformation));
      }

      return new CompositeModel(subModels);
   }

   private static DynamicFluidContainerModel.ItemRenderTypes computeFluidItemRenderType(Baked material, boolean forceOpaque, boolean emissive) {
      boolean translucent = !forceOpaque && (material.forceTranslucent() || material.sprite().transparency().hasTranslucent());
      if (material.sprite().atlasLocation().equals(TextureAtlas.LOCATION_BLOCKS)) {
         if (translucent) {
            return emissive ? RENDER_TYPES_TRANSLUCENT_UNLIT_BLOCK : RENDER_TYPES_TRANSLUCENT_BLOCK;
         } else {
            return emissive ? RENDER_TYPES_CUTOUT_UNLIT_BLOCK : RENDER_TYPES_CUTOUT_BLOCK;
         }
      } else if (translucent) {
         return emissive ? RENDER_TYPES_TRANSLUCENT_UNLIT_ITEM : RENDER_TYPES_TRANSLUCENT_ITEM;
      } else {
         return emissive ? RENDER_TYPES_CUTOUT_UNLIT_ITEM : RENDER_TYPES_CUTOUT_ITEM;
      }
   }

   public void update(
      ItemStackRenderState renderState,
      ItemStack stack,
      ItemModelResolver modelResolver,
      ItemDisplayContext displayContext,
      @Nullable ClientLevel level,
      @Nullable ItemOwner owner,
      int seed
   ) {
      FluidStack fluidStack = FluidUtil.getFirstStackContained(stack);
      Fluid fluid = fluidStack.isEmpty() ? this.unbakedModel.fluid : fluidStack.getFluid();
      this.cache.computeIfAbsent(fluid, this::bakeModelForFluid).update(renderState, stack, modelResolver, displayContext, level, owner, seed);
   }

   private record ItemRenderTypes(RenderType item, RenderType itemGlint, RenderType itemGlintSpecial) {
   }

   public record Textures(Optional<Material> particle, Optional<Material> base, Optional<Material> fluid, Optional<Material> cover) {
      public static final Codec<DynamicFluidContainerModel.Textures> CODEC = RecordCodecBuilder.create(
            instance -> instance.group(
                  Material.CODEC.optionalFieldOf("particle").forGetter(DynamicFluidContainerModel.Textures::particle),
                  Material.CODEC.optionalFieldOf("base").forGetter(DynamicFluidContainerModel.Textures::base),
                  Material.CODEC.optionalFieldOf("fluid").forGetter(DynamicFluidContainerModel.Textures::fluid),
                  Material.CODEC.optionalFieldOf("cover").forGetter(DynamicFluidContainerModel.Textures::cover)
               )
               .apply(instance, DynamicFluidContainerModel.Textures::new)
         )
         .validate(
            textures -> !textures.particle.isPresent() && !textures.base.isPresent() && !textures.fluid.isPresent() && !textures.cover.isPresent()
               ? DataResult.error(() -> "Dynamic fluid container model requires at least one particle, base, fluid or cover texture.")
               : DataResult.success(textures)
         );
   }

   public record Unbaked(
      DynamicFluidContainerModel.Textures textures, Fluid fluid, boolean flipGas, boolean coverIsMask, boolean applyFluidLuminosity, boolean forceOpaqueFluid
   ) implements net.minecraft.client.renderer.item.ItemModel.Unbaked {
      public static final MapCodec<DynamicFluidContainerModel.Unbaked> MAP_CODEC = RecordCodecBuilder.mapCodec(
         instance -> instance.group(
               DynamicFluidContainerModel.Textures.CODEC.fieldOf("textures").forGetter(DynamicFluidContainerModel.Unbaked::textures),
               BuiltInRegistries.FLUID.byNameCodec().fieldOf("fluid").forGetter(DynamicFluidContainerModel.Unbaked::fluid),
               Codec.BOOL.optionalFieldOf("flip_gas", false).forGetter(DynamicFluidContainerModel.Unbaked::flipGas),
               Codec.BOOL.optionalFieldOf("cover_is_mask", true).forGetter(DynamicFluidContainerModel.Unbaked::coverIsMask),
               Codec.BOOL.optionalFieldOf("apply_fluid_luminosity", true).forGetter(DynamicFluidContainerModel.Unbaked::applyFluidLuminosity),
               Codec.BOOL.optionalFieldOf("force_opaque_fluid", true).forGetter(DynamicFluidContainerModel.Unbaked::forceOpaqueFluid)
            )
            .apply(instance, DynamicFluidContainerModel.Unbaked::new)
      );

      public Unbaked(DynamicFluidContainerModel.Textures textures, Fluid fluid, boolean flipGas, boolean coverIsMask, boolean applyFluidLuminosity) {
         this(textures, fluid, flipGas, coverIsMask, applyFluidLuminosity, true);
      }

      public MapCodec<? extends net.minecraft.client.renderer.item.ItemModel.Unbaked> type() {
         return MAP_CODEC;
      }

      public ItemModel bake(BakingContext bakingContext, Matrix4fc transformation) {
         return new DynamicFluidContainerModel(this, bakingContext, transformation);
      }

      public void resolveDependencies(Resolver resolver) {
      }
   }
}
