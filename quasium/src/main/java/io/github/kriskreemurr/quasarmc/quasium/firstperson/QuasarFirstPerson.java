package io.github.kriskreemurr.quasarmc.quasium.firstperson;

import java.lang.reflect.Field;

import io.github.kriskreemurr.quasarmc.quasium.QuasiumConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.fml.ModList;

/**
 * Quasar first person (quasar-fp-1): in first person your whole body is drawn in the world like any other player,
 * through the same GPU / Lit path and the same Figura build as third person and your shadow. The head (and hair, hat)
 * around the camera is skipped per pixel in Quasar Figura's lit avatar shader; vanilla's floating hand is not drawn, so
 * your model's own arms hold your items. The camera stays at your eye position (Pehkui / avatar
 * script); nothing is offset when looking down. Off while the FirstPerson mod is installed (it draws its own body).
 */
public final class QuasarFirstPerson {
    private static Boolean otherMod;
    private static Field figuraFlag;
    private static boolean figuraLooked;
    private static boolean lastFlag;

    private QuasarFirstPerson() {}

    /** Drawing your own body in first person this frame. */
    public static boolean active() {
        if (!QuasiumConfig.firstPersonBody) return false;
        if (otherMod == null) otherMod = ModList.get() != null && ModList.get().isLoaded("firstperson");
        if (otherMod) return false;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || p.isSpectator() || p.isSleeping() || mc.getCameraEntity() != p) return false;
        return mc.options.getCameraType().isFirstPerson();
    }

    /** True if the FirstPerson mod is loaded (Video Settings explains why the option does nothing). */
    public static boolean otherModLoaded() {
        if (otherMod == null) otherMod = ModList.get() != null && ModList.get().isLoaded("firstperson");
        return otherMod;
    }

    /** Once per frame before entities are extracted: tells Quasar Figura your on-screen build is the full one. */
    public static void beginFrame() {
        boolean on = active();
        if (on == lastFlag && figuraLooked) return;
        lastFlag = on;
        if (!figuraLooked) {
            figuraLooked = true;
            try {
                Class<?> c = Class.forName("org.figuramc.figura.quasar.QuasarRenderPasses", true,
                        QuasarFirstPerson.class.getClassLoader());
                figuraFlag = c.getField("firstPersonBody");
            } catch (Throwable t) {
                figuraFlag = null; // older Quasar Figura (or none): it builds your first-person body on its own
            }
        }
        if (figuraFlag != null) {
            try { figuraFlag.setBoolean(null, on); } catch (Throwable ignored) { }
        }
    }

    /** The player's size relative to a normal player (Pehkui / tall avatars). */
    public static float scale() {
        LocalPlayer p = Minecraft.getInstance().player;
        return p == null ? 1f : Math.max(0.25f, p.getBbHeight() / 1.8f);
    }

    private static java.lang.reflect.Method eyeOffset;
    private static boolean eyeLooked;

    /**
     * quasar-fp-2: offset from your feet to your avatar's cam_face part (Quasar Figura), or null: then the camera keeps
     * the vanilla eye height (Pehkui / avatar script).
     */
    public static double[] eyeOffset() {
        if (!eyeLooked) {
            eyeLooked = true;
            try {
                Class<?> c = Class.forName("org.figuramc.figura.quasar.QuasarCamera", true,
                        QuasarFirstPerson.class.getClassLoader());
                eyeOffset = c.getMethod("eyeOffset");
            } catch (Throwable t) {
                eyeOffset = null;
            }
        }
        if (eyeOffset == null) return null;
        try {
            return (double[]) eyeOffset.invoke(null);
        } catch (Throwable t) {
            return null;
        }
    }
}
