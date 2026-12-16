package io.github.kriskreemurr.quasarmc.quasium.world;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.client.renderer.chunk.SectionMesh;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.client.renderer.culling.Frustum;

import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

/**
 * be-sections-1: Minecraft collects block entities (chests, signs, banners...) by walking every visible chunk
 * section each frame and asking its mesh for a list that is almost always empty (~3.9% of the render thread with
 * Meshelium's large visible list). This keeps, per section dispatcher, the few sections whose mesh has renderable
 * block entities, updated when a mesh is set or a section reset. The frame then walks only those that are in the
 * view frustum; per-block-entity frustum and occlusion (Entity Culling) checks still run as before.
 * -Dquasium.blockEntitySections=false restores vanilla's walk.
 */
public final class BlockEntitySections {
    public static final boolean ENABLED = !"false".equals(System.getProperty("quasium.blockEntitySections"));
    private static final Map<SectionRenderDispatcher, Set<SectionRenderDispatcher.RenderSection>> BY_DISPATCHER =
            Collections.synchronizedMap(new WeakHashMap<>());
    private static final ObjectArrayList<SectionRenderDispatcher.RenderSection> FRAME = new ObjectArrayList<>();
    private static int lastTracked, lastWalked;

    private BlockEntitySections() {}

    private static Set<SectionRenderDispatcher.RenderSection> set(SectionRenderDispatcher d) {
        return BY_DISPATCHER.computeIfAbsent(d, k -> ConcurrentHashMap.newKeySet());
    }

    /** A section's mesh changed (any thread). */
    public static void meshSet(SectionRenderDispatcher d, SectionRenderDispatcher.RenderSection section, SectionMesh mesh) {
        if (d == null) return;
        if (mesh != null && !mesh.getRenderableBlockEntities().isEmpty()) set(d).add(section);
        else set(d).remove(section);
    }

    public static void reset(SectionRenderDispatcher d, SectionRenderDispatcher.RenderSection section) {
        if (d == null) return;
        Set<SectionRenderDispatcher.RenderSection> s = BY_DISPATCHER.get(d);
        if (s != null) s.remove(section);
    }

    /** Render thread: the sections to walk this frame instead of the whole visible list. */
    public static ObjectArrayList<SectionRenderDispatcher.RenderSection> frame(SectionRenderDispatcher d, Frustum frustum) {
        FRAME.clear();
        Set<SectionRenderDispatcher.RenderSection> s = d == null ? null : BY_DISPATCHER.get(d);
        if (s != null) {
            for (SectionRenderDispatcher.RenderSection section : s) {
                if (section.getBoundingBox() != null && frustum.isVisible(section.getBoundingBox())) FRAME.add(section);
            }
            lastTracked = s.size();
        } else {
            lastTracked = 0;
        }
        lastWalked = FRAME.size();
        return FRAME;
    }

    public static String f3Line() {
        if (!ENABLED) return "Block entity sections: off (vanilla walk)";
        return "Block entity sections: " + lastTracked + " tracked, " + lastWalked + " in view this frame";
    }
}
