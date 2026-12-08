package io.github.kriskreemurr.quasarmc.unbound.hud;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

/**
 * Picks the HUD art that lands on whole screen pixels at the current GUI scale.
 * Double-resolution sprites (under {@code hud/2x/}) are pixel-perfect only at even GUI scales
 * (2, 4, 6: one art pixel = whole screen pixels); at odd scales (3, 5) they would come out
 * 1.5 / 2.5 pixels wide and wobble, so the normal-resolution sprite is used instead.
 * Both versions are drawn at the same size, so the HUD layout never changes.
 *
 * <p>Off since 2026-12-07: the user went back to the normal-resolution HUD (their GUI scale is 3).
 * To bring a double-resolution set back, put it under {@code hud/2x/} and set {@link #DOUBLE_RES_ART}.
 */
public final class HudArt {
    /** A full {@code hud/2x/} set exists (every sprite drawn through {@link Pair}). */
    static final boolean DOUBLE_RES_ART = false;

    private HudArt() {}

    /** True when double-resolution art is pixel-perfect right now. */
    public static boolean doubleRes() {
        return DOUBLE_RES_ART && Minecraft.getInstance().getWindow().getGuiScale() % 2 == 0;
    }

    /** A sprite pair: the normal id and its {@code hud/2x/...} twin. */
    public record Pair(Identifier normal, Identifier doubled) {
        public Identifier get() {
            return doubleRes() ? doubled : normal;
        }
    }

    /** {@code path} under {@code hud/}, e.g. "thirst/thirst_full". */
    public static Pair of(String namespace, String path) {
        return new Pair(Identifier.fromNamespaceAndPath(namespace, "hud/" + path),
                Identifier.fromNamespaceAndPath(namespace, "hud/2x/" + path));
    }
}
