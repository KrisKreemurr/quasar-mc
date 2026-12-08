package io.github.kriskreemurr.quasarmc.unbound.hud;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

/**
 * Picks the HUD art that lands on whole screen pixels at the current GUI scale.
 * Double-resolution sprites (under {@code hud/2x/}) are pixel-perfect only at even GUI scales
 * (2, 4, 6: one art pixel = whole screen pixels); at odd scales (3, 5) they would come out
 * 1.5 / 2.5 pixels wide and wobble, so the normal-resolution sprite is used instead.
 * Both versions are drawn at the same size, so the HUD layout never changes.
 */
public final class HudArt {
    private HudArt() {}

    /** True when double-resolution art is pixel-perfect right now. */
    public static boolean doubleRes() {
        return Minecraft.getInstance().getWindow().getGuiScale() % 2 == 0;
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
