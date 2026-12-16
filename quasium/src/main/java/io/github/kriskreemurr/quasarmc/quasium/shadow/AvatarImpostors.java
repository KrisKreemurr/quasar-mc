package io.github.kriskreemurr.quasarmc.quasium.shadow;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import io.github.kriskreemurr.quasarmc.quasium.Quasium;
import io.github.kriskreemurr.quasarmc.quasium.QuasiumConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderBuffers;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryStack;

import java.nio.ByteBuffer;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;

/**
 * Quasium avatar impostors, stage 1 (impostor-atlas-1): players that won't be drawn in full - past 16 blocks, or past
 * the nearest {@link QuasiumConfig#maxFullAvatars} - are rendered into a tile of one shared atlas, as seen from the
 * camera's direction (orthographic, so a card facing the camera can show it), lit as in the world. Refreshed by
 * distance (10/s to 32 blocks, 4/s to 64, 1/s beyond: far avatars are moving still frames; idle ones at most 2/s) or
 * sooner when the view has turned more than 10/15/30 degrees (by distance).
 *
 * <p>Stage 2 (impostor-cards-1): in the main view those players are one quad textured from their tile
 * ({@link #submitCard}, via {@code ImpostorSubmitMixin}), facing the direction the tile was rendered from. The tile
 * already holds the world lighting, so the card is drawn full-bright. Stage 4 will cast their shadows from the tiles;
 * until then the shadow pass still draws those players in full.</p>
 *
 * <p>Runs inside the player shadow pass ({@code PlayerShadows.render}), with Figura's extra-pass flag on: avatars are
 * built through their shadow cache (no script events, no extra jiggle steps).</p>
 */
public final class AvatarImpostors {
    private AvatarImpostors() {}

    static final int TILE = 128;
    static final int GRID = 16;                 // 16 x 16 tiles
    static final int ATLAS = TILE * GRID;       // 2048
    private static final double FULL_RADIUS = 16.0;
    private static final int MAX_RENDERS_PER_FRAME = 8;
    private static final double ANGLE_COS = Math.cos(Math.toRadians(10));
    private static final double ANGLE_COS_MID = Math.cos(Math.toRadians(15));
    private static final double ANGLE_COS_FAR = Math.cos(Math.toRadians(30));

    static final class Tile {
        final int index;
        long renderedNs;
        Vector3f dir = new Vector3f();          // camera -> avatar direction it was rendered from
        float halfSize;                         // half the card's width/height in blocks
        double centerY;                         // card centre height above the entity's feet
        boolean valid;
        double px, py, pz;                      // the player's position and body turn when rendered (idle test)
        float yaw;
        Tile(int index) { this.index = index; }
        int x() { return (index % GRID) * TILE; }
        int y() { return (index / GRID) * TILE; }
    }

    private static final Map<Integer, Tile> TILES = new HashMap<>();
    private static final ArrayDeque<Integer> FREE = new ArrayDeque<>();
    static { for (int i = 0; i < GRID * GRID; i++) FREE.add(i); }
    private static GpuTexture atlas, tileColor, tileDepth;
    private static GpuTextureView atlasView, tileColorView, tileDepthView;
    private static FeatureRenderDispatcher dispatcher;
    private static RenderBuffers buffers;
    private static boolean failed;
    private static final java.util.Set<Integer> impostorIds = new java.util.HashSet<>();

    // F3
    private static int statCards, statPlayers, statRenders, statDrawn, statShadowCards, statHidden;
    private static long statNs, windowStart;
    private static String line = "Impostors: off";

    public static final net.minecraft.resources.Identifier ATLAS_ID =
            net.minecraft.resources.Identifier.fromNamespaceAndPath(Quasium.MODID, "avatar_impostors");
    private static final int FULL_BRIGHT = 0xF000F0;

    /**
     * Main view: if entity {@code id} is a card, submits its quad (at the dispatcher's camera-relative x, y, z) and
     * returns true; the caller then skips the full model.
     */
    public static boolean submitCard(int id, CameraRenderState camera, double x, double y, double z, PoseStack pose,
                                     net.minecraft.client.renderer.SubmitNodeCollector out) {
        if (failed || atlas == null || !impostorIds.contains(id)) return false;
        Tile t = TILES.get(id);
        if (t == null || !t.valid) return false;
        try {
            Vector3f dir = t.dir;
            Vector3f up0 = Math.abs(dir.y) > 0.98f ? new Vector3f(0, 0, 1) : new Vector3f(0, 1, 0);
            Vector3f right = new Vector3f(dir).cross(up0).normalize();
            Vector3f up = new Vector3f(right).cross(dir).normalize();
            float h = t.halfSize;
            float cx = (float) x, cy = (float) (y + t.centerY), cz = (float) z;
            float u0 = t.x() / (float) ATLAS, u1 = (t.x() + TILE) / (float) ATLAS;
            float v0 = t.y() / (float) ATLAS, v1 = (t.y() + TILE) / (float) ATLAS;
            out.submitCustomGeometry(pose, net.minecraft.client.renderer.rendertype.RenderTypes.text(ATLAS_ID), (p, vc) -> {
                // tile v0 = the bottom of the orthographic view (GL convention), so v follows "up"
                corner(vc, p, cx, cy, cz, right, up, -h, -h, u0, v0);
                corner(vc, p, cx, cy, cz, right, up, h, -h, u1, v0);
                corner(vc, p, cx, cy, cz, right, up, h, h, u1, v1);
                corner(vc, p, cx, cy, cz, right, up, -h, h, u0, v1);
            });
            statDrawn++;
            return true;
        } catch (Throwable t2) {
            failed = true;
            Quasium.LOGGER.error("[Quasium] avatar impostor cards failed; turned off until restart", t2);
            return false;
        }
    }

    private static void corner(com.mojang.blaze3d.vertex.VertexConsumer vc, PoseStack.Pose p, float cx, float cy, float cz,
                               Vector3f right, Vector3f up, float sx, float sy, float u, float v) {
        vc.addVertex(p, cx + right.x * sx + up.x * sy, cy + right.y * sx + up.y * sy, cz + right.z * sx + up.z * sy)
                .setColor(255, 255, 255, 255).setUv(u, v).setLight(FULL_BRIGHT);
    }

    /**
     * Player shadow map: a card player casts its tile's silhouette, on a card facing the sun, standing where the
     * avatar stands. The card is as tall as the avatar looks from the sun (foreshortened as the sun climbs; kept at
     * least a third so a noon shadow is a small patch, not nothing). @return false = not a card, draw it in full
     */
    static boolean submitShadowCard(Entity p, float partialTick, Vec3 sunPos, double sunX, double sunY, PoseStack pose,
                                    net.minecraft.client.renderer.SubmitNodeCollector out) {
        if (failed || atlas == null || !impostorIds.contains(p.getId())) return false;
        Tile t = TILES.get(p.getId());
        if (t == null || !t.valid) return false;
        Vec3 pos = p.getPosition(partialTick);
        float cx = (float) (pos.x - sunPos.x), cy = (float) (pos.y + t.centerY - sunPos.y), cz = (float) (pos.z - sunPos.z);
        // world-up projected onto the plane facing the sun (sun direction is (sunX, sunY, 0))
        Vector3f up = new Vector3f((float) (-sunX * sunY), (float) (1 - sunY * sunY), 0f);
        float len = up.length();
        if (len < 1e-3f) up.set(1f, 0f, 0f); else up.div(len);
        up.mul(Math.max(len, 0.35f));
        Vector3f right = new Vector3f(0f, 0f, 1f);
        float h = t.halfSize;
        float u0 = t.x() / (float) ATLAS, u1 = (t.x() + TILE) / (float) ATLAS;
        float v0 = t.y() / (float) ATLAS, v1 = (t.y() + TILE) / (float) ATLAS;
        out.submitCustomGeometry(pose, net.minecraft.client.renderer.rendertype.RenderTypes.text(ATLAS_ID), (pp, vc) -> {
            corner(vc, pp, cx, cy, cz, right, up, -h, -h, u0, v0);
            corner(vc, pp, cx, cy, cz, right, up, h, -h, u1, v0);
            corner(vc, pp, cx, cy, cz, right, up, h, h, u1, v1);
            corner(vc, pp, cx, cy, cz, right, up, -h, h, u0, v1);
        });
        statShadowCards++;
        return true;
    }

    /** whether this entity is shown as a card this frame */
    public static boolean isImpostor(Entity e) {
        return impostorIds.contains(e.getId());
    }

    public static String f3Line() {
        return line;
    }

    /** Once per frame, from the player shadow pass. */
    static void update(CameraRenderState main) {
        long t0 = System.nanoTime();
        frameCount++;
        impostorIds.clear();
        try {
            if (!failed && QuasiumConfig.avatarImpostors) updateInner(main);
        } catch (Throwable t) {
            failed = true;
            impostorIds.clear();
            Quasium.LOGGER.error("[Quasium] avatar impostors failed; turned off until restart", t);
        }
        statNs += System.nanoTime() - t0;
        stats();
    }

    private static void updateInner(CameraRenderState main) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || main == null || !main.initialized || main.pos == null) return;
        Vec3 cam = main.pos;
        Entity self = mc.getCameraEntity();

        // who is a card: everyone but the nearest maxFullAvatars within 16 blocks (you are never a card)
        List<Player> others = new ArrayList<>();
        for (Player p : level.players()) {
            if (p == self || p.isRemoved() || p.isSpectator() || p.isInvisible() || PlayerShadows.fakeCamera(p)) continue;
            others.add(p);
        }
        statPlayers = others.size();
        others.sort(java.util.Comparator.comparingDouble(p -> p.distanceToSqr(cam)));
        // town-1: players EntityCulling sees no line of sight to (inside their houses) aren't drawn at all, so they get
        // no full-avatar slot (a hidden neighbour no longer pushes someone visible down the street onto a card) and
        // their card picture isn't refreshed. A hidden player keeps a tile it already has (it shows the moment they
        // step into view, refreshed first since it's the most overdue) but never takes a new one.
        int full = 0;
        List<Player> cards = new ArrayList<>();
        java.util.Set<Integer> hiddenIds = new java.util.HashSet<>();
        for (Player p : others) {
            boolean hidden = io.github.kriskreemurr.quasarmc.quasium.client.EntityCullingBridge.hidden(p);
            if (hidden) {
                hiddenIds.add(p.getId());
                if (TILES.containsKey(p.getId())) cards.add(p);
                continue;
            }
            if (full < QuasiumConfig.maxFullAvatars && p.distanceToSqr(cam) <= FULL_RADIUS * FULL_RADIUS) {
                full++;
                continue;
            }
            cards.add(p);
        }
        statHidden = hiddenIds.size();

        // release tiles of players that are no longer cards
        java.util.Set<Integer> keep = new java.util.HashSet<>();
        for (Player p : cards) keep.add(p.getId());
        TILES.entrySet().removeIf(en -> {
            if (keep.contains(en.getKey())) return false;
            FREE.add(en.getValue().index);
            return true;
        });
        statCards = cards.size();
        if (cards.isEmpty()) return;

        GpuDevice device = RenderSystem.getDevice();
        CommandEncoder encoder = device.createCommandEncoder();
        ensureTargets(device);
        if (dispatcher == null) {
            buffers = new RenderBuffers(1);
            dispatcher = new FeatureRenderDispatcher(buffers, mc.getModelManager(), mc.getAtlasManager(),
                    mc.font, mc.gameRenderer.gameRenderState());
        }
        EntityRenderDispatcher erd = mc.getEntityRenderDispatcher();
        float partialTick = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        long now = System.nanoTime();

        // pick the tiles that are due, most overdue first
        List<Object[]> due = new ArrayList<>();
        for (Player p : cards) {
            Tile t = TILES.get(p.getId());
            if (t == null) {
                Integer free = FREE.poll();
                if (free == null) continue; // atlas full: stays a full avatar
                t = new Tile(free);
                TILES.put(p.getId(), t);
            }
            if (hiddenIds.contains(p.getId())) { // town-1: out of sight, no new picture
                if (t.valid) impostorIds.add(p.getId());
                continue;
            }
            Vec3 mid = p.getPosition(partialTick).add(0, p.getBbHeight() * 0.5, 0);
            Vector3f dir = new Vector3f((float) (mid.x - cam.x), (float) (mid.y - cam.y), (float) (mid.z - cam.z));
            double dist = dir.length();
            if (dist > 1e-3) dir.div((float) dist);
            // impostor-tiers-2 (user: the farthest avatars are moving still frames): the card follows the player every
            // frame; only its picture refreshes - 10/s to 32 blocks, 4/s to 64, once a second beyond. A player that
            // hasn't moved or turned since its last picture refreshes at most twice a second (idle). The view may turn
            // further before a fresh picture is forced the farther away it is (10, 15, 30 degrees).
            Vec3 pos = p.getPosition(partialTick);
            boolean idle = t.valid && Math.abs(pos.x - t.px) < 0.01 && Math.abs(pos.y - t.py) < 0.01
                    && Math.abs(pos.z - t.pz) < 0.01 && Math.abs(net.minecraft.util.Mth.wrapDegrees(p.getYRot() - t.yaw)) < 2f;
            long interval = dist <= 32 ? 100_000_000L : dist <= 64 ? 250_000_000L : 1_000_000_000L;
            if (idle) interval = Math.max(interval, 500_000_000L);
            double turnCos = dist <= 32 ? ANGLE_COS : dist <= 64 ? ANGLE_COS_MID : ANGLE_COS_FAR;
            long overdue = now - t.renderedNs - interval;
            boolean turned = t.valid && t.dir.dot(dir) < turnCos;
            if (t.valid) impostorIds.add(p.getId());
            if (!t.valid || overdue >= 0 || turned) due.add(new Object[]{p, t, dir, !t.valid || turned ? Long.MAX_VALUE : overdue});
        }
        due.sort((a, b) -> Long.compare((Long) b[3], (Long) a[3]));

        int renders = 0;
        PoseStack pose = new PoseStack();
        RenderSystem.backupProjectionMatrix();
        Matrix4fStack modelView = RenderSystem.getModelViewStack();
        modelView.pushMatrix();
        try {
            for (Object[] d : due) {
                if (renders >= MAX_RENDERS_PER_FRAME) break;
                Player p = (Player) d[0];
                Tile t = (Tile) d[1];
                Vector3f dir = (Vector3f) d[2];
                if (render(erd, main, p, t, dir, partialTick, pose, modelView, encoder)) {
                    renders++;
                    t.renderedNs = now;
                    t.dir.set(dir);
                    t.valid = true;
                    Vec3 rp = p.getPosition(partialTick);
                    t.px = rp.x;
                    t.py = rp.y;
                    t.pz = rp.z;
                    t.yaw = p.getYRot();
                    impostorIds.add(p.getId());
                }
            }
        } finally {
            modelView.popMatrix();
            RenderSystem.restoreProjectionMatrix();
            // the private dispatcher's vertex buffers are pooled per frame: without endFrame they are never recycled,
            // and every tile render allocated new GPU buffers (leaked ~30 GB in a 100-avatar test, then device lost)
            if (renders > 0) buffers.endFrame();
        }
        statRenders += renders;
    }

    private static boolean render(EntityRenderDispatcher erd, CameraRenderState main, Player p, Tile t, Vector3f dir,
                                  float partialTick, PoseStack pose, Matrix4fStack modelView, CommandEncoder encoder) {
        EntityRenderState state = erd.extractEntity(p, partialTick);
        if (state == null) return false;
        PlayerShadows.stripForShadowMap(state);
        // the card covers the hitbox plus room for avatar parts sticking out (hair, tails, wings, held items)
        float h = p.getBbHeight();
        float half = Math.max(h, p.getBbWidth()) * 0.75f + 0.25f;
        double centerY = h * 0.5;
        Vec3 mid = new Vec3(state.x, state.y + centerY, state.z);
        float back = 16f;
        Vec3 camPos = mid.subtract(dir.x * back, dir.y * back, dir.z * back);
        // up stays world-up unless looking almost straight up/down at the avatar
        Vector3f up = Math.abs(dir.y) > 0.98f ? new Vector3f(0, 0, 1) : new Vector3f(0, 1, 0);
        Matrix4f view = new Matrix4f().lookAlong(dir, up);
        // reverse-Z orthographic, like the shadow maps (near/far swapped on purpose)
        Matrix4f proj = new Matrix4f().setOrtho(-half, half, -half, half, back + half + 2f, back - half - 2f, true);
        GpuBufferSlice projSlice;
        try (MemoryStack stack = MemoryStack.stackPush()) {
            ByteBuffer pb = stack.calloc(64);
            proj.get(pb);
            projSlice = encoder.transientMemory().uploadGpu(pb, 256, GpuBuffer.USAGE_UNIFORM);
        }
        RenderSystem.setProjectionMatrix(projSlice, com.mojang.blaze3d.ProjectionType.ORTHOGRAPHIC);
        modelView.set(view);
        CameraRenderState cardCam = PlayerShadows.sunCamera(main, camPos, view, proj);
        SubmitNodeStorage storage = new SubmitNodeStorage();
        erd.submit(state, cardCam, state.x - camPos.x, state.y - camPos.y, state.z - camPos.z, pose, storage);
        encoder.clearColorAndDepthTextures(tileColor, new Vector4f(0f, 0f, 0f, 0f), tileDepth, 0.0);
        FeatureRenderDispatcher.PreparedFrame frame = dispatcher.prepareFrame(storage);
        try (RenderPass pass = encoder.createRenderPass(() -> "Quasium avatar impostor",
                io.github.kriskreemurr.quasarmc.core.render.PassLayouts.of(tileColorView, tileDepthView), tileColorView,
                Optional.empty(), tileDepthView, OptionalDouble.empty())) {
            RenderSystem.bindDefaultUniforms(pass);
            frame.executeSolid(pass);
            frame.executeTranslucent(pass);
        } finally {
            frame.close();
        }
        encoder.copyTextureToTexture(tileColor, atlas, 0, t.x(), t.y(), 0, 0, TILE, TILE);
        t.halfSize = half;
        t.centerY = centerY;
        return true;
    }

    private static void ensureTargets(GpuDevice device) {
        if (atlas != null) return;
        int usage = GpuTexture.USAGE_RENDER_ATTACHMENT | GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_COPY_DST
                | GpuTexture.USAGE_COPY_SRC;
        atlas = device.createTexture("quasium_avatar_impostor_atlas", usage, GpuFormat.RGBA8_UNORM, ATLAS, ATLAS, 1, 1);
        atlasView = device.createTextureView(atlas);
        tileColor = device.createTexture("quasium_avatar_impostor_tile", usage, GpuFormat.RGBA8_UNORM, TILE, TILE, 1, 1);
        tileColorView = device.createTextureView(tileColor);
        tileDepth = device.createTexture("quasium_avatar_impostor_tile_depth", usage, GpuFormat.D32_FLOAT, TILE, TILE, 1, 1);
        tileDepthView = device.createTextureView(tileDepth);
        RenderSystem.getDevice().createCommandEncoder().clearColorTexture(atlas, new Vector4f(0f, 0f, 0f, 0f));
        // the cards' render type finds the atlas by id
        com.mojang.renderpearl.api.textures.GpuSampler sampler = device.createSampler(
                com.mojang.renderpearl.api.textures.AddressMode.CLAMP_TO_EDGE, com.mojang.renderpearl.api.textures.AddressMode.CLAMP_TO_EDGE,
                com.mojang.renderpearl.api.textures.FilterMode.LINEAR, com.mojang.renderpearl.api.textures.FilterMode.LINEAR, 1, OptionalDouble.empty());
        Minecraft.getInstance().getTextureManager().registerProvider(ATLAS_ID,
                new net.minecraft.client.renderer.texture.ExternalTextureProvider(
                        new net.minecraft.client.renderer.texture.TextureResources(atlas, atlasView, sampler)));
    }

    private static void stats() {
        long now = System.nanoTime();
        if (windowStart == 0) windowStart = now;
        long span = now - windowStart;
        if (span < 1_000_000_000L) return;
        double s = span / 1e9;
        line = failed ? "Impostors: FAILED (see log)"
                : !QuasiumConfig.avatarImpostors ? "Impostors: off (avatarImpostors=false)"
                : String.format(Locale.ROOT,
                        "Impostors: %d of %d players as cards (max full %d, %d hidden by walls), %.0f cards drawn/frame, %.0f card shadows/frame, %.0f refreshes/s, %d/%d tiles, %.3f ms/frame CPU",
                        statCards, statPlayers, QuasiumConfig.maxFullAvatars, statHidden, statDrawn / (double) Math.max(1, frameCount),
                        statShadowCards / (double) Math.max(1, frameCount),
                        statRenders / s, TILES.size(), GRID * GRID,
                        statNs / 1e6 / Math.max(1, frameCount));
        statRenders = 0;
        statDrawn = 0;
        statShadowCards = 0;
        statNs = 0;
        frameCount = 0;
        windowStart = now;
    }

    private static int frameCount;
}
