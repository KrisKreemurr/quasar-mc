package io.github.kriskreemurr.quasarmc.core.render;

import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.pipeline.RenderPassLayout;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 26.4: every render pass names a {@link RenderPassLayout} (attachment formats + subpasses), and pipelines compile
 * against a subpass of it. Our passes are all simple single-subpass ones, so this hands out (and caches) the simple
 * layout that matches the textures being drawn into.
 */
public final class PassLayouts {
    private static final Map<List<GpuFormat>, RenderPassLayout> CACHE = new ConcurrentHashMap<>();

    private PassLayouts() {}

    /** layout for one colour target, optionally with a depth target */
    public static RenderPassLayout of(GpuTextureView color, @Nullable GpuTextureView depth) {
        GpuFormat c = color.texture().getFormat();
        if (depth == null) return of(c);
        return of(c, depth.texture().getFormat());
    }

    public static RenderPassLayout of(GpuTextureView color) {
        return of(color, null);
    }

    public static RenderPassLayout of(GpuFormat first, GpuFormat... more) {
        List<GpuFormat> key = new java.util.ArrayList<>(more.length + 1);
        key.add(first);
        key.addAll(List.of(more));
        return CACHE.computeIfAbsent(List.copyOf(key), k -> RenderPassLayout.simple("Quasar " + k, first, more));
    }
}
