package io.github.kriskreemurr.quasarmc.core.render;

/**
 * One entity the client should not draw, cast shadows for, or impostor right now.
 * Quasar Studio sets it to the local player while its free camera is out, so the body
 * left behind doesn't hang in the view. Shared through Core so Quasium's shadows see it.
 */
public final class HiddenEntities {
    private static volatile int hiddenId = Integer.MIN_VALUE;

    private HiddenEntities() {}

    public static void hide(int entityId) { hiddenId = entityId; }

    public static void clear() { hiddenId = Integer.MIN_VALUE; }

    public static boolean isHidden(int entityId) { return entityId == hiddenId; }
}
