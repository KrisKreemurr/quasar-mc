package io.github.kriskreemurr.quasarmc.quasium.particle;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;

/**
 * Quasium particle-cull-1: particles hidden behind terrain are not drawn. Vanilla only drops particles outside the
 * view cone; a lava lake under the floor, smoke in the next room or a waterfall behind a hill were all still built
 * and drawn every frame. The main view's visible chunk sections (the game's own cave/occlusion search, which Quasar
 * Portals already uses for portals) decide: a particle whose section isn't in that list is behind something.
 *
 * <p>Only the main view (portal views have their own particle culling), never within 3 blocks of the camera, and
 * off whenever the visible list is empty. They still tick: a hidden one is where it should be when you see it.</p>
 */
public final class ParticleCulling {
    private ParticleCulling() {}

    /** set while ParticleEngine.extract runs for the main camera */
    public static boolean mainPass;

    private static final LongOpenHashSet visible = new LongOpenHashSet(4096);
    private static boolean usable;
    private static double camX, camY, camZ;
    private static long drawn, culled, leaves, windowStart = System.nanoTime();

    /** leaf-cull-1: a falling leaf hidden behind terrain was removed */
    public static void leafRemoved() { leaves++; }
    private static String line = "Particles: (no frames yet)";

    /** ParticleEngine.extract HEAD for the main camera: this frame's visible sections */
    public static void beginMain(double cx, double cy, double cz) {
        mainPass = true;
        camX = cx;
        camY = cy;
        camZ = cz;
        visible.clear();
        usable = false;
        if (!io.github.kriskreemurr.quasarmc.quasium.QuasiumConfig.particleCulling) return;
        LevelRenderer lr = Minecraft.getInstance().levelRenderer;
        if (lr == null) return;
        for (SectionRenderDispatcher.RenderSection s : lr.visibleSections()) visible.add(s.getSectionNode());
        usable = !visible.isEmpty();
    }

    public static void endMain() {
        mainPass = false;
        long now = System.nanoTime();
        if (now - windowStart >= 2_000_000_000L) {
            line = String.format(java.util.Locale.ROOT, "Particles: %d drawn/s, %d hidden behind terrain/s, %d hidden leaves removed/s (%s)",
                    drawn / 2, culled / 2, leaves / 2, io.github.kriskreemurr.quasarmc.quasium.QuasiumConfig.particleCulling ? "culling on" : "culling off");
            drawn = culled = leaves = 0;
            windowStart = now;
        }
    }

    /** whether a particle at (x, y, z) that is inside the view cone should be drawn */
    public static boolean visible(double x, double y, double z) {
        if (!mainPass) return true;
        if (!usable) { drawn++; return true; }
        double dx = x - camX, dy = y - camY, dz = z - camZ;
        if (dx * dx + dy * dy + dz * dz < 9.0) { drawn++; return true; }
        long key = SectionPos.asLong(Mth.floor(x) >> 4, Mth.floor(y) >> 4, Mth.floor(z) >> 4);
        if (visible.contains(key)) { drawn++; return true; }
        culled++;
        return false;
    }

    public static String f3Line() {
        return line;
    }
}
