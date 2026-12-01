package io.github.kriskreemurr.quasarmc.unbound.offgrid;

import io.github.kriskreemurr.quasarmc.unbound.QuasarUnbound;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CarpetBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.jspecify.annotations.Nullable;

/**
 * Off-grid furniture, starting with carpets (user, 2026-12-01). Hold a carpet, press X for off-grid mode, aim at the
 * top of a block: the carpet goes exactly where you aim (1-pixel steps) at any angle (arrow keys; Z changes the step
 * 1/5/15 degrees), with a preview. No overlapping (other off-grid carpets, grid carpets, anything solid), and it has
 * to lie on something. Breaks like a block (one punch).
 *
 * <p><b>Storage (2026-12-01):</b> pieces live in their chunk's data ({@link OffGridChunkData}), saved with the chunk
 * and sent to the players who see it ({@link OffGridSyncPayload}), and are baked into the chunk mesh on the client (so they are lit exactly like
 * terrain and cost nothing per frame). The first version used one entity per carpet; old carpet entities convert
 * themselves into pieces.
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
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, QuasarUnbound.MODID);

    /** the v1 carpet entity: kept so old saves load (each converts itself into a piece), and as the preview */
    public static final Supplier<EntityType<OffGridCarpet>> CARPET = ENTITIES.register("offgrid_carpet",
            id -> EntityType.Builder.<OffGridCarpet>of(OffGridCarpet::new, MobCategory.MISC)
                    .sized(1f, (float) HEIGHT)
                    .clientTrackingRange(10)
                    .updateInterval(100)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, id)));

    /** client side: called when a chunk's pieces arrive or change (re-mesh) */
    public interface ClientHook {
        void changed(LevelChunk chunk, @Nullable OffGridChunkData before, OffGridChunkData after);
    }

    public static volatile @Nullable ClientHook clientHook;

    public static final Supplier<AttachmentType<OffGridChunkData>> DATA = ATTACHMENTS.register("offgrid",
            () -> AttachmentType.builder(() -> OffGridChunkData.EMPTY)
                    .serialize(OffGridChunkData.CODEC, d -> !d.isEmpty())
                    .build());

    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
        ATTACHMENTS.register(modBus);
        modBus.addListener(RegisterPayloadHandlersEvent.class, e -> e.registrar("1")
                .playToServer(OffGridPlacePayload.TYPE, OffGridPlacePayload.STREAM_CODEC,
                    (p, ctx) -> place((ServerPlayer) ctx.player(), p))
                .playToServer(OffGridBreakPayload.TYPE, OffGridBreakPayload.STREAM_CODEC,
                    (p, ctx) -> breakAt((ServerPlayer) ctx.player(), p))
                .playToClient(OffGridSyncPayload.TYPE, OffGridSyncPayload.STREAM_CODEC,
                    (p, ctx) -> receive(ctx.player().level(), p.cx(), p.cz(), new OffGridChunkData(p.pieces()))));
        NeoForge.EVENT_BUS.addListener(ChunkEvent.Load.class, e -> {
            LevelChunk chunk = e.getChunk();
            if (chunk.getLevel() != null && chunk.getLevel().isClientSide()) {
                // a sync message that came before its chunk
                OffGridChunkData waiting;
                synchronized (PENDING) {
                    waiting = PENDING.remove(ChunkPos.pack(chunk.getPos().x(), chunk.getPos().z()));
                }
                if (waiting != null) receive(chunk.getLevel(), chunk.getPos().x(), chunk.getPos().z(), waiting);
                return;
            }
            OffGridChunkData d = chunk.getExistingDataOrNull(DATA.get());
            if (d != null && !d.isEmpty()) index(chunk.getLevel(), chunk.getPos(), true);
        });
        // a player starts seeing a chunk: send its pieces
        NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.event.level.ChunkWatchEvent.Sent.class, e -> {
            OffGridChunkData d = e.getChunk().getExistingDataOrNull(DATA.get());
            if (d != null && !d.isEmpty()) {
                net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(e.getPlayer(),
                    new OffGridSyncPayload(e.getPos().x(), e.getPos().z(), d.pieces()));
            }
        });
        NeoForge.EVENT_BUS.addListener(ChunkEvent.Unload.class, e -> index(e.getChunk().getLevel(), e.getChunk().getPos(), false));
        NeoForge.EVENT_BUS.addListener(LevelTickEvent.Post.class, e -> {
            if (e.getLevel() instanceof ServerLevel sl && sl.getGameTime() % 20 == 7) checkSupport(sl);
        });
    }

    // ---- which chunks have pieces (per level), so everything else costs nothing where there are none ----

    private static final Map<Level, LongOpenHashSet> INDEX = Collections.synchronizedMap(new WeakHashMap<>());

    static void index(@Nullable Level level, ChunkPos pos, boolean has) {
        if (level == null) return;
        synchronized (INDEX) {
            LongOpenHashSet set = INDEX.computeIfAbsent(level, l -> new LongOpenHashSet());
            if (has) set.add(ChunkPos.pack(pos.x(), pos.z()));
            else set.remove(ChunkPos.pack(pos.x(), pos.z()));
        }
    }

    private static long[] indexed(Level level) {
        synchronized (INDEX) {
            LongOpenHashSet set = INDEX.get(level);
            return set == null || set.isEmpty() ? null : set.toLongArray();
        }
    }

    private static boolean indexedAt(Level level, int cx, int cz) {
        synchronized (INDEX) {
            LongOpenHashSet set = INDEX.get(level);
            return set != null && set.contains(ChunkPos.pack(cx, cz));
        }
    }

    /** the loaded chunk's pieces, or null */
    public static @Nullable OffGridChunkData data(Level level, int cx, int cz) {
        LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
        return chunk == null ? null : chunk.getExistingDataOrNull(DATA.get());
    }

    /** every piece whose chunk overlaps this x/z area */
    public static void forPieces(Level level, double minX, double minZ, double maxX, double maxZ, Consumer<OffGridPiece> out) {
        int cx0 = (int) Math.floor(minX) >> 4, cx1 = (int) Math.floor(maxX) >> 4;
        int cz0 = (int) Math.floor(minZ) >> 4, cz1 = (int) Math.floor(maxZ) >> 4;
        for (int cx = cx0; cx <= cx1; cx++) {
            for (int cz = cz0; cz <= cz1; cz++) {
                if (!indexedAt(level, cx, cz)) continue;
                OffGridChunkData d = data(level, cx, cz);
                if (d != null) d.pieces().forEach(out);
            }
        }
    }

    // ---- geometry ----

    /** a carpet that can go off-grid */
    public static boolean isCarpet(ItemStack stack) {
        return stack.getItem() instanceof BlockItem bi && bi.getBlock() instanceof CarpetBlock;
    }

    /** an item that can be placed off-grid (only carpets so far; furniture later). The off-grid keys and hints only
     *  exist while you hold one. */
    public static boolean canGoOffGrid(ItemStack stack) {
        return isCarpet(stack);
    }

    /** to the 1-pixel grid */
    public static double snap(double v) {
        return Math.round(v * 16.0) / 16.0;
    }

    /** the square's two axes in (x, z) for this yaw: u = local x, v = local z (same as a Y rotation by yaw) */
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

    /** the carpet's turned square overlaps a grid-aligned rectangle (centre, half sizes) */
    static boolean overlapRect(double ax, double az, double ayaw, double bx, double bz, double bhx, double bhz) {
        double[] a = axes(ayaw);
        double dx = bx - ax, dz = bz - az;
        if (Math.abs(dx) >= bhx + HALF * (Math.abs(a[0]) + Math.abs(a[2]))) return false;
        if (Math.abs(dz) >= bhz + HALF * (Math.abs(a[1]) + Math.abs(a[3]))) return false;
        if (Math.abs(dx * a[0] + dz * a[1]) >= HALF + bhx * Math.abs(a[0]) + bhz * Math.abs(a[1])) return false;
        if (Math.abs(dx * a[2] + dz * a[3]) >= HALF + bhx * Math.abs(a[2]) + bhz * Math.abs(a[3])) return false;
        return true;
    }

    /**
     * Distance along a ray to a piece's turned box, or -1 if it misses (for clicking pieces). The ray is moved into
     * the piece's own axes, then a plain box test.
     */
    public static double rayHit(OffGridPiece p, Vec3 from, Vec3 dir) {
        double[] a = axes(p.yaw());
        double ox = from.x - p.x(), oz = from.z - p.z();
        double[] o = {ox * a[0] + oz * a[1], from.y - p.y(), ox * a[2] + oz * a[3]};
        double[] d = {dir.x * a[0] + dir.z * a[1], dir.y, dir.x * a[2] + dir.z * a[3]};
        double[] lo = {-HALF, 0, -HALF}, hi = {HALF, HEIGHT, HALF};
        double t0 = 0, t1 = Double.MAX_VALUE;
        for (int i = 0; i < 3; i++) {
            if (Math.abs(d[i]) < 1e-12) {
                if (o[i] < lo[i] || o[i] > hi[i]) return -1;
                continue;
            }
            double ta = (lo[i] - o[i]) / d[i], tb = (hi[i] - o[i]) / d[i];
            t0 = Math.max(t0, Math.min(ta, tb));
            t1 = Math.min(t1, Math.max(ta, tb));
            if (t0 > t1) return -1;
        }
        return t0;
    }

    /** the nearest piece along a ray within maxDist, or null */
    public static @Nullable OffGridPiece pick(Level level, Vec3 from, Vec3 dir, double maxDist) {
        Vec3 to = from.add(dir.scale(maxDist));
        double[] best = {maxDist};
        OffGridPiece[] hit = {null};
        forPieces(level, Math.min(from.x, to.x) - 1, Math.min(from.z, to.z) - 1, Math.max(from.x, to.x) + 1, Math.max(from.z, to.z) + 1, p -> {
            double t = rayHit(p, from, dir);
            if (t >= 0 && t < best[0]) {
                best[0] = t;
                hit[0] = p;
            }
        });
        return hit[0];
    }

    // ---- placement rules (shared by preview and server) ----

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
    public static @Nullable String check(Level level, double x, double y, double z, float yaw) {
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
        String[] why = {null};
        forPieces(level, x - 1.5, z - 1.5, x + 1.5, z + 1.5, p -> {
            if (why[0] == null && Math.abs(p.y() - y) < 0.01 && overlap(x, z, yaw, HALF, p.x(), p.z(), p.yaw(), HALF)) {
                why[0] = "overlaps another carpet";
            }
        });
        return why[0];
    }

    // ---- changing pieces (server) ----

    private static void set(LevelChunk chunk, OffGridChunkData d) {
        chunk.setData(DATA.get(), d);
        chunk.markUnsaved();
        index(chunk.getLevel(), chunk.getPos(), !d.isEmpty());
        if (chunk.getLevel() instanceof ServerLevel sl) {
            net.neoforged.neoforge.network.PacketDistributor.sendToPlayersTrackingChunk(sl, chunk.getPos(),
                new OffGridSyncPayload(chunk.getPos().x(), chunk.getPos().z(), d.pieces()));
        }
    }

    /** client: sync messages for chunks not loaded yet (applied on chunk load) */
    private static final Map<Long, OffGridChunkData> PENDING = new java.util.HashMap<>();

    /** client: a chunk's pieces arrived */
    static void receive(Level level, int cx, int cz, OffGridChunkData after) {
        LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
        if (chunk == null) {
            synchronized (PENDING) {
                if (PENDING.size() > 4096) PENDING.clear(); // stale leftovers from chunks that never came
                PENDING.put(ChunkPos.pack(cx, cz), after);
            }
            return;
        }
        OffGridChunkData before = chunk.getExistingDataOrNull(DATA.get());
        chunk.setData(DATA.get(), after);
        index(level, chunk.getPos(), !after.isEmpty());
        ClientHook hook = clientHook;
        if (hook != null) hook.changed(chunk, before, after);
    }

    /** add a piece to the chunk holding its centre (server) */
    public static void add(ServerLevel level, OffGridPiece p) {
        LevelChunk chunk = level.getChunkAt(p.cell());
        set(chunk, chunk.getData(DATA.get()).with(p));
    }

    /** remove a piece: break particles + sound like the block, drop it unless told not to (server) */
    static void remove(ServerLevel level, OffGridPiece p, boolean drop) {
        LevelChunk chunk = level.getChunkAt(p.cell());
        OffGridChunkData d = chunk.getData(DATA.get());
        if (!d.pieces().contains(p)) return;
        set(chunk, d.without(p));
        level.levelEvent(LevelEvent.PARTICLES_AND_SOUND_DESTROY_BLOCK, p.cell(), Block.getId(p.state()));
        if (drop) Block.popResource(level, p.cell(), new ItemStack(p.state().getBlock().asItem()));
    }

    /** once a second: pieces whose support was removed pop off and drop */
    private static void checkSupport(ServerLevel level) {
        long[] chunks = indexed(level);
        if (chunks == null) return;
        for (long key : chunks) {
            OffGridChunkData d = data(level, ChunkPos.getX(key), ChunkPos.getZ(key));
            if (d == null) continue;
            for (OffGridPiece p : d.pieces()) {
                if (!supported(level, p.x(), p.y(), p.z(), p.yaw())) remove(level, p, true);
            }
        }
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
        String why = check(level, x, y, z, yaw);
        if (why != null) {
            player.sendOverlayMessage(net.minecraft.network.chat.Component.literal("Can't place: " + why));
            return;
        }
        BlockState state = ((BlockItem) stack.getItem()).getBlock().defaultBlockState();
        add(level, new OffGridPiece(state, x, y, z, yaw));
        SoundType sound = state.getSoundType();
        level.playSound(null, x, y, z, sound.getPlaceSound(), SoundSource.BLOCKS, (sound.getVolume() + 1f) / 2f, sound.getPitch() * 0.8f);
        if (!player.getAbilities().instabuild) stack.shrink(1);
        // the client already swung its own arm; show it to everyone else
        player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
    }

    /** server: the player punched the piece at this spot */
    static void breakAt(ServerPlayer player, OffGridBreakPayload p) {
        if (!player.isAlive() || player.isSpectator() || !player.mayBuild()) return;
        double range = player.blockInteractionRange() + 1.0;
        if (player.getEyePosition().distanceToSqr(p.x(), p.y(), p.z()) > range * range) return;
        ServerLevel level = player.level();
        OffGridChunkData d = data(level, (int) Math.floor(p.x()) >> 4, (int) Math.floor(p.z()) >> 4);
        if (d == null) return;
        for (OffGridPiece piece : d.pieces()) {
            if (piece.at(p.x(), p.y(), p.z())) {
                remove(level, piece, !player.getAbilities().instabuild);
                return;
            }
        }
    }

    // ---- collision and footsteps: walk on them like a vanilla carpet ----

    /**
     * Vanilla's rule: a carpet holds you up as soon as any part of your hitbox is over it. For each off-grid piece in
     * the area being checked, one quick overlap test between the area (grid-aligned) and the carpet's real turned
     * square; if they overlap, one 1-pixel box (the area over the carpet's box), else nothing. Called for every
     * entity's movement (Entity collide / collectAllColliders), added to the entity colliders.
     */
    public static List<VoxelShape> withCarpets(List<VoxelShape> base, @Nullable Entity source, Level level, AABB area) {
        if (source instanceof OffGridCarpet || area.getSize() < 1e-7) return base;
        List<VoxelShape>[] out = new List[] {null};
        double cx = (area.minX + area.maxX) / 2, cz = (area.minZ + area.maxZ) / 2;
        double hx = (area.maxX - area.minX) / 2, hz = (area.maxZ - area.minZ) / 2;
        forPieces(level, area.minX - 1, area.minZ - 1, area.maxX + 1, area.maxZ + 1, p -> {
            if (p.y() + HEIGHT < area.minY - 1e-7 || p.y() > area.maxY + 1e-7) return;
            if (!overlapRect(p.x(), p.z(), p.yaw(), cx, cz, hx, hz)) return;
            AABB box = p.box();
            double x0 = Math.max(box.minX, area.minX), x1 = Math.min(box.maxX, area.maxX);
            double z0 = Math.max(box.minZ, area.minZ), z1 = Math.min(box.maxZ, area.maxZ);
            if (x1 - x0 < 1e-7 || z1 - z0 < 1e-7) return;
            if (out[0] == null) out[0] = new ArrayList<>(base);
            out[0].add(Shapes.box(x0, p.y(), z0, x1, p.y() + HEIGHT, z1));
        });
        return out[0] == null ? base : out[0];
    }

    /** the off-grid carpet this entity is standing on or in (any part of its hitbox over it, feet within its pixel), or null */
    public static @Nullable BlockState carpetUnder(Entity e) {
        if (e instanceof OffGridCarpet) return null;
        AABB b = e.getBoundingBox();
        double feet = e.getY();
        double cx = (b.minX + b.maxX) / 2, cz = (b.minZ + b.maxZ) / 2, hx = (b.maxX - b.minX) / 2, hz = (b.maxZ - b.minZ) / 2;
        BlockState[] hit = {null};
        forPieces(e.level(), b.minX - 1, b.minZ - 1, b.maxX + 1, b.maxZ + 1, p -> {
            if (hit[0] == null && feet > p.y() - 0.01 && feet < p.y() + HEIGHT + 0.02 && overlapRect(p.x(), p.z(), p.yaw(), cx, cz, hx, hz)) hit[0] = p.state();
        });
        return hit[0];
    }
}
