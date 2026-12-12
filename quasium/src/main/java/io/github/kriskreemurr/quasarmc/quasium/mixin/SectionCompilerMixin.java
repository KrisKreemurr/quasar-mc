package io.github.kriskreemurr.quasarmc.quasium.mixin;

import com.mojang.blaze3d.vertex.MeshData;
import io.github.kriskreemurr.quasarmc.quasium.FaceBucketHolder;
import io.github.kriskreemurr.quasarmc.quasium.FaceBuckets;
import io.github.kriskreemurr.quasarmc.quasium.Quasium;
import io.github.kriskreemurr.quasarmc.quasium.light.RoundLight;
import net.minecraft.client.renderer.chunk.RenderSectionRegion;
import net.minecraft.core.SectionPos;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.chunk.SectionCompiler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;

/** After a chunk section is built (on a worker thread, before upload), group its quads by facing. */
@Mixin(SectionCompiler.class)
public class SectionCompilerMixin {
    @Unique private static boolean quasium$warned;

    /** Round light: compute the section's light field before any block is meshed. */
    @Inject(
            method = "compile(Lnet/minecraft/core/SectionPos;Lnet/minecraft/client/renderer/chunk/RenderSectionRegion;Lcom/mojang/blaze3d/vertex/VertexSorting;Lnet/minecraft/client/renderer/SectionBufferBuilderPack;Ljava/util/List;)Lnet/minecraft/client/renderer/chunk/SectionCompiler$Results;",
            at = @At("HEAD"))
    private void quasium$roundLightBegin(SectionPos section, RenderSectionRegion region,
                                         com.mojang.blaze3d.vertex.VertexSorting sorting,
                                         net.minecraft.client.renderer.SectionBufferBuilderPack buffers,
                                         java.util.List<?> extra,
                                         CallbackInfoReturnable<SectionCompiler.Results> cir) {
        RoundLight.begin(section, region);
    }

    @Inject(
            method = "compile(Lnet/minecraft/core/SectionPos;Lnet/minecraft/client/renderer/chunk/RenderSectionRegion;Lcom/mojang/blaze3d/vertex/VertexSorting;Lnet/minecraft/client/renderer/SectionBufferBuilderPack;Ljava/util/List;)Lnet/minecraft/client/renderer/chunk/SectionCompiler$Results;",
            at = @At("RETURN"))
    private void quasium$bucketFaces(SectionPos section, RenderSectionRegion region,
                                     com.mojang.blaze3d.vertex.VertexSorting sorting,
                                     net.minecraft.client.renderer.SectionBufferBuilderPack buffers,
                                     java.util.List<?> extra,
                                     CallbackInfoReturnable<SectionCompiler.Results> cir) {
        SectionCompiler.Results results = cir.getReturnValue();
        // colored light for vanilla terrain (no Meshelium on this GPU): before round light's per-build state ends
        if (results != null && io.github.kriskreemurr.quasarmc.quasium.light.VanillaColorLight.vanillaTerrain()) {
            boolean color = io.github.kriskreemurr.quasarmc.quasium.light.VanillaColorLight.active();
            for (java.util.Iterator<Map.Entry<ChunkSectionLayer, MeshData>> it = results.renderedLayers.entrySet().iterator(); it.hasNext(); ) {
                Map.Entry<ChunkSectionLayer, MeshData> e = it.next();
                if (color) io.github.kriskreemurr.quasarmc.quasium.light.VanillaColorLight.bake(section, e.getValue(), e.getKey());
                MeshData kept = io.github.kriskreemurr.quasarmc.quasium.light.VanillaSmartLeaves.apply(section, e.getKey(), e.getValue());
                if (kept == null) it.remove(); // every face was an inside leaf face
                else e.setValue(kept);
            }
        }
        RoundLight.end();
        if (results == null) return;
        FaceBuckets[] buckets = null;
        try {
            for (Map.Entry<ChunkSectionLayer, MeshData> e : results.renderedLayers.entrySet()) {
                ChunkSectionLayer layer = e.getKey();
                if (layer.translucent() || e.getValue() == null) continue;
                if (!layer.pipeline(false, false, false, false, null, false).isCull()) continue; // two-sided geometry: never skip faces
                FaceBuckets b = FaceBuckets.sortInPlace(e.getValue(), layer);
                if (b == null) continue;
                if (buckets == null) buckets = new FaceBuckets[ChunkSectionLayer.values().length];
                buckets[layer.ordinal()] = b;
            }
        } catch (Throwable t) {
            buckets = null; // fall back to normal drawing for this section
            if (!quasium$warned) {
                quasium$warned = true;
                Quasium.LOGGER.error("Quasium face bucketing failed; this section draws normally", t);
            }
        }
        ((FaceBucketHolder) (Object) results).quasium$setBuckets(buckets);
    }
}
