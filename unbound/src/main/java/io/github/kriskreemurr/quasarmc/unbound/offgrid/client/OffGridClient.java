package io.github.kriskreemurr.quasarmc.unbound.offgrid.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.kriskreemurr.quasarmc.unbound.QuasarUnbound;
import io.github.kriskreemurr.quasarmc.unbound.offgrid.OffGrid;
import io.github.kriskreemurr.quasarmc.unbound.offgrid.OffGridCarpet;
import io.github.kriskreemurr.quasarmc.unbound.offgrid.OffGridPlacePayload;
import io.github.kriskreemurr.quasarmc.unbound.offgrid.OffGridBreakPayload;
import io.github.kriskreemurr.quasarmc.unbound.offgrid.OffGridChunkData;
import io.github.kriskreemurr.quasarmc.unbound.offgrid.OffGridPiece;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Off-grid placement controls (client): X toggles off-grid mode, left/right arrows turn the carpet, Z cycles the turn
 * step (1, 5, 15 degrees), C copies the angle of the carpet you aim at, hold Alt to stop lining up with neighbours. While on and holding a carpet, a preview copy follows your aim (green = fits, red = not),
 * and right-click places it off-grid instead of on the grid. Punching a piece breaks it. Placed pieces are baked into
 * the chunk mesh ({@link OffGridMesher}).
 */
public final class OffGridClient {
    private OffGridClient() {}

    /**
     * Must stay ABOVE the keys: static fields are set up top to bottom, and a key made before this exists gets a
     * null context (NeoForge then throws on every keypress and the Controls screen crashes).
     *
     * The off-grid keys only work while you hold something that can go off-grid (and no screen is open), and only
     * clash with each other and other in-game keys on the same button.
     */
    static final net.neoforged.neoforge.client.settings.IKeyConflictContext HOLDING = new net.neoforged.neoforge.client.settings.IKeyConflictContext() {
        @Override
        public boolean isActive() {
            Minecraft mc = Minecraft.getInstance();
            return mc.gui.screen() == null && mc.player != null && OffGrid.canGoOffGrid(mc.player.getMainHandItem());
        }

        /**
         * Also "in game": NeoForge ignores no-modifier keys whose context doesn't overlap in-game keys whenever Ctrl,
         * Shift or Alt is held (sprinting/sneaking), which made the off-grid keys dead. Real clashes with other
         * in-game keys on the same button still show in Controls.
         */
        @Override
        public boolean conflicts(net.neoforged.neoforge.client.settings.IKeyConflictContext other) {
            return other == this || other == net.neoforged.neoforge.client.settings.KeyConflictContext.IN_GAME;
        }
    };

    @SuppressWarnings("deprecation")
    static final KeyMapping.Category CATEGORY =
            KeyMapping.Category.register(Identifier.fromNamespaceAndPath(QuasarUnbound.MODID, "building"));
    static final KeyMapping TOGGLE = key("offgrid_toggle", InputConstants.KEY_X);
    static final KeyMapping TURN_LEFT = key("offgrid_turn_left", InputConstants.KEY_LEFT);
    static final KeyMapping TURN_RIGHT = key("offgrid_turn_right", InputConstants.KEY_RIGHT);
    static final KeyMapping STEP = key("offgrid_step", InputConstants.KEY_Z);
    /** aim at a placed off-grid carpet: take its angle */
    static final KeyMapping COPY = key("offgrid_copy_angle", InputConstants.KEY_C);
    /** hold to place freely (no snapping to nearby carpets) */
    static final KeyMapping FREE = key("offgrid_free", InputConstants.KEY_LALT);

    /** look for a carpet to line up with within this distance of where you aim (blocks) */
    static final double SNAP_SEARCH = 1.6;
    /** pull flush against a neighbour's edge (or in line with it) when this close (blocks) */
    static final double MAGNET = 0.25;

    private static KeyMapping key(String name, int code) {
        return new KeyMapping("key." + QuasarUnbound.MODID + "." + name, HOLDING, InputConstants.Type.KEYBOARD, code, CATEGORY);
    }

    static final int[] STEPS = {1, 5, 15};
    /** a fixed id far from the server's (which count up from 0) */
    static final int GHOST_ID = -0x51C0FFE;

    static boolean on;
    static float yaw;
    /**
     * Fences: the turn (degrees) each new post makes from the way the fence runs. Set with the arrow keys while the
     * preview continues a post; it stays set, so clicking post after post with the same turn draws a regular shape
     * (15 degrees = a 24-sided circle, 90 = a square). 0 = straight on.
     */
    static float fenceTurn;
    static int step = 2;
    static OffGridCarpet ghost;
    /** why the preview can't be placed (null = it can), for the hints */
    static String why;
    /** where the preview is (valid only while ghost != null) */
    static double gx, gy, gz;

    public static void register(IEventBus modBus) {
        modBus.addListener(RegisterKeyMappingsEvent.class, e -> {
            e.register(TOGGLE);
            e.register(TURN_LEFT);
            e.register(TURN_RIGHT);
            e.register(STEP);
            e.register(COPY);
            e.register(FREE);
        });
        // 26.4: entity renderers are a client registry, keyed by the entity type's id
        modBus.addListener(net.neoforged.neoforge.registries.RegisterEvent.class,
            e -> e.register(net.minecraft.client.core.registries.ClientRegistries.ENTITY_RENDERER,
                net.minecraft.resources.Identifier.fromNamespaceAndPath(io.github.kriskreemurr.quasarmc.unbound.QuasarUnbound.MODID, "offgrid_carpet"),
                () -> (net.minecraft.client.renderer.entity.EntityRendererProvider<io.github.kriskreemurr.quasarmc.unbound.offgrid.OffGridCarpet>) OffGridCarpetRenderer::new));
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, e -> tick());
        NeoForge.EVENT_BUS.addListener(InputEvent.InteractionKeyMappingTriggered.class, OffGridClient::onUse);
        NeoForge.EVENT_BUS.addListener(InputEvent.InteractionKeyMappingTriggered.class, OffGridClient::onAttack);
        NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.client.event.AddSectionGeometryEvent.class, OffGridMesher::onSectionRebuild);
        OffGrid.clientHook = OffGridClient::chunkChanged;
    }

    private static void say(Minecraft mc, String text) {
        mc.gui.hud.setOverlayMessage(Component.literal(text), false);
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            ghost = null;
            return;
        }
        while (TOGGLE.consumeClick()) {
            on = !on;
            say(mc, on ? "Off-grid placement: ON (arrows turn, Z step " + STEPS[step] + "°)" : "Off-grid placement: OFF");
        }
        boolean fenceTurning = OffGrid.isFenceItem(mc.player.getMainHandItem()) && ghost != null && snapped;
        while (TURN_LEFT.consumeClick()) { if (fenceTurning) fenceTurnBy(mc, -STEPS[step]); else turn(mc, -STEPS[step]); }
        while (TURN_RIGHT.consumeClick()) { if (fenceTurning) fenceTurnBy(mc, STEPS[step]); else turn(mc, STEPS[step]); }
        while (STEP.consumeClick()) {
            step = (step + 1) % STEPS.length;
            say(mc, "Turn step: " + STEPS[step] + "°");
        }
        while (COPY.consumeClick()) {
            OffGridPiece c = aimedPiece(mc);
            if (c == null && OffGrid.isFenceItem(mc.player.getMainHandItem())) {
                fenceTurn = 0;
                say(mc, "Fence: straight on");
            } else if (c != null) {
                yaw = c.yaw();
                say(mc, "Copied angle: " + Math.round(yaw * 10f) / 10f + "°");
            } else if (on) {
                say(mc, "Aim at a placed off-grid object to copy its angle");
            }
        }
        updateGhost(mc);
    }

    private static void fenceTurnBy(Minecraft mc, int by) {
        fenceTurn = (float) Math.IEEEremainder(fenceTurn + by, 360.0);
        if (Math.abs(fenceTurn) > 135f) fenceTurn = Math.signum(fenceTurn) * 135f; // sharper than 45 between rails can't link
        say(mc, "Fence turn: " + (fenceTurn > 0 ? "+" : "") + Math.round(fenceTurn) + "° (step " + STEPS[step] + "°, C = straight)");
    }

    private static void turn(Minecraft mc, int by) {
        yaw = ((yaw + by) % 360f + 360f) % 360f;
        if (on) say(mc, "Rotation: " + Math.round(yaw) + "° (step " + STEPS[step] + "°)");
    }

    /** off-grid mode on and a carpet in the main hand */
    static boolean active(Minecraft mc) {
        return on && OffGrid.canGoOffGrid(mc.player.getMainHandItem());
    }

    /** angle used by the preview this tick (your angle, or a neighbour's while lined up with it) */
    static float gyaw;
    /** the preview is lined up with a neighbour */
    static boolean snapped;

    /**
     * The spot you aim at: top face of a block. Near another off-grid carpet at the same height (and Alt not held),
     * line up with it: take its angle and snap to ITS pixel grid, pulled flush against its edge or in line with it
     * when close, so turned carpets tile without seams. Otherwise x/z go on the world's 1-pixel grid at your angle.
     */
    private static boolean target(Minecraft mc) {
        HitResult hit = mc.hitResult;
        if (!(hit instanceof BlockHitResult bhr) || hit.getType() != HitResult.Type.BLOCK || bhr.getDirection() != Direction.UP) return false;
        double hx = bhr.getLocation().x, hz = bhr.getLocation().z;
        gy = bhr.getLocation().y;
        // furniture (beds) goes on top of an off-grid rug where you aim
        if (OffGrid.isBedItem(mc.player.getMainHandItem()) && rugUnder(mc.level, hx, gy, hz)) gy += 1.0 / 16.0;
        gyaw = yaw;
        snapped = false;
        if (OffGrid.isFenceItem(mc.player.getMainHandItem())) {
            fenceTarget(mc, hx, hz);
            return true;
        }
        OffGridPiece near = FREE.isDown() ? null : nearest(mc.level, hx, gy, hz);
        if (near != null) {
            double[] a = OffGrid.axes(near.yaw());
            double dx = hx - near.x(), dz = hz - near.z();
            double lu = magnet(OffGrid.snap(dx * a[0] + dz * a[1]));
            double lv = magnet(OffGrid.snap(dx * a[2] + dz * a[3]));
            gx = near.x() + lu * a[0] + lv * a[2];
            gz = near.z() + lu * a[1] + lv * a[3];
            gyaw = near.yaw();
            snapped = true;
            return true;
        }
        gx = OffGrid.snap(hx);
        gz = OffGrid.snap(hz);
        return true;
    }

    /**
     * Fence posts: near another post at the same height (Alt not held), the new post goes exactly 1 block from it,
     * in the direction you aim, with the angle snapped to the turn step and measured from the way the fence already
     * runs (so a straight continuation is 0 and stays perfectly straight). Otherwise the post goes on the 1-pixel grid.
     */
    private static void fenceTarget(Minecraft mc, double hx, double hz) {
        OffGridPiece near = FREE.isDown() ? null : nearestPost(mc.level, hx, gy, hz);
        if (near == null) {
            // first post of a fence: the middle of the block you aim at (Alt = anywhere on the pixel grid)
            if (FREE.isDown()) {
                gx = OffGrid.snap(hx);
                gz = OffGrid.snap(hz);
            } else {
                gx = Math.floor(hx) + 0.5;
                gz = Math.floor(hz) + 0.5;
            }
            return;
        }
        // the way the fence runs at this post: away from its linked neighbour (with two or more links, the one you
        // aim past); a lone post uses your off-grid rotation
        java.util.List<OffGridPiece> links = OffGrid.links(mc.level, near);
        double aim = Math.atan2(hz - near.z(), hx - near.x());
        double base;
        if (links.isEmpty()) {
            base = Math.toRadians(yaw);
        } else {
            base = 0;
            double best = Double.MAX_VALUE;
            for (OffGridPiece l : links) {
                double away = Math.atan2(near.z() - l.z(), near.x() - l.x());
                double off = Math.abs(Math.IEEEremainder(aim - away, Math.PI * 2));
                if (off < best) { best = off; base = away; }
            }
        }
        // the line's direction goes back onto the turn-step angles (multiples of 1/5/15 degrees): a post forced into
        // place by hand (Alt) is never exactly in line, and "straight on" from it would carry its small error along;
        // this way the next snapped post straightens the line again
        double stepRad = Math.toRadians(STEPS[step]);
        base = Math.round(base / stepRad) * stepRad;
        double a = base + Math.toRadians(fenceTurn);
        gx = near.x() + Math.cos(a) * OffGrid.LINK_MIN;
        gz = near.z() + Math.sin(a) * OffGrid.LINK_MIN;
        // the post faces along the fence
        gyaw = (float) Math.toDegrees(Math.atan2(-Math.cos(a), -Math.sin(a)));
        snapped = true;
    }

    private static OffGridPiece nearestPost(ClientLevel level, double x, double y, double z) {
        OffGridPiece[] best = {null};
        double[] bestD = {SNAP_SEARCH * SNAP_SEARCH};
        OffGrid.forPieces(level, x - SNAP_SEARCH, z - SNAP_SEARCH, x + SNAP_SEARCH, z + SNAP_SEARCH, c -> {
            if (!OffGrid.isFence(c.state()) || Math.abs(c.y() - y) > 0.01) return;
            double d = (c.x() - x) * (c.x() - x) + (c.z() - z) * (c.z() - z);
            if (d < bestD[0]) {
                bestD[0] = d;
                best[0] = c;
            }
        });
        return best[0];
    }

    /** an off-grid carpet lies at this height under (x, z) */
    private static boolean rugUnder(ClientLevel level, double x, double y, double z) {
        boolean[] hit = {false};
        OffGrid.forPieces(level, x - 1.5, z - 1.5, x + 1.5, z + 1.5, p -> {
            if (hit[0] || OffGrid.isBed(p.state()) || Math.abs(p.y() - y) > 0.01) return;
            double[] a = OffGrid.axes(p.yaw());
            double dx = x - p.x(), dz = z - p.z();
            if (Math.abs(dx * a[0] + dz * a[1]) <= 0.5 && Math.abs(dx * a[2] + dz * a[3]) <= 0.5) hit[0] = true;
        });
        return hit[0];
    }

    /** a local offset close to a whole number of carpets (flush or in line) becomes exactly that */
    private static double magnet(double v) {
        double r = Math.round(v);
        return Math.abs(v - r) < MAGNET ? r : v;
    }

    private static OffGridPiece nearest(ClientLevel level, double x, double y, double z) {
        OffGridPiece[] best = {null};
        double[] bestD = {SNAP_SEARCH * SNAP_SEARCH};
        OffGrid.forPieces(level, x - SNAP_SEARCH, z - SNAP_SEARCH, x + SNAP_SEARCH, z + SNAP_SEARCH, c -> {
            if (Math.abs(c.y() - y) > 0.01) return;
            double d = (c.x() - x) * (c.x() - x) + (c.z() - z) * (c.z() - z);
            if (d < bestD[0]) {
                bestD[0] = d;
                best[0] = c;
            }
        });
        return best[0];
    }

    /** the off-grid piece under your crosshair (nearer than the block or entity you aim at), or null */
    static OffGridPiece aimedPiece(Minecraft mc) {
        if (mc.player == null || mc.level == null) return null;
        // Same eye and ray as the crosshair's own pick (this frame's partial tick), and the block distance measured
        // here along that same ray. Comparing against mc.hitResult's location from a different eye position let a
        // block 1 px under a carpet win while moving, so clicks punched through pieces (offgrid-punch-1).
        float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
        var eye = mc.player.getEyePosition(pt);
        var look = mc.player.getViewVector(pt);
        double max = mc.player.blockInteractionRange();
        var end = eye.add(look.scale(max));
        var block = mc.level.clip(new net.minecraft.world.level.ClipContext(eye, end,
                net.minecraft.world.level.ClipContext.Block.OUTLINE, net.minecraft.world.level.ClipContext.Fluid.NONE, mc.player));
        if (block.getType() != HitResult.Type.MISS) max = Math.min(max, eye.distanceTo(block.getLocation()) + 1e-3);
        if (mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.ENTITY) {
            max = Math.min(max, eye.distanceTo(mc.hitResult.getLocation()) + 1e-3);
        }
        return OffGrid.pick(mc.level, eye, look, max);
    }

    /** punching: an off-grid piece in front of whatever else you aim at breaks (one hit, like a carpet block) */
    private static void onAttack(InputEvent.InteractionKeyMappingTriggered e) {
        Minecraft mc = Minecraft.getInstance();
        if (!e.isAttack() || mc.player == null || mc.player.isSpectator()) return;
        OffGridPiece p = aimedPiece(mc);
        if (p == null) return;
        ClientPacketDistributor.sendToServer(new OffGridBreakPayload(p.x(), p.y(), p.z()));
        e.setSwingHand(true);
        e.setCanceled(true);
    }

    /** a chunk's pieces arrived or changed: re-mesh the sections they're in (before and after) */
    private static void chunkChanged(net.minecraft.world.level.chunk.LevelChunk chunk, OffGridChunkData before, OffGridChunkData after) {
        Minecraft mc = Minecraft.getInstance();
        java.util.Set<Long> sections = new java.util.HashSet<>();
        if (before != null) for (OffGridPiece p : before.pieces()) addSections(sections, p);
        for (OffGridPiece p : after.pieces()) addSections(sections, p);
        mc.execute(() -> {
            for (long key : sections) {
                mc.levelExtractor.setSectionDirty(net.minecraft.core.SectionPos.x(key), net.minecraft.core.SectionPos.y(key), net.minecraft.core.SectionPos.z(key));
            }
        });
    }

    /** the section a piece is in; for a fence post also the ones its neighbours could be in (their rails change too) */
    private static void addSections(java.util.Set<Long> out, OffGridPiece p) {
        out.add(net.minecraft.core.SectionPos.asLong(p.cell()));
        if (!OffGrid.isFence(p.state())) return;
        double r = OffGrid.LINK_MAX + 0.1;
        for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) {
            out.add(net.minecraft.core.SectionPos.asLong(net.minecraft.core.BlockPos.containing(p.x() + i * r, p.y() + 1e-4, p.z() + j * r)));
        }
    }

    private static void updateGhost(Minecraft mc) {
        ClientLevel level = mc.level;
        if (!active(mc) || !target(mc)) {
            removeGhost(level);
            return;
        }
        if (ghost == null || ghost.level() != level || ghost.isRemoved()) {
            ghost = new OffGridCarpet(OffGrid.CARPET.get(), level);
            ghost.ghost = true;
            ghost.setId(GHOST_ID);
            level.addEntity(ghost);
        }
        ItemStack held = mc.player.getMainHandItem();
        net.minecraft.world.level.block.state.BlockState piece = ((BlockItem) held.getItem()).getBlock().defaultBlockState();
        ghost.setCarpet(piece);
        ghost.setPos(gx, gy, gz);
        ghost.setYaw(gyaw);
        ghost.setOldPosAndRot();
        why = OffGrid.check(level, gx, gy, gz, gyaw, piece);
        ghost.ghostValid = why == null;
    }

    private static void removeGhost(ClientLevel level) {
        if (ghost != null && ghost.level() == level) level.removeEntity(ghost.getId(), Entity.RemovalReason.DISCARDED);
        ghost = null;
    }

    /**
     * Right-click in off-grid mode with a carpet or bed: place it off-grid (or nothing), never on the grid. Otherwise,
     * right-clicking an off-grid bed in front of whatever else you aim at: sleep in it.
     */
    private static void onUse(InputEvent.InteractionKeyMappingTriggered e) {
        Minecraft mc = Minecraft.getInstance();
        if (!e.isUseItem() || e.getHand() != InteractionHand.MAIN_HAND || mc.player == null) return;
        if (!active(mc)) {
            OffGridPiece p = aimedPiece(mc);
            if (p != null && OffGrid.isBed(p.state()) && !mc.player.isSpectator()) {
                ClientPacketDistributor.sendToServer(new io.github.kriskreemurr.quasarmc.unbound.offgrid.OffGridUsePayload(p.x(), p.y(), p.z()));
                e.setSwingHand(true);
                e.setCanceled(true);
            }
            return;
        }
        e.setCanceled(true);
        if (ghost != null && ghost.ghostValid) {
            ClientPacketDistributor.sendToServer(new OffGridPlacePayload(gx, gy, gz, gyaw));
            e.setSwingHand(true);
        } else {
            e.setSwingHand(false);
            String why = ghost == null ? "aim at the top of a block" : OffGridClient.why;
            if (why != null) say(mc, "Can't place: " + why);
        }
    }
}
