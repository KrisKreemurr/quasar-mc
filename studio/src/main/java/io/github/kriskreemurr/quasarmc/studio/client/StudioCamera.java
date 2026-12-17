package io.github.kriskreemurr.quasarmc.studio.client;

import com.mojang.blaze3d.platform.InputConstants;

import io.github.kriskreemurr.quasarmc.core.render.HiddenEntities;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.phys.Vec3;

/**
 * The editor's free camera: a client-only stand-in entity the game renders from, flown
 * like spectator mode (through blocks, no gravity), while the real player stays where
 * it was, hidden. Same idea as the Freecam mod: nothing is sent to the server, so the
 * server only loads chunks around the player; distant terrain shows through Horizons.
 */
final class StudioCamera {
    /** Negative ids never belong to real entities (Quasium's shadows skip them too). */
    private static final int CAMERA_ID = -4204;
    /** Blocks per tick at 1x, about spectator flying speed. */
    private static final double BASE_SPEED = 0.55;

    private static Marker cam;
    private static CameraType oldCameraType;
    private static Vec3 velocity = Vec3.ZERO;

    private StudioCamera() {}

    static boolean active() {
        return cam != null;
    }

    static void start(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null || cam != null) return;
        cam = new Marker(EntityTypes.MARKER, mc.level);
        cam.setId(CAMERA_ID);
        cam.noPhysics = true;
        Vec3 eye = p.getEyePosition();
        cam.snapTo(eye.x, eye.y, eye.z, p.getYRot(), p.getXRot());
        syncOld();
        velocity = Vec3.ZERO;
        oldCameraType = mc.options.getCameraType();
        mc.options.setCameraType(CameraType.FIRST_PERSON);
        mc.setCameraEntity(cam);
        HiddenEntities.hide(p.getId());
    }

    static void stop(Minecraft mc) {
        if (cam == null) return;
        if (mc.player != null) mc.setCameraEntity(mc.player);
        if (oldCameraType != null) mc.options.setCameraType(oldCameraType);
        HiddenEntities.clear();
        cam = null;
    }

    /** True if the world changed under the camera (dimension change, disconnect). */
    static boolean stale(Minecraft mc) {
        return cam != null && cam.level() != mc.level;
    }

    /** Spectator-style flying: WASD along the view's heading, Space/Shift straight up/down. */
    static void tick(Minecraft mc, float speed) {
        if (cam == null) return;
        var o = mc.options;
        double fwd = (down(o.keyUp) ? 1 : 0) - (down(o.keyDown) ? 1 : 0);
        double side = (down(o.keyLeft) ? 1 : 0) - (down(o.keyRight) ? 1 : 0);
        double up = (down(o.keyJump) ? 1 : 0) - (down(o.keyShift) ? 1 : 0);
        double yaw = Math.toRadians(cam.getYRot());
        double sin = Math.sin(yaw), cos = Math.cos(yaw);
        Vec3 wish = new Vec3(-sin * fwd + cos * side, up, cos * fwd + sin * side);
        if (wish.lengthSqr() > 1) wish = wish.normalize();
        double s = BASE_SPEED * speed * (down(o.keySprint) ? 2.5 : 1);
        // Ease in and out instead of snapping to full speed.
        velocity = velocity.scale(0.45).add(wish.scale(s * 0.55));
        if (velocity.lengthSqr() < 1e-6) velocity = Vec3.ZERO;
        syncOld();
        cam.setPos(cam.getX() + velocity.x, cam.getY() + velocity.y, cam.getZ() + velocity.z);
    }

    static void turn(double dx, double dy) {
        if (cam == null) return;
        float yaw = cam.getYRot() + (float) (dx * 0.15);
        float pitch = Math.clamp(cam.getXRot() + (float) (dy * 0.15), -90f, 90f);
        cam.setYRot(yaw);
        cam.setXRot(pitch);
        cam.yRotO = yaw;
        cam.xRotO = pitch;
    }

    static Vec3 position() {
        return cam == null ? null : cam.position();
    }

    private static void syncOld() {
        cam.xo = cam.xOld = cam.getX();
        cam.yo = cam.yOld = cam.getY();
        cam.zo = cam.zOld = cam.getZ();
        cam.yRotO = cam.getYRot();
        cam.xRotO = cam.getXRot();
    }

    private static boolean down(KeyMapping k) {
        InputConstants.Key key = k.getKey();
        return key.getType() == InputConstants.Type.KEYBOARD && InputConstants.isKeyDown(key.getValue());
    }
}
