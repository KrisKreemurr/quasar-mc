package net.neoforged.neoforge.client.model.pipeline;

import com.mojang.blaze3d.platform.Transparency;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.vertex.VertexFormatElement;
import java.util.Arrays;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.ModelBaker.Interner;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.BakedQuad.MaterialInfo;
import net.minecraft.client.resources.model.sprite.Material.Baked;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.neoforged.neoforge.client.model.quad.BakedColors;
import net.neoforged.neoforge.client.model.quad.BakedNormals;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

public class QuadBakingVertexConsumer implements VertexConsumer {
   private final Vector3f[] positions = new Vector3f[4];
   private final long[] uvs = new long[4];
   private final int[] normals = new int[4];
   private final int[] colors = new int[4];
   private int vertexIndex = 0;
   private boolean building = false;
   private int tintIndex = -1;
   private Direction direction = Direction.DOWN;
   @Nullable
   private TextureAtlasSprite sprite;
   @Nullable
   private ChunkSectionLayer chunkLayer;
   @Nullable
   private RenderType itemRenderType;
   @Nullable
   private RenderType itemGlintRenderType;
   @Nullable
   private RenderType itemGlintSpecialRenderType;
   @Nullable
   private Direction shadeOverride;
   private int lightEmission;
   private boolean ambientOcclusion;

   public QuadBakingVertexConsumer() {
      this.clear();
   }

   public VertexConsumer addVertex(float x, float y, float z) {
      if (this.building && ++this.vertexIndex > 4) {
         throw new IllegalStateException("Expected quad export after fourth vertex");
      } else {
         this.building = true;
         this.positions[this.vertexIndex].set(x, y, z);
         return this;
      }
   }

   public VertexConsumer setNormal(float x, float y, float z) {
      this.normals[this.vertexIndex] = BakedNormals.pack(x, y, z);
      return this;
   }

   public VertexConsumer setColor(int packedColor) {
      this.colors[this.vertexIndex] = packedColor;
      return this;
   }

   public VertexConsumer setColor(int r, int g, int b, int a) {
      return this.setColor(ARGB.color(a, r, g, b));
   }

   public VertexConsumer setUv(float u, float v) {
      this.uvs[this.vertexIndex] = UVPair.pack(u, v);
      return this;
   }

   public VertexConsumer setUv1(int u, int v) {
      return this;
   }

   public VertexConsumer setUv2(int u, int v) {
      return this;
   }

   public VertexConsumer setUv3(float u, float v) {
      return this;
   }

   public VertexConsumer misc(VertexFormatElement element, int... rawData) {
      return this;
   }

   public VertexConsumer setLineWidth(float lineWidth) {
      return this;
   }

   public void setTintIndex(int tintIndex) {
      this.tintIndex = tintIndex;
   }

   public void setDirection(Direction direction) {
      this.direction = direction;
   }

   public void setSprite(Baked material) {
      this.setSprite(material, material.forceTranslucent() ? Transparency.TRANSLUCENT : material.sprite().transparency());
   }

   public void setSprite(Baked material, Transparency transparency) {
      RenderType itemRenderType;
      RenderType itemGlintRenderType;
      RenderType itemGlintSpecialRenderType;
      if (material.sprite().atlasLocation().equals(TextureAtlas.LOCATION_BLOCKS)) {
         itemRenderType = transparency.hasTranslucent() ? Sheets.translucentBlockItemSheet() : Sheets.cutoutBlockItemSheet();
         itemGlintRenderType = transparency.hasTranslucent() ? Sheets.translucentBlockItemGlintSheet() : Sheets.cutoutBlockItemGlintSheet();
         itemGlintSpecialRenderType = transparency.hasTranslucent()
            ? Sheets.translucentBlockItemGlintSpecialSheet()
            : Sheets.cutoutBlockItemGlintSpecialSheet();
      } else {
         itemRenderType = transparency.hasTranslucent() ? Sheets.translucentItemSheet() : Sheets.cutoutItemSheet();
         itemGlintRenderType = transparency.hasTranslucent() ? Sheets.translucentItemGlintSheet() : Sheets.cutoutItemGlintSheet();
         itemGlintSpecialRenderType = transparency.hasTranslucent() ? Sheets.translucentItemGlintSpecialSheet() : Sheets.cutoutItemGlintSpecialSheet();
      }

      this.setSprite(material.sprite(), ChunkSectionLayer.byTransparency(transparency), itemRenderType, itemGlintRenderType, itemGlintSpecialRenderType);
   }

   public void setSprite(
      TextureAtlasSprite sprite, ChunkSectionLayer chunkLayer, RenderType itemRenderType, RenderType itemGlintRenderType, RenderType itemGlintSpecialRenderType
   ) {
      this.sprite = sprite;
      this.chunkLayer = chunkLayer;
      this.itemRenderType = itemRenderType;
      this.itemGlintRenderType = itemGlintRenderType;
      this.itemGlintSpecialRenderType = itemGlintSpecialRenderType;
   }

   public void setShadeOverride(@Nullable Direction shadeOverride) {
      this.shadeOverride = shadeOverride;
   }

   public void setLightEmission(int lightEmission) {
      this.lightEmission = lightEmission;
   }

   public void setAmbientOcclusion(boolean ambientOcclusion) {
      this.ambientOcclusion = ambientOcclusion;
   }

   public BakedQuad bakeQuad() {
      return this.bakeQuad(null);
   }

   public BakedQuad bakeQuad(@Nullable Interner interner) {
      if (!this.building || ++this.vertexIndex != 4) {
         throw new IllegalStateException("Not enough vertices available. Vertices in buffer: " + this.vertexIndex);
      } else if (this.sprite == null) {
         throw new IllegalStateException("No sprite set");
      } else if (this.chunkLayer == null) {
         throw new IllegalStateException("No ChunkSectionLayer set");
      } else if (this.itemRenderType == null) {
         throw new IllegalStateException("No item RenderType set");
      } else if (this.itemGlintRenderType == null) {
         throw new IllegalStateException("No item glint RenderType set");
      } else if (this.itemGlintSpecialRenderType == null) {
         throw new IllegalStateException("No item glint special RenderType set");
      } else {
         MaterialInfo materialInfo = new MaterialInfo(
            this.sprite,
            this.chunkLayer,
            this.itemRenderType,
            this.itemGlintRenderType,
            this.itemGlintSpecialRenderType,
            this.tintIndex,
            this.shadeOverride,
            this.lightEmission,
            this.ambientOcclusion
         );
         BakedNormals bakedNormals = BakedNormals.of(this.normals[0], this.normals[1], this.normals[2], this.normals[3]);
         BakedColors bakedColors = BakedColors.of(this.colors[0], this.colors[1], this.colors[2], this.colors[3]);
         if (interner != null) {
            materialInfo = interner.materialInfo(materialInfo);
            bakedNormals = interner.normals(bakedNormals);
            bakedColors = interner.colors(bakedColors);
         }

         BakedQuad quad = new BakedQuad(
            this.positions[0],
            this.positions[1],
            this.positions[2],
            this.positions[3],
            this.uvs[0],
            this.uvs[1],
            this.uvs[2],
            this.uvs[3],
            this.direction,
            materialInfo,
            bakedNormals,
            bakedColors
         );
         this.clear();
         return quad;
      }
   }

   private void clear() {
      this.vertexIndex = 0;
      this.building = false;
      Arrays.setAll(this.positions, var0 -> new Vector3f());
      Arrays.fill(this.uvs, 0L);
      Arrays.fill(this.normals, 0);
      Arrays.fill(this.colors, -1);
      this.direction = Direction.DOWN;
      this.sprite = null;
      this.chunkLayer = null;
      this.itemRenderType = null;
      this.itemGlintRenderType = null;
      this.itemGlintSpecialRenderType = null;
      this.shadeOverride = null;
      this.lightEmission = 0;
      this.ambientOcclusion = true;
   }
}
