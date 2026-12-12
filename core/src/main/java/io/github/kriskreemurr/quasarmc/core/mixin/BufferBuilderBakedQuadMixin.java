package io.github.kriskreemurr.quasarmc.core.mixin;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.util.ARGB;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * Quasar MC garbage-1: {@code VertexConsumer.putBakedQuad} (block models on entities, held items) made 5 new
 * {@code Vector3f} per quad: ~11 % of the render thread's allocation in the 2026-12-11 profile. BufferBuilder gets its
 * own copy of the method with two reused vectors (one builder per thread, so no sharing). Same math as vanilla.
 */
@Mixin(BufferBuilder.class)
public abstract class BufferBuilderBakedQuadMixin implements VertexConsumer {
    @Unique private final Vector3f quasar$normal = new Vector3f();
    @Unique private final Vector3f quasar$pos = new Vector3f();

    @Override
    public void putBakedQuad(PoseStack.Pose pose, BakedQuad quad, QuadInstance instance) {
        Vector3fc normalVec = quad.direction().getUnitVec3f();
        Matrix4f matrix = pose.pose();
        Vector3f normal = pose.transformNormal(normalVec, this.quasar$normal);
        int lightEmission = quad.materialInfo().lightEmission();

        for (int vertex = 0; vertex < 4; vertex++) {
            Vector3fc position = quad.position(vertex);
            long packedUv = quad.packedUV(vertex);
            // 26.4: tint is one colour per quad, per-vertex shading moved to a separate brightness value.
            int vertexColor = ARGB.scaleRGB(ARGB.multiply(instance.getColor(), quad.bakedColors().color(vertex)), instance.getBrightness(vertex));
            int light = instance.getLightCoordsWithEmission(vertex, lightEmission);
            Vector3f pos = matrix.transformPosition(position, this.quasar$pos);
            float u = UVPair.unpackU(packedUv);
            float v = UVPair.unpackV(packedUv);
            this.applyBakedNormals(normal, quad.bakedNormals(), vertex, pose.normal());
            this.addVertex(pos.x(), pos.y(), pos.z(), vertexColor, u, v, instance.overlayCoords(), light, normal.x(), normal.y(), normal.z());
        }
    }
}
