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

    /**
     * Leaf occlusion: vanilla's section visibility graph only counts solid-render blocks as walls, and leaves never
     * are, so a forest hides nothing on the CPU: every section behind a canopy stays "visible" and costs per-section
     * work each frame (block entities, entity checks, terrain lists). Interior leaves - all six neighbours leaves or
     * solid - count as walls here. The outer leaf layer stays see-through, so tree edges and single-layer leaves look
     * the same; only what's behind a canopy's thick core is culled. Quasium config {@code leafOcclusion}.
     */
    @com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(
            method = "compile(Lnet/minecraft/core/SectionPos;Lnet/minecraft/client/renderer/chunk/RenderSectionRegion;Lcom/mojang/blaze3d/vertex/VertexSorting;Lnet/minecraft/client/renderer/SectionBufferBuilderPack;Ljava/util/List;)Lnet/minecraft/client/renderer/chunk/SectionCompiler$Results;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;isSolidRender()Z"))
    private boolean quasium$leafOcclusion(net.minecraft.world.level.block.state.BlockState state,
                                          com.llamalad7.mixinextras.injector.wrapoperation.Operation<Boolean> original,
                                          @com.llamalad7.mixinextras.sugar.Local(argsOnly = true) RenderSectionRegion region,
                                          @com.llamalad7.mixinextras.sugar.Local(ordinal = 2) net.minecraft.core.BlockPos pos) {
        if (original.call(state)) return true;
        if (!io.github.kriskreemurr.quasarmc.quasium.QuasiumConfig.leafOcclusion
                || !state.is(net.minecraft.tags.BlockTags.LEAVES)) return false;
        net.minecraft.core.BlockPos.MutableBlockPos n = new net.minecraft.core.BlockPos.MutableBlockPos();
        for (net.minecraft.core.Direction d : quasium$DIRS) {
            n.setWithOffset(pos, d);
            net.minecraft.world.level.block.state.BlockState s = region.getBlockState(n);
            if (!s.is(net.minecraft.tags.BlockTags.LEAVES) && !s.isSolidRender()) return false;
        }
        return true;
    }

    @Unique private static final net.minecraft.core.Direction[] quasium$DIRS = net.minecraft.core.Direction.values();
}
