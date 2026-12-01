package io.github.kriskreemurr.quasarmc.unbound.offgrid;

import io.github.kriskreemurr.quasarmc.unbound.QuasarUnbound;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CarpetBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.core.Direction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Off-grid furniture, starting with carpets (user, 2026-12-01). Hold a carpet, press X for off-grid mode, aim at the
 * top of a block: the carpet goes exactly where you aim (1-pixel steps) at any angle (arrow keys; Z changes the step
 * 1/5/15 degrees), with a preview. No overlapping (other off-grid carpets, grid carpets, anything solid), and it has
 * to lie on something. Breaks like a block (one punch).
 *
 * <p>Rules here are shared by the client preview and the server, so the preview never lies.
 */
public final class OffGrid {
    private OffGrid() {}

    /** a carpet is 1x1 blocks and 1 pixel tall */
    static final double HALF = 0.5, HEIGHT = 1.0 / 16.0;
    /** touching is fine, overlapping by more than this isn't */
    static final double EPS = 1e-3;

    private static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.ENTITY_TYPE, QuasarUnbound.MODID);

    public static final Supplier<EntityType<OffGridCarpet>> CARPET = ENTITIES.register("offgrid_carpet",
            id -> EntityType.Builder.<OffGridCarpet>of(OffGridCarpet::new, MobCategory.MISC)
                    .sized(1f, (float) HEIGHT)
                    .clientTrackingRange(10)
                    .updateInterval(100)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, id)));

    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
        modBus.addListener(RegisterPayloadHandlersEvent.class, e -> e.registrar("1")
                .playToServer(OffGridPlacePayload.TYPE, OffGridPlacePayload.STREAM_CODEC,
                    (p, ctx) -> place((ServerPlayer) ctx.player(), p)));
    }

    /** a carpet that can go off-grid */
    public static boolean isCarpet(ItemStack stack) {
        return stack.getItem() instanceof BlockItem bi && bi.getBlock() instanceof CarpetBlock;
    }

    /** to the 1-pixel grid */
    public static double snap(double v) {
        return Math.round(v * 16.0) / 16.0;
    }

    /** the square's two axes in (x, z) for this yaw: same convention as the renderer's Y rotation */
    public static double[] axes(double yawDeg) {
        double r = Math.toRadians(yawDeg), c = Math.cos(r), s = Math.sin(r);
        return new double[] {c, -s, s, c}; // u = (c, -s), v = (s, c)
    }

    /** two squares (centres, yaws, half sizes) overlap by more than touching (separating axis test) */
    static boolean overlap(double ax, double az, double ayaw, double ah, double bx, double bz, double byaw, double bh) {
        double[] a = axes(ayaw), b = axes(byaw);
        double dx = bx - ax, dz = bz - az;
        double[][] tests = {{a[0], a[1]}, {a[2], a[3]}, {b[0], b[1]}, {b[2], b[3]}};
        for (double[] t : tests) {
            double ra = ah * (Math.abs(t[0] * a[0] + t[1] * a[1]) + Math.abs(t[0] * a[2] + t[1] * a[3]));
            double rb = bh * (Math.abs(t[0] * b[0] + t[1] * b[1]) + Math.abs(t[0] * b[2] + t[1] * b[3]));
            if (Math.abs(t[0] * dx + t[1] * dz) >= ra + rb - EPS) return false;
        }
        return true;
    }

    /** top of the collision shape of the block holding point (x, y-tiny, z), or NaN if nothing there */
    private static double floorAt(Level level, double x, double y, double z) {
        BlockPos pos = BlockPos.containing(x, y - 1e-4, z);
        VoxelShape shape = level.getBlockState(pos).getCollisionShape(level, pos, CollisionContext.empty());
        if (shape.isEmpty()) return Double.NaN;
        return pos.getY() + shape.max(Direction.Axis.Y);
    }

    /** lies on something: the centre and at least 2 of 4 points near the corners are on a surface at this height */
    static boolean supported(Level level, double x, double y, double z, float yaw) {
        if (!(Math.abs(floorAt(level, x, y, z) - y) < EPS)) return false;
        double[] a = axes(yaw);
        double k = 0.35;
        int ok = 0;
        for (int i = -1; i <= 1; i += 2) for (int j = -1; j <= 1; j += 2) {
            double px = x + k * (i * a[0] + j * a[2]), pz = z + k * (i * a[1] + j * a[3]);
            if (Math.abs(floorAt(level, px, y, pz) - y) < EPS) ok++;
        }
        return ok >= 2;
    }

    /** null if a carpet can go here, else a short reason (shown by the preview) */
    public static String check(Level level, double x, double y, double z, float yaw) {
        if (!supported(level, x, y, z, yaw)) return "nothing under it";
        double reach = HALF * Math.sqrt(2) + EPS;
        // blocks it would sit inside: any solid shape reaching above the carpet's bottom, or a grid carpet
        int y0 = (int) Math.floor(y + 1e-4);
        for (int bx = (int) Math.floor(x - reach); bx <= (int) Math.floor(x + reach); bx++) {
            for (int bz = (int) Math.floor(z - reach); bz <= (int) Math.floor(z + reach); bz++) {
                if (!overlap(x, z, yaw, HALF, bx + 0.5, bz + 0.5, 0, 0.5)) continue;
                BlockPos pos = new BlockPos(bx, y0, bz);
                BlockState state = level.getBlockState(pos);
                if (state.getBlock() instanceof CarpetBlock) return "a carpet is there";
                VoxelShape shape = state.getCollisionShape(level, pos, CollisionContext.empty());
                if (!shape.isEmpty() && y0 + shape.max(Direction.Axis.Y) > y + EPS) return "something is in the way";
            }
        }
        // other off-grid carpets at the same height
        AABB around = new AABB(x - 1.5, y - 0.1, z - 1.5, x + 1.5, y + 0.1, z + 1.5);
        for (OffGridCarpet c : level.getEntitiesOfClass(OffGridCarpet.class, around, c -> !c.ghost && !c.isRemoved())) {
            if (Math.abs(c.getY() - y) < 0.01 && overlap(x, z, yaw, HALF, c.getX(), c.getZ(), c.yaw(), HALF)) {
                return "overlaps another carpet";
            }
        }
        return null;
    }

    // ---- collision: walk on them like a vanilla carpet ----

    /** off-grid carpets loaded per level (so collision costs nothing in a world without any) */
    private static final java.util.Map<Level, int[]> LOADED =
            java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    static void loaded(Level level, int delta) {
        synchronized (LOADED) {
            int[] n = LOADED.computeIfAbsent(level, l -> new int[1]);
            n[0] = Math.max(0, n[0] + delta);
        }
    }

    private static boolean anyLoaded(Level level) {
        int[] n = LOADED.get(level);
        return n != null && n[0] > 0;
    }

    /**
     * Vanilla's rule: a carpet holds you up as soon as any part of your hitbox is over it. For each off-grid carpet in
     * the area being checked, one quick overlap test between the area (grid-aligned) and the carpet's real turned
     * square; if they overlap, one 1-pixel box (the area over the carpet's box), else nothing. Called for every
     * entity's movement (Entity collide / collectAllColliders), added to the entity colliders.
     */
    public static java.util.List<VoxelShape> withCarpets(java.util.List<VoxelShape> base, net.minecraft.world.entity.Entity source,
            Level level, AABB area) {
        if (source instanceof OffGridCarpet || !anyLoaded(level) || area.getSize() < 1e-7) return base;
        java.util.List<OffGridCarpet> near = level.getEntitiesOfClass(OffGridCarpet.class, area.inflate(1e-7), c -> !c.ghost);
        if (near.isEmpty()) return base;
        java.util.List<VoxelShape> out = null;
        double cx = (area.minX + area.maxX) / 2, cz = (area.minZ + area.maxZ) / 2;
        double hx = (area.maxX - area.minX) / 2, hz = (area.maxZ - area.minZ) / 2;
        for (OffGridCarpet c : near) {
            if (!overlapRect(c.getX(), c.getZ(), c.yaw(), cx, cz, hx, hz)) continue;
            AABB box = c.getBoundingBox();
            double x0 = Math.max(box.minX, area.minX), x1 = Math.min(box.maxX, area.maxX);
            double z0 = Math.max(box.minZ, area.minZ), z1 = Math.min(box.maxZ, area.maxZ);
            if (x1 - x0 < 1e-7 || z1 - z0 < 1e-7) continue;
            if (out == null) out = new java.util.ArrayList<>(base);
            out.add(net.minecraft.world.phys.shapes.Shapes.box(x0, c.getY(), z0, x1, c.getY() + HEIGHT, z1));
        }
        return out == null ? base : out;
    }

    /** the off-grid carpet this entity is standing on (any part of its hitbox over it), or null */
    public static BlockState carpetUnder(net.minecraft.world.entity.Entity e) {
        Level level = e.level();
        if (e instanceof OffGridCarpet || !anyLoaded(level)) return null;
        AABB b = e.getBoundingBox();
        double feet = e.getY();
        AABB probe = new AABB(b.minX, feet - HEIGHT - 0.05, b.minZ, b.maxX, feet + 0.01, b.maxZ);
        double cx = (b.minX + b.maxX) / 2, cz = (b.minZ + b.maxZ) / 2, hx = (b.maxX - b.minX) / 2, hz = (b.maxZ - b.minZ) / 2;
        for (OffGridCarpet c : level.getEntitiesOfClass(OffGridCarpet.class, probe, c -> !c.ghost)) {
            if (Math.abs(c.getY() + HEIGHT - feet) < 0.02 && overlapRect(c.getX(), c.getZ(), c.yaw(), cx, cz, hx, hz)) return c.carpet();
        }
        return null;
    }

    /** the carpet's turned square overlaps a grid-aligned rectangle (centre, half sizes) */
    static boolean overlapRect(double ax, double az, double ayaw, double bx, double bz, double bhx, double bhz) {
        double[] a = axes(ayaw);
        double dx = bx - ax, dz = bz - az;
        // the rectangle's axes (x, z), then the carpet's two
        if (Math.abs(dx) >= bhx + HALF * (Math.abs(a[0]) + Math.abs(a[2]))) return false;
        if (Math.abs(dz) >= bhz + HALF * (Math.abs(a[1]) + Math.abs(a[3]))) return false;
        if (Math.abs(dx * a[0] + dz * a[1]) >= HALF + bhx * Math.abs(a[0]) + bhz * Math.abs(a[1])) return false;
        if (Math.abs(dx * a[2] + dz * a[3]) >= HALF + bhx * Math.abs(a[2]) + bhz * Math.abs(a[3])) return false;
        return true;
    }

    /** server: the player asked to place the carpet in their main hand here */
    static void place(ServerPlayer player, OffGridPlacePayload p) {
        ItemStack stack = player.getMainHandItem();
        if (!isCarpet(stack) || !player.isAlive() || player.isSpectator()) return;
        // no re-snapping here: a carpet lined up with a turned neighbour sits on that neighbour's pixel grid
        double x = p.x(), z = p.z(), y = p.y();
        if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z) || !Float.isFinite(p.yaw())) return;
        float yaw = ((p.yaw() % 360f) + 360f) % 360f;
        double range = player.blockInteractionRange() + 1.0;
        if (player.getEyePosition().distanceToSqr(x, y, z) > range * range) return;
        ServerLevel level = player.level();
        if (check(level, x, y, z, yaw) != null) return;
        BlockState state = ((BlockItem) stack.getItem()).getBlock().defaultBlockState();
        OffGridCarpet carpet = new OffGridCarpet(CARPET.get(), level);
        carpet.setCarpet(state);
        carpet.setPos(x, y, z);
        carpet.setYaw(yaw);
        level.addFreshEntity(carpet);
        SoundType sound = state.getSoundType();
        level.playSound(null, x, y, z, sound.getPlaceSound(), SoundSource.BLOCKS, (sound.getVolume() + 1f) / 2f, sound.getPitch() * 0.8f);
        if (!player.getAbilities().instabuild) stack.shrink(1);
        // the client already swung its own arm; show it to everyone else
        player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
    }
}
