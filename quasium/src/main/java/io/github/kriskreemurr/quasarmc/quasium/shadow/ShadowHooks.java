package io.github.kriskreemurr.quasarmc.quasium.shadow;

/** Public entry points into the (package-private) shadow code for mixins. */
public final class ShadowHooks {
    private ShadowHooks() {}

    /** A section was marked for re-meshing (block or light change, chunk arrived). */
    public static void sectionDirty(int sx, int sy, int sz) {
        BlockShadowMap.markDirty(sx, sy, sz);
    }
}
