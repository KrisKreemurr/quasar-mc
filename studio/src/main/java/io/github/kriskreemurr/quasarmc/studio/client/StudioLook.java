package io.github.kriskreemurr.quasarmc.studio.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;

import net.minecraft.client.Minecraft;

/**
 * Right-click-hold mouse look (like Roblox Studio): while held, the cursor is hidden and
 * locked, raw mouse motion turns the free camera, and on release the cursor comes back
 * where it was. Motion is caught in {@code MouseHandlerLookMixin} before the screen sees it.
 */
public final class StudioLook {
    private static volatile boolean looking;
    private static double dx, dy;
    private static double cursorX, cursorY;

    private StudioLook() {}

    public static boolean looking() {
        return looking;
    }

    /** Called from the mouse mixin with raw window-pixel motion. */
    public static synchronized void addMotion(double x, double y) {
        dx += x;
        dy += y;
    }

    static void begin(Minecraft mc, double rawCursorX, double rawCursorY) {
        if (looking) return;
        cursorX = rawCursorX;
        cursorY = rawCursorY;
        synchronized (StudioLook.class) { dx = dy = 0; }
        Window w = mc.getWindow();
        InputConstants.grabMouse(w, cursorX, cursorY);
        looking = true;
    }

    static void end(Minecraft mc) {
        if (!looking) return;
        looking = false;
        InputConstants.releaseMouse(mc.getWindow(), cursorX, cursorY);
    }

    /** Applies the motion gathered since the last frame, scaled like vanilla mouse look. */
    static void apply(double sensitivity) {
        double x, y;
        synchronized (StudioLook.class) {
            x = dx;
            y = dy;
            dx = dy = 0;
        }
        if (x != 0 || y != 0) StudioCamera.turn(x * sensitivity, y * sensitivity);
    }
}
