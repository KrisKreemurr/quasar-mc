package io.github.kriskreemurr.quasarmc.unbound.vigil.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.kriskreemurr.quasarmc.unbound.QuasarUnbound;
import io.github.kriskreemurr.quasarmc.unbound.vigil.VigilEyeAnim;
import io.github.kriskreemurr.quasarmc.unbound.vigil.VigilEyeBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Draws the living Vigil Eye on the front face as layers (eye white, iris, pupil, stone lids, socket ring on top
 * to hide everything outside the eye) and, while the gate is awake, the 3x5 portal swirl. The block's own model
 * keeps a static eye underneath, which is what you see past the render distance.
 *
 * Iris and pupil snap to the texture's pixels; the lids move smoothly. Everything moves every frame.
 */
public class VigilEyeRenderer implements BlockEntityRenderer<VigilEyeBlockEntity, VigilEyeRenderer.State> {
    private static Identifier tex(String n) { return Identifier.fromNamespaceAndPath(QuasarUnbound.MODID, "textures/vigil/" + n + ".png"); }
    private static final Identifier WHITE_EYE = tex("eye_white"), IRIS = tex("iris"), PUPIL = tex("pupil"),
            SOCKET = tex("socket"), LID = tex("lid"), WHITE = tex("white");

    // portal: 96x160 pixel design drawn as 48x80 cells
    private static final int PW = 48, PH = 80;
    private static final int[][] ICE = {{0x0A,0x0C,0x14},{0x12,0x18,0x26},{0x1C,0x2A,0x3A},{0x2E,0x6E,0x82},{0x5F,0xB8,0xD0},{0x8F,0xDC,0xEC},{0xBF,0xF4,0xFF}};
    private static final int[][] VIO = {{0x0C,0x0A,0x14},{0x18,0x12,0x26},{0x26,0x1C,0x3A},{0x4A,0x34,0x82},{0x7A,0x5A,0xC8},{0xA8,0x90,0xE0},{0xD8,0xCC,0xF4}};
    private static final float[] BAYER = {0,8,2,10,12,4,14,6,3,11,1,9,15,7,13,5};

    public static class State extends BlockEntityRenderState {
        Direction facing = Direction.NORTH;
        boolean active;
        int light;
        int irisX, irisY, pupilFrame;
        float lid, anger;
        Identifier portal; // the swirl texture, null when asleep
    }

    public VigilEyeRenderer(net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context ctx) {}

    @Override
    public State createRenderState() { return new State(); }

    @Override
    public boolean shouldRenderOffScreen() { return true; }

    @Override
    public int getViewDistance() { return 96; }

    /**
     * The eye plus the whole 3x5 opening below it. With the default (the eye block alone) the frustum check dropped
     * everything, swirl included, as soon as the eye left the screen, e.g. standing close and looking at the
     * opening (vigil-5).
     */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox(VigilEyeBlockEntity be) {
        net.minecraft.core.BlockPos p = be.getBlockPos();
        Direction side = be.facing().getClockWise();
        net.minecraft.core.BlockPos a = p.relative(side, -1).below(6), b = p.relative(side, 1);
        return new net.minecraft.world.phys.AABB(Math.min(a.getX(), b.getX()), a.getY(), Math.min(a.getZ(), b.getZ()),
                Math.max(a.getX(), b.getX()) + 1, b.getY() + 1, Math.max(a.getZ(), b.getZ()) + 1);
    }

    @Override
    public void extractRenderState(VigilEyeBlockEntity be, State s, float partial, Vec3 camera, ModelFeatureRenderer.CrumblingOverlay crumble) {
        BlockEntityRenderState.extractBase(be, s, crumble);
        Level level = be.getLevel();
        s.facing = be.facing();
        s.active = be.isActive();
        s.light = level != null ? LightCoordsUtil.getLightCoords(level, be.getBlockPos().relative(s.facing)) : LightCoordsUtil.FULL_BRIGHT;
        VigilEyeAnim a = be.anim;
        long now = System.nanoTime();
        float dt = a.lastNanos == 0 ? 0f : Math.min(0.1f, (now - a.lastNanos) / 1e9f);
        a.lastNanos = now;
        a.time += dt;
        boolean angry = level != null && be.isAngry(level.getGameTime());
        boolean reviving = level != null && be.isReviving(level.getGameTime());

        // --- who to look at
        Vec3 eye = Vec3.atCenterOf(be.getBlockPos()).add(s.facing.getStepX() * 0.5, 0, s.facing.getStepZ() * 0.5);
        Vec3 target = null;
        if (level != null && s.active) {
            if (angry) {
                Entity e = level.getEntity(be.angryAtId());
                if (e != null && sees(s.facing, eye, e.getEyePosition(partial))) target = e.getEyePosition(partial);
            }
            if (target == null) {
                Player best = null;
                double bestD = 24 * 24;
                for (Player p : level.players()) {
                    Vec3 pe = p.getEyePosition(partial);
                    if (!sees(s.facing, eye, pe)) continue;
                    double d = pe.distanceToSqr(eye);
                    if (p.getId() == a.lastTarget) d -= 6; // don't flick between two equally close players
                    if (io.github.kriskreemurr.quasarmc.unbound.ghost.Ghosts.isGhost(p)) d -= 400; // ghosts first: "come here"
                    if (d < bestD) { bestD = d; best = p; }
                }
                if (best != null) { target = best.getEyePosition(partial); a.lastTarget = best.getId(); }
                else a.lastTarget = -1;
            }
        }

        // --- gaze
        float gx, gy;
        if (target != null) {
            Vec3 d = target.subtract(eye);
            Direction side = s.facing.getClockWise();
            double lx = d.x * side.getStepX() + d.z * side.getStepZ();
            double lo = d.x * s.facing.getStepX() + d.z * s.facing.getStepZ();
            double horiz = Math.sqrt(lx * lx + lo * lo);
            gx = (float) clamp(Math.atan2(-lx, lo) / 0.9, -1, 1) * 5f;
            gy = (float) clamp(-Math.atan2(d.y, horiz) / 0.8, -1, 1) * 3f;
        } else {
            gx = (float) Math.sin(a.time * 0.35) * 2.5f;
            gy = (float) Math.sin(a.time * 0.23 + 1.0) * 1.2f;
        }
        if (a.time >= a.nextJitter) {
            a.jitterX = (float) (Math.random() - 0.5) * (target != null ? 1.2f : 2f);
            a.jitterY = (float) (Math.random() - 0.5) * 0.8f;
            a.nextJitter = a.time + 0.4 + Math.random() * 1.4;
        }
        float k = 1f - (float) Math.exp(-dt * 16);
        a.gazeX += (gx + a.jitterX - a.gazeX) * k;
        a.gazeY += (gy + a.jitterY - a.gazeY) * k;
        s.irisX = Math.round(a.gazeX);
        s.irisY = Math.round(a.gazeY);

        // --- lids and mood
        float lidWant = !s.active ? 1f : (angry || reviving) ? 0.0f : target != null ? 0.15f : 0.45f;
        a.lid += (lidWant - a.lid) * (1f - (float) Math.exp(-dt * (s.active ? 8 : 2)));
        a.anger += ((angry ? 1f : 0f) - a.anger) * (1f - (float) Math.exp(-dt * 6));
        if (s.active && a.time >= a.nextBlink) {
            a.blinkStart = a.time;
            a.nextBlink = a.time + (angry ? 6 : 2.5) + Math.random() * 4;
        }
        float lid = a.lid;
        double bt = (a.time - a.blinkStart) / 0.24;
        if (s.active && !reviving && bt >= 0 && bt <= 1) lid = Math.max(lid, (float) (1 - Math.abs(bt * 2 - 1)));
        s.lid = lid;
        s.anger = a.anger;
        s.pupilFrame = reviving ? 3 : angry ? 0 : target != null ? 1 : 2;

        // --- portal
        if (!s.active) { s.portal = null; return; }
        float ease = 1f - (float) Math.exp(-dt * 3);
        float fast = 1f - (float) Math.exp(-dt * 8);
        a.portalSpeed += ((reviving ? 3f : angry ? -1.4f : 0.6f) - a.portalSpeed) * (reviving ? fast : ease);
        a.portalBright += ((reviving ? 1.6f : angry ? 0.85f : target != null ? 0.6f : 0.55f) - a.portalBright) * (reviving ? fast : ease);
        a.portalViolet += ((angry ? 1f : 0f) - a.portalViolet) * ease;
        a.portalPupil += ((reviving ? 0.5f : angry ? 0.12f : 0.18f) - a.portalPupil) * ease;
        a.portalDrift += ((target != null ? a.gazeX / 5f * 0.25f : 0f) - a.portalDrift) * ease;
        a.phase += a.portalSpeed * 3.93 * dt;
        if (a.cells == null) { a.cells = new int[PW * PH]; a.nextSwirl = 0; }
        VigilPortalTexture tex;
        if (a.portalTexture instanceof VigilPortalTexture t) {
            tex = t;
        } else {
            tex = new VigilPortalTexture(PW, PH);
            a.portalTexture = tex;
            a.nextSwirl = 0;
        }
        if (a.time >= a.nextSwirl) {
            swirl(a, a.cells);
            tex.upload(a.cells, PW, PH);
            a.nextSwirl = a.time + 1.0 / 30.0;
        }
        s.portal = tex.location;
    }

    private static boolean sees(Direction facing, Vec3 eye, Vec3 p) {
        Vec3 d = p.subtract(eye);
        return d.x * facing.getStepX() + d.z * facing.getStepZ() > 0.3 && d.lengthSqr() < 24 * 24;
    }

    private static double clamp(double v, double lo, double hi) { return v < lo ? lo : v > hi ? hi : v; }

    /**
     * Per-cell geometry that never changes for a given drift (angle term 3a + 8 ln r, distance r, rim glow), cached per
     * drift step. vigil-6: the old per-frame version recomputed pow/atan2/log for all 3,840 cells every frame (~2.4 ms CPU).
     */
    private static final int DRIFT_STEPS = 20; // drift is -0.25..0.25 → steps of 0.025
    private static final float[][] SPIRAL = new float[DRIFT_STEPS + 1][], RADIUS = new float[DRIFT_STEPS + 1][];
    private static final float[] RIM = new float[PW * PH];
    static {
        for (int cy = 0; cy < PH; cy++) for (int cx = 0; cx < PW; cx++) {
            double dx0 = (cx * 2 + 1 - 47.5) / 48.0, dy = (cy * 2 + 1 - 79.5) / 80.0;
            double edge = Math.pow(Math.pow(Math.abs(dx0), 6) + Math.pow(Math.abs(dy), 6), 1.0 / 6.0);
            RIM[cy * PW + cx] = (float) Math.pow(clamp((edge - 0.86) / 0.14, 0, 1), 1.5);
        }
    }

    private static int driftStep(float drift) {
        return (int) Math.round((clamp(drift, -0.25, 0.25) + 0.25) / 0.5 * DRIFT_STEPS);
    }

    private static void geometry(int step) {
        if (SPIRAL[step] != null) return;
        double drift = step * 0.5 / DRIFT_STEPS - 0.25;
        float[] sp = new float[PW * PH], rr = new float[PW * PH];
        for (int cy = 0; cy < PH; cy++) for (int cx = 0; cx < PW; cx++) {
            double dx = (cx * 2 + 1 - 47.5) / 48.0 - drift, dy = (cy * 2 + 1 - 79.5) / 80.0;
            double r = Math.sqrt(dx * dx + dy * dy) + 1e-4;
            sp[cy * PW + cx] = (float) (3 * Math.atan2(dy, dx) + 8 * Math.log(r));
            rr[cy * PW + cx] = (float) r;
        }
        RADIUS[step] = rr;
        SPIRAL[step] = sp;
    }

    private static void swirl(VigilEyeAnim a, int[] out) {
        float bri = a.portalBright, pup = a.portalPupil, vio = a.portalViolet;
        int step = driftStep(a.portalDrift);
        geometry(step);
        float[] sp = SPIRAL[step], rr = RADIUS[step];
        double phase = a.phase;
        float rimK = (float) Math.min(0.95, 0.5 + bri * 0.4), lift = Math.max(0f, bri - 1f) * 0.9f;
        int[] pal = new int[7];
        for (int i = 0; i < 7; i++) {
            int[] c0 = ICE[i], c1 = VIO[i];
            pal[i] = (int) (c0[0] + (c1[0] - c0[0]) * vio) << 16 | (int) (c0[1] + (c1[1] - c0[1]) * vio) << 8 | (int) (c0[2] + (c1[2] - c0[2]) * vio);
        }
        float pupIn = pup * 0.5f, pupW = pup * 0.9f + 0.05f;
        for (int cy = 0; cy < PH; cy++) {
            for (int cx = 0; cx < PW; cx++) {
                int k = cy * PW + cx;
                float r = rr[k];
                double v = 0.5 + 0.5 * Math.sin(sp[k] + phase);
                v *= clamp((r - pupIn) / pupW, 0, 1);
                v *= clamp(1.3 - r * 0.6, 0.35, 1) * bri;
                v += lift;
                v = Math.max(v, RIM[k] * rimK);
                v = clamp(v + (BAYER[(cy & 3) * 4 + (cx & 3)] / 16.0 - 0.5) * 0.12, 0, 0.999);
                int i = (int) (v * 7);
                if (r < pupIn && bri < 1.4) i = 0;
                out[k] = pal[i];
            }
        }
    }

    // ------------------------------------------------------------------ drawing

    @Override
    public void submit(State s, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.rotate(Axis.YP.rotationDegrees(-s.facing.toYRot() + 180f));
        pose.translate(-0.5, -0.5, -0.5);

        int light = s.light;
        int full = LightCoordsUtil.FULL_BRIGHT;
        out.submitCustomGeometry(pose, RenderTypes.entityCutout(WHITE_EYE), (p, vc) -> quad(p, vc, 0, 0, 32, 32, 1, 0, 0, 1, 1, light, 255, 255, 255));
        int ix = 8 + s.irisX, iy = 8 + s.irisY;
        int tr = (int) (255 - 65 * s.anger * 0.6f), tg = (int) (255 - 105 * s.anger * 0.6f);
        out.submitCustomGeometry(pose, RenderTypes.entityCutout(IRIS), (p, vc) -> quad(p, vc, ix, iy, ix + 16, iy + 16, 2, 0, 0, 1, 1, full, tr, tg, 255));
        float v0 = s.pupilFrame / 4f;
        out.submitCustomGeometry(pose, RenderTypes.entityCutout(PUPIL), (p, vc) -> {
            quad(p, vc, ix, iy, ix + 16, iy + 16, 3, 0, v0, 1, v0 + 0.25f, full, 255, 255, 255);
        });
        // catchlight stays put while the iris moves
        out.submitCustomGeometry(pose, RenderTypes.entityCutout(WHITE), (p, vc) -> {
            quad(p, vc, 12, 12, 14, 13, 4, 0, 0, 1, 1, full, 0xF4, 0xFC, 0xFF);
            quad(p, vc, 12, 13, 13, 14, 4, 0, 0, 1, 1, full, 0xF4, 0xFC, 0xFF);
        });
        lids(s, pose, out, light);
        out.submitCustomGeometry(pose, RenderTypes.entityCutout(SOCKET), (p, vc) -> quad(p, vc, 0, 0, 32, 32, 7, 0, 0, 1, 1, light, 255, 255, 255));

        if (s.portal != null) {
            out.submitCustomGeometry(pose, RenderTypes.entityCutout(s.portal), VigilEyeRenderer::portal);
        }
        pose.popPose();
    }

    private static void lids(State s, PoseStack pose, SubmitNodeCollector out, int light) {
        final float cy = 15.5f;
        float close = s.lid, anger = s.anger;
        float[] up = new float[32], lo = new float[32];
        boolean shut = true;
        for (int c = 0; c < 32; c++) {
            float x = c + 0.5f - cy;
            float arch = anger * Math.max(0f, 1f - (x / 10f) * (x / 10f));
            up[c] = cy - 10.5f * (1 - close) + anger * 1.5f + arch * 5.5f;
            lo[c] = cy + 1 + 10.5f * (1 - close) * 0.55f - anger * 1.5f;
            if (lo[c] - up[c] > 1.5f) shut = false;
        }
        final boolean closed = shut || close > 0.97f;
        out.submitCustomGeometry(pose, RenderTypes.entityCutout(LID), (p, vc) -> {
            for (int c = 0; c < 32; c++) {
                if (closed) { quad(p, vc, c, 0, c + 1, 32, 5, c / 32f, 0, (c + 1) / 32f, 1, light, 255, 255, 255); continue; }
                float u = up[c] - 1, l = lo[c] + 1;
                if (u > 0) quad(p, vc, c, 0, c + 1, u, 5, c / 32f, 0, (c + 1) / 32f, u / 32f, light, 255, 255, 255);
                if (l < 32) quad(p, vc, c, l, c + 1, 32, 5, c / 32f, l / 32f, (c + 1) / 32f, 1, light, 255, 255, 255);
            }
        });
        out.submitCustomGeometry(pose, RenderTypes.entityCutout(WHITE), (p, vc) -> {
            int er = anger > 0.5f ? 0x14 : 0x55, eg = anger > 0.5f ? 0x14 : 0x56, eb = anger > 0.5f ? 0x1C : 0x6A;
            for (int c = 0; c < 32; c++) {
                if (closed) { quad(p, vc, c, 16, c + 1, 17, 6, 0, 0, 1, 1, light, 0x55, 0x56, 0x6A); continue; }
                quad(p, vc, c, up[c] - 1, c + 1, up[c], 6, 0, 0, 1, 1, light, er, eg, eb);
                quad(p, vc, c, lo[c], c + 1, lo[c] + 1, 6, 0, 0, 1, 1, light, 0x55, 0x56, 0x6A);
            }
        });
    }

    /** a quad on the front face in eye pixels (0..32, x left→right as you look at the eye, y top→down) */
    private static void quad(PoseStack.Pose p, VertexConsumer vc, float x0, float y0, float x1, float y1, int layer,
                             float u0, float v0, float u1, float v1, int light, int r, int g, int b) {
        float z = -0.0015f * layer;
        float X0 = 1 - x0 / 32f, X1 = 1 - x1 / 32f, Y0 = 1 - y0 / 32f, Y1 = 1 - y1 / 32f;
        v(p, vc, X0, Y0, z, u0, v0, light, r, g, b);
        v(p, vc, X0, Y1, z, u0, v1, light, r, g, b);
        v(p, vc, X1, Y1, z, u1, v1, light, r, g, b);
        v(p, vc, X1, Y0, z, u1, v0, light, r, g, b);
    }

    private static void v(PoseStack.Pose p, VertexConsumer vc, float x, float y, float z, float u, float v, int light, int r, int g, int b) {
        vc.addVertex(p, x, y, z).setColor(r, g, b, 255).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, 0, 0, -1);
    }

    /** the 3x5 opening below the eye, in the middle of the pillars' depth: one quad with the swirl texture */
    private static void portal(PoseStack.Pose p, VertexConsumer vc) {
        int full = LightCoordsUtil.FULL_BRIGHT;
        float z = 0.5f;
        v(p, vc, 2, -1, z, 0, 0, full, 255, 255, 255);
        v(p, vc, 2, -6, z, 0, 1, full, 255, 255, 255);
        v(p, vc, -1, -6, z, 1, 1, full, 255, 255, 255);
        v(p, vc, -1, -1, z, 1, 0, full, 255, 255, 255);
    }
}
