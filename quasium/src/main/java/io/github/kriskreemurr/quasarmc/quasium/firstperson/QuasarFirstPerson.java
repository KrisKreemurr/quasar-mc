package io.github.kriskreemurr.quasarmc.quasium.firstperson;

import java.lang.reflect.Field;

import io.github.kriskreemurr.quasarmc.quasium.QuasiumConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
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

    /**
     * quasar-fp-2b: the head (and eye) follows your look only to a limit (a real neck bends ~45-60 degrees, the eyes do
     * the rest). Past it the eye point is turned back around the head pivot, so looking straight down doesn't swing
     * the eye into your chest; the view itself still turns all the way.
     */
    public static Vec3 limitTilt(double[] o, float pitch, float yawDeg) {
        Vec3 eye = new Vec3(o[0], o[1], o[2]);
        if (o.length < 7 || o[6] < 0.5) return eye;
        float down = QuasiumConfig.firstPersonTiltDown, up = QuasiumConfig.firstPersonTiltUp;
        double excess = pitch > down ? pitch - down : pitch < -up ? pitch + up : 0;
        if (excess == 0) return eye;
        double th = Math.toRadians(excess);
        double yaw = Math.toRadians(yawDeg);
        // axis = forward x up: a positive angle turns a forward-pointing vector upward
        double ax = -Math.cos(yaw), az = -Math.sin(yaw);
        double vx = o[0] - o[3], vy = o[1] - o[4], vz = o[2] - o[5];
        double c = Math.cos(th), sn = Math.sin(th), dot = ax * vx + az * vz;
        // Rodrigues with ay = 0: a x v = (ay*vz - az*vy, az*vx - ax*vz, ax*vy - ay*vx)
        double cx = -az * vy, cy = az * vx - ax * vz, cz = ax * vy;
        double rx = vx * c + cx * sn + ax * dot * (1 - c);
        double ry = vy * c + cy * sn;
        double rz = vz * c + cz * sn + az * dot * (1 - c);
        return new Vec3(o[3] + rx, o[4] + ry, o[5] + rz);
    }

    /** quasar-fp-2e: true while the crosshair target is being picked (LocalPlayer.raycastHitResult) */
    public static volatile boolean picking;
    /** quasar-fp-2e: the camera was put on the avatar's eye point last frame (so aiming starts there too) */
    public static volatile boolean cameraOnEye;

    private static Vec3 smoothed;
    private static long smoothedAt;

    /**
     * quasar-fp-2b: the eye point comes from avatar builds (~120/s) while frames run faster; glide toward each new
     * value (30 ms time constant) so the view doesn't step between builds.
     */
    public static Vec3 smoothEye(Vec3 target) {
        long now = System.nanoTime();
        if (smoothed == null || now - smoothedAt > 250_000_000L || smoothed.distanceToSqr(target) > 1.0) {
            smoothed = target;
        } else {
            double dt = (now - smoothedAt) / 1e9;
            double k = 1 - Math.exp(-dt / 0.03);
            smoothed = smoothed.add(target.subtract(smoothed).scale(k));
        }
        smoothedAt = now;
        return smoothed;
    }

    public static void resetEye() {
        smoothed = null;
        cameraOnEye = false;
    }

    /**
     * quasar-fp-2f: from {@code safe} (the vanilla eye, inside the hitbox) toward {@code want} (the avatar's eye point),
     * stopping short of blocks. Eight rays offset by the near-plane size, like vanilla's third-person zoom, so the
     * corners of the view don't reach into a wall either.
     */
    public static Vec3 unblocked(net.minecraft.world.entity.Entity entity, Vec3 safe, Vec3 want) {
        Vec3 d = want.subtract(safe);
        double dist = d.length();
        if (dist < 1e-4) return want;
        Vec3 dir = d.scale(1 / dist);
        double jitter = 0.1, margin = 0.05;
        double allowed = dist + margin;
        net.minecraft.world.level.Level level = entity.level();
        for (int i = 0; i < 8; i++) {
            double ox = ((i & 1) * 2 - 1) * jitter, oy = ((i >> 1 & 1) * 2 - 1) * jitter, oz = ((i >> 2 & 1) * 2 - 1) * jitter;
            Vec3 from = safe.add(ox, oy, oz);
            Vec3 to = from.add(dir.scale(dist + margin));
            net.minecraft.world.phys.HitResult hit = level.clip(new net.minecraft.world.level.ClipContext(from, to,
                    net.minecraft.world.level.ClipContext.Block.VISUAL, net.minecraft.world.level.ClipContext.Fluid.NONE, entity));
            if (hit.getType() != net.minecraft.world.phys.HitResult.Type.MISS)
                allowed = Math.min(allowed, hit.getLocation().distanceTo(from));
        }
        double use = Math.max(0, Math.min(dist, allowed - margin));
        return safe.add(dir.scale(use));
    }

    /**
     * quasar-fp-3: the eye for players whose avatar has no cam_face (vanilla skins, most Figura avatars): a vanilla
     * player's head turns around the neck (1.5 blocks up). quasar-fp-3b (user's placement): the centre of the front of
     * the face (4 px up, 4 px forward), then 1 px up and 1 px back: 5 px up and 3 px forward of the neck, scaled with the
     * player's size (Pehkui). The head follows the look only within the tilt limits, like cam_face. Offset from the feet.
     */
    public static Vec3 defaultEye(float pitchDeg, float yawDeg) {
        double s = scale();
        float p = Math.clamp(pitchDeg, -QuasiumConfig.firstPersonTiltUp, QuasiumConfig.firstPersonTiltDown);
        double yaw = Math.toRadians(yawDeg), pitch = Math.toRadians(p);
        double sy = Math.sin(yaw), cy = Math.cos(yaw), sp = Math.sin(pitch), cp = Math.cos(pitch);
        // head axes: forward = view direction, up = the top of the head (forward turned 90 degrees up)
        double fx = -sy * cp, fy = -sp, fz = cy * cp;
        double ux = -sy * sp, uy = cp, uz = cy * sp;
        double up = 5 / 16.0 * s, fwd = 3 / 16.0 * s;
        return new Vec3(ux * up + fx * fwd, 1.5 * s + uy * up + fy * fwd, uz * up + fz * fwd);
    }

    /** quasar-fp-3: the render state of your own player in this frame's main view (its head is hidden there). */
    public static volatile Object mainViewState;
}
