package io.github.kriskreemurr.quasarmc.core.mixin;

import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Quasar MC garbage-1: {@code ChunkSectionLayer.values()} copies the enum array on every call, and LevelRenderer
 * calls it inside per-section loops (~3.7 % of render-thread allocation, 2026-12-11). The loops only read it, so
 * one shared copy serves them all.
 */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererLayersMixin {
    // Filled on first use, never in LevelRenderer's static init: touching ChunkSectionLayer that early initialised it
    // before RenderPipelines, leaving its pipelines null (crash in SectionRenderDispatcher, 2026-12-11).
    @Unique private static ChunkSectionLayer[] quasar$layers;

    @Redirect(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/chunk/ChunkSectionLayer;values()[Lnet/minecraft/client/renderer/chunk/ChunkSectionLayer;"), require = 0)
    private ChunkSectionLayer[] quasar$sharedLayers() {
        ChunkSectionLayer[] layers = quasar$layers;
        if (layers == null) quasar$layers = layers = ChunkSectionLayer.values();
        return layers;
    }
}
