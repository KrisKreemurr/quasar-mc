package net.neoforged.neoforge.client.model.quad;

import com.mojang.blaze3d.platform.Transparency;
import java.util.Arrays;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.FaceInfo;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.FaceInfo.VertexInfo;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.cuboid.FaceBakery;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.BakedQuad.MaterialInfo;
import net.minecraft.client.resources.model.sprite.Material.Baked;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import org.jetbrains.annotations.Contract;
import org.joml.Matrix4f;
import org.joml.Vector2f;
import org.joml.Vector2fc;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

public class MutableQuad {
   private final Vector3f[] positions = new Vector3f[]{new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f()};
   private final long[] uvs = new long[4];
   private final int[] normals = new int[4];
   private final int[] colors = new int[4];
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
   private int tintIndex = -1;
   @Nullable
   private Direction shadeOverride = null;
   private int lightEmission;
   private boolean ambientOcclusion;
   @Nullable
   private BakedQuad lastSourceQuad;

   public MutableQuad() {
      this.reset();
   }

   @Contract(
      pure = true
   )
   public float x(int vertexIndex) {
      return this.positions[vertexIndex].x;
   }

   @Contract(
      pure = true
   )
   public float y(int vertexIndex) {
      return this.positions[vertexIndex].y;
   }

   @Contract(
      pure = true
   )
   public float z(int vertexIndex) {
      return this.positions[vertexIndex].z;
   }

   @Contract(
      pure = true
   )
   public float positionComponent(int vertexIndex, int componentIndex) {
      return this.positions[vertexIndex].get(componentIndex);
   }

   @Contract(
      pure = true
   )
   public Vector3f copyPosition(int vertexIndex) {
      return new Vector3f(this.positions[vertexIndex]);
   }

   public Vector3f copyPosition(int vertexIndex, Vector3f dest) {
      Vector3f pos = this.positions[vertexIndex];
      dest.set(pos);
      return dest;
   }

   public MutableQuad setX(int vertexIndex, float x) {
      this.positions[vertexIndex].x = x;
      return this;
   }

   public MutableQuad setY(int vertexIndex, float y) {
      this.positions[vertexIndex].y = y;
      return this;
   }

   public MutableQuad setZ(int vertexIndex, float z) {
      this.positions[vertexIndex].z = z;
      return this;
   }

   public MutableQuad setPositionComponent(int vertexIndex, int componentIndex, float value) {
      this.positions[vertexIndex].setComponent(componentIndex, value);
      return this;
   }

   public MutableQuad setPosition(int vertexIndex, float x, float y, float z) {
      this.positions[vertexIndex].set(x, y, z);
      return this;
   }

   public MutableQuad setPosition(int vertexIndex, Vector3fc position) {
      this.positions[vertexIndex].set(position);
      return this;
   }

   public MutableQuad setCubeFaceFromSpriteCoords(Direction side, float left, float bottom, float right, float top, float depth) {
      this.direction = side;
      switch (side) {
         case NORTH:
            this.positions[0].set(1.0F - left, top, depth);
            this.positions[1].set(1.0F - left, bottom, depth);
            this.positions[2].set(1.0F - right, bottom, depth);
            this.positions[3].set(1.0F - right, top, depth);
            break;
         case SOUTH:
            this.positions[0].set(left, top, 1.0F - depth);
            this.positions[1].set(left, bottom, 1.0F - depth);
            this.positions[2].set(right, bottom, 1.0F - depth);
            this.positions[3].set(right, top, 1.0F - depth);
            break;
         case EAST:
            this.positions[0].set(1.0F - depth, top, 1.0F - left);
            this.positions[1].set(1.0F - depth, bottom, 1.0F - left);
            this.positions[2].set(1.0F - depth, bottom, 1.0F - right);
            this.positions[3].set(1.0F - depth, top, 1.0F - right);
            break;
         case WEST:
            this.positions[0].set(depth, top, left);
            this.positions[1].set(depth, bottom, left);
            this.positions[2].set(depth, bottom, right);
            this.positions[3].set(depth, top, right);
            break;
         case UP:
            this.positions[0].set(left, 1.0F - depth, 1.0F - top);
            this.positions[1].set(left, 1.0F - depth, 1.0F - bottom);
            this.positions[2].set(right, 1.0F - depth, 1.0F - bottom);
            this.positions[3].set(right, 1.0F - depth, 1.0F - top);
            break;
         case DOWN:
            this.positions[0].set(left, depth, top);
            this.positions[1].set(left, depth, bottom);
            this.positions[2].set(right, depth, bottom);
            this.positions[3].set(right, depth, top);
      }

      return this;
   }

   public MutableQuad setFullCubeFace(Direction side) {
      return this.setCubeFace(side, 0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
   }

   public MutableQuad setCubeFace(Direction side, Vector3fc from, Vector3fc to) {
      return this.setCubeFace(side, from.x(), from.y(), from.z(), to.x(), to.y(), to.z());
   }

   public MutableQuad setCubeFace(Direction side, float fromX, float fromY, float fromZ, float toX, float toY, float toZ) {
      this.direction = side;

      for (int i = 0; i < 4; i++) {
         VertexInfo vertexInfo = FaceInfo.fromFacing(side).getVertexInfo(i);
         this.positions[i]
            .set(
               vertexInfo.xFace().select(fromX, fromY, fromZ, toX, toY, toZ),
               vertexInfo.yFace().select(fromX, fromY, fromZ, toX, toY, toZ),
               vertexInfo.zFace().select(fromX, fromY, fromZ, toX, toY, toZ)
            );
      }

      return this;
   }

   @Contract(
      pure = true
   )
   public float u(int vertexIndex) {
      return UVPair.unpackU(this.uvs[vertexIndex]);
   }

   @Contract(
      pure = true
   )
   public float v(int vertexIndex) {
      return UVPair.unpackV(this.uvs[vertexIndex]);
   }

   @Contract(
      pure = true
   )
   public float uvComponent(int vertexIndex, int componentIndex) {
      return switch (componentIndex) {
         case 0 -> this.u(vertexIndex);
         case 1 -> this.v(vertexIndex);
         default -> throw new IllegalArgumentException("Invalid UV index: " + componentIndex);
      };
   }

   @Contract(
      pure = true
   )
   public long packedUv(int vertexIndex) {
      return this.uvs[vertexIndex];
   }

   @Contract(
      pure = true
   )
   public Vector2f copyUv(int vertexIndex) {
      return this.copyUv(vertexIndex, new Vector2f());
   }

   public Vector2f copyUv(int vertexIndex, Vector2f dest) {
      long packedUv = this.uvs[vertexIndex];
      dest.x = UVPair.unpackU(packedUv);
      dest.y = UVPair.unpackV(packedUv);
      return dest;
   }

   public MutableQuad setUv(int vertexIndex, float u, float v) {
      this.uvs[vertexIndex] = UVPair.pack(u, v);
      return this;
   }

   public MutableQuad setUv(int vertexIndex, Vector2fc uv) {
      return this.setUv(vertexIndex, uv.x(), uv.y());
   }

   public MutableQuad setUvComponent(int vertexIndex, int componentIndex, float value) {
      return switch (componentIndex) {
         case 0 -> this.setUv(vertexIndex, value, this.v(vertexIndex));
         case 1 -> this.setUv(vertexIndex, this.u(vertexIndex), value);
         default -> throw new IllegalArgumentException("Invalid UV index: " + componentIndex);
      };
   }

   public MutableQuad setPackedUv(int vertexIndex, long packedUv) {
      this.uvs[vertexIndex] = packedUv;
      return this;
   }

   public MutableQuad setUvFromSprite(int vertexIndex, float u, float v) {
      TextureAtlasSprite sprite = this.requiredSprite();
      return this.setUv(vertexIndex, sprite.getU(u), sprite.getV(v));
   }

   public MutableQuad setUvFromSprite(int vertexIndex, Vector2fc uv) {
      return this.setUvFromSprite(vertexIndex, uv.x(), uv.y());
   }

   public MutableQuad bakeUvsFromPosition() {
      return this.bakeUvsFromPosition(UVTransform.IDENTITY);
   }

   public MutableQuad bakeUvsFromPosition(UVTransform transform) {
      switch (this.direction) {
         case NORTH:
            for (int i = 0; i < 4; i++) {
               this.uvs[i] = UVPair.pack(1.0F - this.positions[i].x, 1.0F - this.positions[i].y);
            }
            break;
         case SOUTH:
            for (int i = 0; i < 4; i++) {
               this.uvs[i] = UVPair.pack(this.positions[i].x, 1.0F - this.positions[i].y);
            }
            break;
         case EAST:
            for (int i = 0; i < 4; i++) {
               this.uvs[i] = UVPair.pack(1.0F - this.positions[i].z, 1.0F - this.positions[i].y);
            }
            break;
         case WEST:
            for (int i = 0; i < 4; i++) {
               this.uvs[i] = UVPair.pack(this.positions[i].z, 1.0F - this.positions[i].y);
            }
            break;
         case UP:
            for (int i = 0; i < 4; i++) {
               this.uvs[i] = UVPair.pack(this.positions[i].x, this.positions[i].z);
            }
            break;
         case DOWN:
            for (int i = 0; i < 4; i++) {
               this.uvs[i] = UVPair.pack(this.positions[i].x, 1.0F - this.positions[i].z);
            }
      }

      if (!transform.isIdentity()) {
         for (int i = 0; i < 4; i++) {
            this.uvs[i] = transform.transformPacked(this.uvs[i]);
         }
      }

      this.transformUvsFromSpriteToAtlas();
      return this;
   }

   @Contract(
      pure = true
   )
   public int tintIndex() {
      return this.tintIndex;
   }

   public MutableQuad setTintIndex(int tintIndex) {
      this.tintIndex = tintIndex;
      return this;
   }

   @Contract(
      pure = true
   )
   public Direction direction() {
      return this.direction;
   }

   public MutableQuad setDirection(Direction direction) {
      this.direction = direction;
      return this;
   }

   @Contract(
      pure = true
   )
   @Nullable
   public TextureAtlasSprite sprite() {
      return this.sprite;
   }

   @Contract(
      pure = true
   )
   public TextureAtlasSprite requiredSprite() {
      if (this.sprite == null) {
         throw new IllegalStateException("A sprite has to be set on this quad before UVs are manipulated");
      } else {
         return this.sprite;
      }
   }

   @Contract(
      pure = true
   )
   @Nullable
   public ChunkSectionLayer chunkLayer() {
      return this.chunkLayer;
   }

   @Contract(
      pure = true
   )
   public ChunkSectionLayer requiredChunkLayer() {
      if (this.chunkLayer == null) {
         throw new IllegalStateException("A ChunkSectionLayer has to be set on this quad before baking");
      } else {
         return this.chunkLayer;
      }
   }

   @Contract(
      pure = true
   )
   @Nullable
   public RenderType itemRenderType() {
      return this.itemRenderType;
   }

   @Contract(
      pure = true
   )
   public RenderType requiredItemRenderType() {
      if (this.itemRenderType == null) {
         throw new IllegalStateException("An item RenderType has to be set on this quad before baking");
      } else {
         return this.itemRenderType;
      }
   }

   @Contract(
      pure = true
   )
   @Nullable
   public RenderType itemGlintRenderType() {
      return this.itemRenderType;
   }

   @Contract(
      pure = true
   )
   public RenderType requiredItemGlintRenderType() {
      if (this.itemGlintRenderType == null) {
         throw new IllegalStateException("An item RenderType has to be set on this quad before baking");
      } else {
         return this.itemGlintRenderType;
      }
   }

   @Contract(
      pure = true
   )
   @Nullable
   public RenderType itemGlintSpecialRenderType() {
      return this.itemGlintSpecialRenderType;
   }

   @Contract(
      pure = true
   )
   public RenderType requiredItemGlintSpecialRenderType() {
      if (this.itemGlintSpecialRenderType == null) {
         throw new IllegalStateException("An item RenderType has to be set on this quad before baking");
      } else {
         return this.itemGlintSpecialRenderType;
      }
   }

   public MutableQuad setSprite(Baked material) {
      return this.setSprite(material, getTransparency(material));
   }

   public MutableQuad setSprite(Baked material, Transparency transparency) {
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
      return this;
   }

   public MutableQuad setSprite(
      TextureAtlasSprite sprite, ChunkSectionLayer chunkLayer, RenderType itemRenderType, RenderType itemGlintRenderType, RenderType itemGlintSpecialRenderType
   ) {
      this.sprite = sprite;
      this.chunkLayer = chunkLayer;
      this.itemRenderType = itemRenderType;
      this.itemGlintRenderType = itemGlintRenderType;
      this.itemGlintSpecialRenderType = itemGlintSpecialRenderType;
      return this;
   }

   public MutableQuad setSpriteAndMoveUv(Baked material) {
      return this.setSpriteAndMoveUv(material, getTransparency(material));
   }

   public MutableQuad setSpriteAndMoveUv(Baked material, Transparency transparency) {
      this.transformUvsFromAtlasToSprite();
      this.setSprite(material, transparency);
      this.transformUvsFromSpriteToAtlas();
      return this;
   }

   public MutableQuad setSpriteAndMoveUv(
      TextureAtlasSprite sprite, ChunkSectionLayer chunkLayer, RenderType itemRenderType, RenderType itemGlintRenderType, RenderType itemGlintSpecialRenderType
   ) {
      this.transformUvsFromAtlasToSprite();
      this.setSprite(sprite, chunkLayer, itemRenderType, itemGlintRenderType, itemGlintSpecialRenderType);
      this.transformUvsFromSpriteToAtlas();
      return this;
   }

   @Contract(
      pure = true
   )
   @Nullable
   public Direction shadeOverride() {
      return this.shadeOverride;
   }

   public MutableQuad setShadeOverride(@Nullable Direction shadeOverride) {
      this.shadeOverride = shadeOverride;
      return this;
   }

   @Contract(
      pure = true
   )
   public int lightEmission() {
      return this.lightEmission;
   }

   public MutableQuad setLightEmission(int lightEmission) {
      this.lightEmission = lightEmission;
      return this;
   }

   @Contract(
      pure = true
   )
   public float normalX(int vertexIndex) {
      return this.normalComponent(vertexIndex, 0);
   }

   @Contract(
      pure = true
   )
   public float normalY(int vertexIndex) {
      return this.normalComponent(vertexIndex, 1);
   }

   @Contract(
      pure = true
   )
   public float normalZ(int vertexIndex) {
      return this.normalComponent(vertexIndex, 2);
   }

   @Contract(
      pure = true
   )
   public float normalComponent(int vertexIndex, int componentIndex) {
      int packedNormal = this.normals[vertexIndex];
      return BakedNormals.isUnspecified(packedNormal) ? Float.NaN : BakedNormals.unpackComponent(packedNormal, componentIndex);
   }

   @Contract(
      pure = true
   )
   public int packedNormal(int vertexIndex) {
      return this.normals[vertexIndex];
   }

   @Contract(
      pure = true
   )
   public Vector3f copyNormal(int vertexIndex) {
      return this.copyNormal(vertexIndex, new Vector3f());
   }

   public Vector3f copyNormal(int vertexIndex, Vector3f dest) {
      return BakedNormals.unpack(this.normals[vertexIndex], dest);
   }

   public MutableQuad setNormal(int vertexIndex, float x, float y, float z) {
      this.normals[vertexIndex] = BakedNormals.pack(x, y, z);
      return this;
   }

   public MutableQuad setNormal(int vertexIndex, Vector3fc normal) {
      this.normals[vertexIndex] = BakedNormals.pack(normal);
      return this;
   }

   public MutableQuad setNormalComponent(int vertexIndex, int componentIndex, float value) {
      int normal = this.normals[vertexIndex];
      float x;
      float y;
      float z;
      if (BakedNormals.isUnspecified(normal)) {
         x = 0.0F;
         y = 0.0F;
         z = 0.0F;
      } else {
         x = BakedNormals.unpackX(normal);
         y = BakedNormals.unpackY(normal);
         z = BakedNormals.unpackZ(normal);
      }

      switch (componentIndex) {
         case 0:
            x = value;
            break;
         case 1:
            y = value;
            break;
         case 2:
            z = value;
            break;
         default:
            throw new IllegalArgumentException();
      }

      this.normals[vertexIndex] = BakedNormals.pack(x, y, z);
      return this;
   }

   public MutableQuad setPackedNormal(int vertexIndex, int packedNormal) {
      this.normals[vertexIndex] = packedNormal;
      return this;
   }

   public MutableQuad setNormal(BakedNormals bakedNormals) {
      this.normals[0] = bakedNormals.normal(0);
      this.normals[1] = bakedNormals.normal(1);
      this.normals[2] = bakedNormals.normal(2);
      this.normals[3] = bakedNormals.normal(3);
      return this;
   }

   public MutableQuad recomputeNormals(boolean updateDirection) {
      int normal = BakedNormals.computeQuadNormal(this.positions[0], this.positions[1], this.positions[2], this.positions[3]);
      Arrays.fill(this.normals, normal);
      if (updateDirection) {
         float nX = BakedNormals.unpackX(normal);
         float nY = BakedNormals.unpackY(normal);
         float nZ = BakedNormals.unpackZ(normal);
         this.setDirection(Direction.getApproximateNearest(nX, nY, nZ));
      }

      return this;
   }

   @Contract(
      pure = true
   )
   public int color(int vertexIndex) {
      return this.colors[vertexIndex];
   }

   public MutableQuad setColor(int packedColor) {
      this.colors[0] = packedColor;
      this.colors[1] = packedColor;
      this.colors[2] = packedColor;
      this.colors[3] = packedColor;
      return this;
   }

   public MutableQuad setColor(int vertexIndex, int packedColor) {
      this.colors[vertexIndex] = packedColor;
      return this;
   }

   public MutableQuad setColor(int vertexIndex, int r, int g, int b, int a) {
      return this.setColor(vertexIndex, ARGB.color(a, r, g, b));
   }

   public MutableQuad setColor(BakedColors bakedColors) {
      this.colors[0] = bakedColors.color(0);
      this.colors[1] = bakedColors.color(1);
      this.colors[2] = bakedColors.color(2);
      this.colors[3] = bakedColors.color(3);
      return this;
   }

   @Contract(
      pure = true
   )
   public boolean hasAmbientOcclusion() {
      return this.ambientOcclusion;
   }

   public MutableQuad setAmbientOcclusion(boolean ambientOcclusion) {
      this.ambientOcclusion = ambientOcclusion;
      return this;
   }

   public MutableQuad setFrom(BakedQuad quad) {
      this.lastSourceQuad = quad;

      for (int i = 0; i < 4; i++) {
         this.positions[i].set(quad.position(i));
         this.normals[i] = quad.bakedNormals().normal(i);
         this.colors[i] = quad.bakedColors().color(i);
         this.uvs[i] = quad.packedUV(i);
      }

      this.direction = quad.direction();
      MaterialInfo materialInfo = quad.materialInfo();
      this.sprite = materialInfo.sprite();
      this.chunkLayer = materialInfo.layer();
      this.itemRenderType = materialInfo.itemRenderType();
      this.itemGlintRenderType = materialInfo.itemGlintRenderType();
      this.itemGlintSpecialRenderType = materialInfo.itemGlintSpecialRenderType();
      this.tintIndex = materialInfo.tintIndex();
      this.shadeOverride = materialInfo.shadeDirectionOverride();
      this.lightEmission = materialInfo.lightEmission();
      this.ambientOcclusion = materialInfo.ambientOcclusion();
      return this;
   }

   private void transformUvsFromSpriteToAtlas() {
      TextureAtlasSprite sprite = this.requiredSprite();

      for (int i = 0; i < 4; i++) {
         long packedUv = this.packedUv(i);
         this.setUv(i, sprite.getU(UVPair.unpackU(packedUv)), sprite.getV(UVPair.unpackV(packedUv)));
      }
   }

   private void transformUvsFromAtlasToSprite() {
      TextureAtlasSprite sprite = this.requiredSprite();
      float uOrigin = sprite.getU0();
      float vOrigin = sprite.getV0();
      float uWidth = sprite.getU1() - uOrigin;
      float vWidth = sprite.getV1() - vOrigin;

      for (int i = 0; i < 4; i++) {
         long packedUv = this.packedUv(i);
         float u = (UVPair.unpackU(packedUv) - uOrigin) / uWidth;
         float v = (UVPair.unpackV(packedUv) - vOrigin) / vWidth;
         this.setUv(i, u, v);
      }
   }

   @Contract(
      pure = true
   )
   public BakedQuad toBakedQuad() {
      TextureAtlasSprite sprite = this.requiredSprite();
      ChunkSectionLayer chunkLayer = this.requiredChunkLayer();
      RenderType itemRenderType = this.requiredItemRenderType();
      RenderType itemGlintRenderType = this.requiredItemGlintRenderType();
      RenderType itemGlintSpecialRenderType = this.requiredItemGlintSpecialRenderType();
      Vector3fc pos0;
      Vector3fc pos1;
      Vector3fc pos2;
      Vector3fc pos3;
      MaterialInfo materialInfo;
      BakedNormals bakedNormals;
      BakedColors bakedColors;
      if (this.lastSourceQuad != null) {
         pos0 = reuseVector(this.lastSourceQuad, this.positions[0]);
         pos1 = reuseVector(this.lastSourceQuad, this.positions[1]);
         pos2 = reuseVector(this.lastSourceQuad, this.positions[2]);
         pos3 = reuseVector(this.lastSourceQuad, this.positions[3]);
         MaterialInfo srcInfo = this.lastSourceQuad.materialInfo();
         boolean canReuseMaterialInfo = sprite == srcInfo.sprite()
            && chunkLayer == srcInfo.layer()
            && itemRenderType == srcInfo.itemRenderType()
            && itemGlintRenderType == srcInfo.itemGlintRenderType()
            && itemGlintSpecialRenderType == srcInfo.itemGlintSpecialRenderType()
            && this.tintIndex == srcInfo.tintIndex()
            && this.shadeOverride == srcInfo.shadeDirectionOverride()
            && this.lightEmission == srcInfo.lightEmission()
            && this.ambientOcclusion == srcInfo.ambientOcclusion();
         if (canReuseMaterialInfo) {
            materialInfo = srcInfo;
         } else {
            materialInfo = new MaterialInfo(
               sprite,
               chunkLayer,
               itemRenderType,
               itemGlintRenderType,
               itemGlintSpecialRenderType,
               this.tintIndex,
               this.shadeOverride,
               this.lightEmission,
               this.ambientOcclusion
            );
         }

         bakedNormals = this.lastSourceQuad.bakedNormals();

         for (int i = 0; i < 4; i++) {
            if (bakedNormals.normal(i) != this.normals[i]) {
               bakedNormals = BakedNormals.of(this.normals[0], this.normals[1], this.normals[2], this.normals[3]);
               break;
            }
         }

         bakedColors = this.lastSourceQuad.bakedColors();

         for (int ix = 0; ix < 4; ix++) {
            if (bakedColors.color(ix) != this.colors[ix]) {
               bakedColors = BakedColors.of(this.colors[0], this.colors[1], this.colors[2], this.colors[3]);
               break;
            }
         }
      } else {
         pos0 = new Vector3f(this.positions[0]);
         pos1 = new Vector3f(this.positions[1]);
         pos2 = new Vector3f(this.positions[2]);
         pos3 = new Vector3f(this.positions[3]);
         materialInfo = new MaterialInfo(
            sprite,
            chunkLayer,
            itemRenderType,
            itemGlintRenderType,
            itemGlintSpecialRenderType,
            this.tintIndex,
            this.shadeOverride,
            this.lightEmission,
            this.ambientOcclusion
         );
         bakedNormals = BakedNormals.of(this.normals[0], this.normals[1], this.normals[2], this.normals[3]);
         bakedColors = BakedColors.of(this.colors[0], this.colors[1], this.colors[2], this.colors[3]);
      }

      return new BakedQuad(pos0, pos1, pos2, pos3, this.uvs[0], this.uvs[1], this.uvs[2], this.uvs[3], this.direction, materialInfo, bakedNormals, bakedColors);
   }

   private static Vector3fc reuseVector(BakedQuad quad, Vector3f position) {
      for (int i = 0; i < 4; i++) {
         if (quad.position(i).equals(position)) {
            return quad.position(i);
         }
      }

      return new Vector3f(position);
   }

   public MutableQuad transform(Matrix4f rotation) {
      Vector3f tmp = null;

      for (int i = 0; i < 4; i++) {
         rotation.transformPosition(this.positions[i]);
         int normal = this.normals[i];
         if (!BakedNormals.isUnspecified(normal)) {
            tmp = BakedNormals.unpack(normal, tmp);
            rotation.transformDirection(tmp);
            this.normals[i] = BakedNormals.pack(tmp);
         }
      }

      return this;
   }

   public MutableQuad recalculateWinding() {
      FaceBakery.recalculateWinding(this.positions, this.uvs, this.direction, this.colors, this.normals);
      return this;
   }

   public MutableQuad copy() {
      return this.copyInto(new MutableQuad());
   }

   public MutableQuad copyInto(MutableQuad dest) {
      for (int i = 0; i < 4; i++) {
         dest.positions[i].set(this.positions[i]);
      }

      System.arraycopy(this.uvs, 0, dest.uvs, 0, this.uvs.length);
      System.arraycopy(this.normals, 0, dest.normals, 0, this.normals.length);
      System.arraycopy(this.colors, 0, dest.colors, 0, this.colors.length);
      dest.direction = this.direction;
      dest.sprite = this.sprite;
      dest.chunkLayer = this.chunkLayer;
      dest.itemRenderType = this.itemRenderType;
      dest.itemGlintRenderType = this.itemGlintRenderType;
      dest.itemGlintSpecialRenderType = this.itemGlintSpecialRenderType;
      dest.tintIndex = this.tintIndex;
      dest.shadeOverride = this.shadeOverride;
      dest.lightEmission = this.lightEmission;
      dest.ambientOcclusion = this.ambientOcclusion;
      dest.lastSourceQuad = this.lastSourceQuad;
      return dest;
   }

   public MutableQuad reset() {
      for (int i = 0; i < 4; i++) {
         this.positions[i].set(0.0F, 0.0F, 0.0F);
      }

      Arrays.fill(this.uvs, 0L);
      Arrays.fill(this.normals, 0);
      Arrays.fill(this.colors, -1);
      this.direction = Direction.DOWN;
      this.sprite = null;
      this.chunkLayer = null;
      this.itemRenderType = null;
      this.itemGlintRenderType = null;
      this.itemGlintSpecialRenderType = null;
      this.tintIndex = -1;
      this.shadeOverride = null;
      this.lightEmission = 0;
      this.ambientOcclusion = false;
      this.lastSourceQuad = null;
      return this;
   }

   private static Transparency getTransparency(Baked material) {
      Transparency spriteTransparency = material.sprite().contents().transparency();
      return material.forceTranslucent() ? Transparency.TRANSLUCENT : spriteTransparency;
   }
}
