package io.github.kriskreemurr.quasarmc.unbound.offgrid.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.kriskreemurr.quasarmc.unbound.QuasarUnbound;
import io.github.kriskreemurr.quasarmc.unbound.offgrid.OffGrid;
import io.github.kriskreemurr.quasarmc.unbound.offgrid.OffGridCarpet;
import io.github.kriskreemurr.quasarmc.unbound.offgrid.OffGridPlacePayload;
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
 * and right-click places it off-grid instead of on the grid.
 */
public final class OffGridClient {
    private OffGridClient() {}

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
        return new KeyMapping("key." + QuasarUnbound.MODID + "." + name, InputConstants.Type.KEYBOARD, code, CATEGORY);
    }

    static final int[] STEPS = {1, 5, 15};
    /** a fixed id far from the server's (which count up from 0) */
    static final int GHOST_ID = -0x51C0FFE;

    static boolean on;
    static float yaw;
    static int step = 2;
    static OffGridCarpet ghost;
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
        modBus.addListener(EntityRenderersEvent.RegisterRenderers.class,
            e -> e.registerEntityRenderer(OffGrid.CARPET.get(), OffGridCarpetRenderer::new));
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, e -> tick());
        NeoForge.EVENT_BUS.addListener(InputEvent.InteractionKeyMappingTriggered.class, OffGridClient::onUse);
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
        while (TURN_LEFT.consumeClick()) turn(mc, -STEPS[step]);
        while (TURN_RIGHT.consumeClick()) turn(mc, STEPS[step]);
        while (STEP.consumeClick()) {
            step = (step + 1) % STEPS.length;
            say(mc, "Turn step: " + STEPS[step] + "°");
        }
        while (COPY.consumeClick()) {
            if (mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult eh && eh.getEntity() instanceof OffGridCarpet c) {
                yaw = c.yaw();
                say(mc, "Copied angle: " + Math.round(yaw * 10f) / 10f + "°");
            } else if (on) {
                say(mc, "Aim at a placed off-grid carpet to copy its angle");
            }
        }
        updateGhost(mc);
    }

    private static void turn(Minecraft mc, int by) {
        yaw = ((yaw + by) % 360f + 360f) % 360f;
        if (on) say(mc, "Rotation: " + Math.round(yaw) + "° (step " + STEPS[step] + "°)");
    }

    /** off-grid mode on and a carpet in the main hand */
    private static boolean active(Minecraft mc) {
        return on && OffGrid.isCarpet(mc.player.getMainHandItem());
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
        gyaw = yaw;
        snapped = false;
        OffGridCarpet near = FREE.isDown() ? null : nearest(mc.level, hx, gy, hz);
        if (near != null) {
            double[] a = OffGrid.axes(near.yaw());
            double dx = hx - near.getX(), dz = hz - near.getZ();
            double lu = magnet(OffGrid.snap(dx * a[0] + dz * a[1]));
            double lv = magnet(OffGrid.snap(dx * a[2] + dz * a[3]));
            gx = near.getX() + lu * a[0] + lv * a[2];
            gz = near.getZ() + lu * a[1] + lv * a[3];
            gyaw = near.yaw();
            snapped = true;
            return true;
        }
        gx = OffGrid.snap(hx);
        gz = OffGrid.snap(hz);
        return true;
    }

    /** a local offset close to a whole number of carpets (flush or in line) becomes exactly that */
    private static double magnet(double v) {
        double r = Math.round(v);
        return Math.abs(v - r) < MAGNET ? r : v;
    }

    private static OffGridCarpet nearest(ClientLevel level, double x, double y, double z) {
        var box = new net.minecraft.world.phys.AABB(x - SNAP_SEARCH, y - 0.1, z - SNAP_SEARCH, x + SNAP_SEARCH, y + 0.1, z + SNAP_SEARCH);
        OffGridCarpet best = null;
        double bestD = SNAP_SEARCH * SNAP_SEARCH;
        for (OffGridCarpet c : level.getEntitiesOfClass(OffGridCarpet.class, box, c -> !c.ghost && !c.isRemoved())) {
            if (Math.abs(c.getY() - y) > 0.01) continue;
            double d = (c.getX() - x) * (c.getX() - x) + (c.getZ() - z) * (c.getZ() - z);
            if (d < bestD) {
                bestD = d;
                best = c;
            }
        }
        return best;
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
        ghost.setCarpet(((BlockItem) held.getItem()).getBlock().defaultBlockState());
        ghost.setPos(gx, gy, gz);
        ghost.setYaw(gyaw);
        ghost.setOldPosAndRot();
        ghost.ghostValid = OffGrid.check(level, gx, gy, gz, gyaw) == null;
    }

    private static void removeGhost(ClientLevel level) {
        if (ghost != null && ghost.level() == level) level.removeEntity(ghost.getId(), Entity.RemovalReason.DISCARDED);
        ghost = null;
    }

    /** right-click in off-grid mode with a carpet: place it off-grid (or nothing), never on the grid */
    private static void onUse(InputEvent.InteractionKeyMappingTriggered e) {
        Minecraft mc = Minecraft.getInstance();
        if (!e.isUseItem() || e.getHand() != InteractionHand.MAIN_HAND || mc.player == null || !active(mc)) return;
        e.setCanceled(true);
        if (ghost != null && ghost.ghostValid) {
            ClientPacketDistributor.sendToServer(new OffGridPlacePayload(gx, gy, gz, gyaw));
            e.setSwingHand(true);
        } else {
            e.setSwingHand(false);
            String why = ghost == null ? "aim at the top of a block" : OffGrid.check(mc.level, gx, gy, gz, gyaw);
            if (why != null) say(mc, "Can't place: " + why);
        }
    }
}
