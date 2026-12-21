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
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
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
    /** a bed: 1 block wide (local x), 2 long (local z, head towards +z), 9 pixels tall */
    static final double BED_HALF_LEN = 1.0, BED_HEIGHT = 9.0 / 16.0;

    /** a fence post: 4 pixels square, a block tall (collision 1.5 blocks like vanilla) */
    static final double POST_HALF = 2.0 / 16.0, FENCE_COLLISION = 1.5;
    /** off-grid fence posts link to each other from 1 block (vanilla spacing) to 1.5 (a 45 degree step is 1.41) */
    public static final double LINK_MIN = 1.0, LINK_MAX = 1.5;
    /** two rails from one post must be at least this far apart in angle (no zigzags / doubled rails) */
    static final double LINK_MIN_ANGLE = Math.toRadians(45.0);
    /** a rail is 2 pixels thick (collision) */
    static final double RAIL_HALF = 1.0 / 16.0;

    /** footprint and height of a piece: {half width (local x), half length (local z), height} */
    public static double[] dims(BlockState state) {
        if (state.getBlock() instanceof BedBlock) return new double[] {HALF, BED_HALF_LEN, BED_HEIGHT};
        if (isFence(state)) return new double[] {POST_HALF, POST_HALF, 1.0};
        return new double[] {HALF, HALF, HEIGHT};
    }

    /** how tall a piece is for walking into it: fences are 1.5 blocks like vanilla, the rest their model height */
    public static double collisionHeight(BlockState state) {
        return isFence(state) ? FENCE_COLLISION : dims(state)[2];
    }

    public static boolean isFence(BlockState state) {
        return state.getBlock() instanceof FenceBlock;
    }

    /** two fences that join like vanilla: same "family" (wooden with wooden, nether brick with nether brick) */
    static boolean sameFence(BlockState a, BlockState b) {
        return isFence(a) && isFence(b) && a.is(BlockTags.WOODEN_FENCES) == b.is(BlockTags.WOODEN_FENCES);
    }

    /**
     * The posts this post links to, picked from its side: same fence family, same height, 1 to 1.5 blocks away,
     * nearest first, skipping any that would come within 45 degrees of a rail already picked; at most 4.
     */
    private static List<OffGridPiece> pick(Level level, OffGridPiece p) {
        List<OffGridPiece> cand = new ArrayList<>();
        forPieces(level, p.x() - LINK_MAX - 0.1, p.z() - LINK_MAX - 0.1, p.x() + LINK_MAX + 0.1, p.z() + LINK_MAX + 0.1, q -> {
            if (q == p || !sameFence(p.state(), q.state()) || Math.abs(q.y() - p.y()) > EPS) return;
            double d = Math.hypot(q.x() - p.x(), q.z() - p.z());
            if (d >= LINK_MIN - EPS && d <= LINK_MAX + EPS) cand.add(q);
        });
        cand.sort(java.util.Comparator.comparingDouble((OffGridPiece q) -> Math.hypot(q.x() - p.x(), q.z() - p.z()))
                .thenComparingDouble(OffGridPiece::x).thenComparingDouble(OffGridPiece::z));
        List<OffGridPiece> out = new ArrayList<>();
        List<Double> angles = new ArrayList<>();
        for (OffGridPiece q : cand) {
            double a = Math.atan2(q.z() - p.z(), q.x() - p.x());
            boolean ok = true;
            for (double b : angles) {
                double diff = Math.abs(Math.IEEEremainder(a - b, Math.PI * 2));
                if (diff < LINK_MIN_ANGLE - 1e-6) { ok = false; break; }
            }
            if (!ok) continue;
            out.add(q);
            angles.add(a);
            if (out.size() == 4) break;
        }
        return out;
    }

    /** the posts this fence post is joined to: both posts must pick each other, so both ends always agree */
    public static List<OffGridPiece> links(Level level, OffGridPiece p) {
        if (!isFence(p.state())) return List.of();
        List<OffGridPiece> out = new ArrayList<>();
        for (OffGridPiece q : pick(level, p)) {
            if (pick(level, q).contains(p)) out.add(q);
        }
        return out;
    }

    public static boolean isBed(BlockState state) {
        return state.getBlock() instanceof BedBlock;
    }

    /** one block model a piece is drawn from, at a local offset from the piece's centre (u = width, v = length) */
    public record Part(BlockState state, double u, double v) {}

    /** the block models a piece is drawn from: a bed is its foot and head halves (head towards +v) */
    public static List<Part> parts(BlockState state) {
        if (isFence(state)) return List.of(new Part(state.getBlock().defaultBlockState(), 0, 0));
        if (state.getBlock() instanceof BedBlock) {
            BlockState base = state.setValue(BedBlock.FACING, Direction.SOUTH).setValue(BedBlock.OCCUPIED, false);
            return List.of(new Part(base.setValue(BedBlock.PART, net.minecraft.world.level.block.state.properties.BedPart.FOOT), 0, -0.5),
                    new Part(base.setValue(BedBlock.PART, net.minecraft.world.level.block.state.properties.BedPart.HEAD), 0, 0.5));
        }
        return List.of(new Part(state, 0, 0));
    }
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
                .playToServer(OffGridUsePayload.TYPE, OffGridUsePayload.STREAM_CODEC,
                    (p, ctx) -> OffGridBeds.use((ServerPlayer) ctx.player(), p))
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

    /** a bed that can go off-grid */
    public static boolean isBedItem(ItemStack stack) {
        return stack.getItem() instanceof BlockItem bi && bi.getBlock() instanceof BedBlock;
    }

    /** an item that can be placed off-grid (carpets and beds so far). The off-grid keys and hints only exist while
     *  you hold one. */
    public static boolean canGoOffGrid(ItemStack stack) {
        return isCarpet(stack) || isBedItem(stack) || isFenceItem(stack);
    }

    /** a fence that can go off-grid (post to post at any angle) */
    public static boolean isFenceItem(ItemStack stack) {
        return stack.getItem() instanceof BlockItem bi && bi.getBlock() instanceof FenceBlock;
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

    /** two turned rectangles (centres, yaws, half sizes along their own u / v) overlap by more than touching
     *  (separating axis test) */
    static boolean overlap(double ax, double az, double ayaw, double ahu, double ahv,
                           double bx, double bz, double byaw, double bhu, double bhv) {
        double[] a = axes(ayaw), b = axes(byaw);
        double dx = bx - ax, dz = bz - az;
        double[][] tests = {{a[0], a[1]}, {a[2], a[3]}, {b[0], b[1]}, {b[2], b[3]}};
        for (double[] t : tests) {
            double ra = ahu * Math.abs(t[0] * a[0] + t[1] * a[1]) + ahv * Math.abs(t[0] * a[2] + t[1] * a[3]);
            double rb = bhu * Math.abs(t[0] * b[0] + t[1] * b[1]) + bhv * Math.abs(t[0] * b[2] + t[1] * b[3]);
            if (Math.abs(t[0] * dx + t[1] * dz) >= ra + rb - EPS) return false;
        }
        return true;
    }

    /** a piece's turned rectangle overlaps a grid-aligned rectangle (centre, half sizes) */
    static boolean overlapRect(OffGridPiece p, double bx, double bz, double bhx, double bhz) {
        double[] d = dims(p.state());
        return overlap(p.x(), p.z(), p.yaw(), d[0], d[1], bx, bz, 0, bhx, bhz);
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
        double[] dm = dims(p.state());
        double[] lo = {-dm[0], 0, -dm[1]}, hi = {dm[0], dm[2], dm[1]};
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
        forPieces(level, Math.min(from.x, to.x) - 2, Math.min(from.z, to.z) - 2, Math.max(from.x, to.x) + 2, Math.max(from.z, to.z) + 2, p -> {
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

    /** an off-grid carpet whose top is at this height covers (x, z): furniture can stand on rugs */
    private static boolean carpetTopAt(Level level, double x, double y, double z) {
        boolean[] hit = {false};
        forPieces(level, x - 1.5, z - 1.5, x + 1.5, z + 1.5, p -> {
            if (hit[0] || isBed(p.state()) || Math.abs(p.y() + HEIGHT - y) > EPS) return;
            double[] a = axes(p.yaw());
            double dx = x - p.x(), dz = z - p.z();
            if (Math.abs(dx * a[0] + dz * a[1]) <= HALF + EPS && Math.abs(dx * a[2] + dz * a[3]) <= HALF + EPS) hit[0] = true;
        });
        return hit[0];
    }

    private static boolean onSurface(Level level, double x, double y, double z, boolean rugs) {
        return Math.abs(floorAt(level, x, y, z) - y) < EPS || (rugs && carpetTopAt(level, x, y, z));
    }

    /**
     * Lies on something: the centre and at least 2 of 4 points near the corners are on a surface at this height.
     * Beds also stand on off-grid carpets (rugs).
     */
    static boolean supported(Level level, double x, double y, double z, float yaw, BlockState state) {
        boolean rugs = isBed(state);
        double[] d = dims(state);
        if (!onSurface(level, x, y, z, rugs)) return false;
        double[] a = axes(yaw);
        double ku = d[0] - 0.15, kv = d[1] - 0.15;
        int ok = 0;
        for (int i = -1; i <= 1; i += 2) for (int j = -1; j <= 1; j += 2) {
            double px = x + i * ku * a[0] + j * kv * a[2], pz = z + i * ku * a[1] + j * kv * a[3];
            if (onSurface(level, px, y, pz, rugs)) ok++;
        }
        return ok >= 2;
    }

    /** null if this piece can go here, else a short reason (shown by the preview) */
    public static @Nullable String check(Level level, double x, double y, double z, float yaw, BlockState piece) {
        if (!supported(level, x, y, z, yaw, piece)) return "nothing under it";
        double[] d = dims(piece);
        double reach = Math.sqrt(d[0] * d[0] + d[1] * d[1]) + EPS;
        double top = y + d[2];
        // blocks it would sit inside: any solid shape reaching into its height, or a grid carpet
        int y0 = (int) Math.floor(y + 1e-4), y1 = (int) Math.floor(top - 1e-4);
        for (int by = y0; by <= y1; by++) {
            for (int bx = (int) Math.floor(x - reach); bx <= (int) Math.floor(x + reach); bx++) {
                for (int bz = (int) Math.floor(z - reach); bz <= (int) Math.floor(z + reach); bz++) {
                    if (!overlap(x, z, yaw, d[0], d[1], bx + 0.5, bz + 0.5, 0, 0.5, 0.5)) continue;
                    BlockPos pos = new BlockPos(bx, by, bz);
                    BlockState state = level.getBlockState(pos);
                    if (by == y0 && state.getBlock() instanceof CarpetBlock) return "a carpet is there";
                    VoxelShape shape = state.getCollisionShape(level, pos, CollisionContext.empty());
                    if (shape.isEmpty()) continue;
                    double lo = by + shape.min(Direction.Axis.Y), hi = by + shape.max(Direction.Axis.Y);
                    if (hi > y + EPS && lo < top - EPS) return "something is in the way";
                }
            }
        }
        // other off-grid pieces whose height range meets this one's
        String[] why = {null};
        if (isFence(piece)) {
            forPieces(level, x - LINK_MIN, z - LINK_MIN, x + LINK_MIN, z + LINK_MIN, p -> {
                if (why[0] == null && isFence(p.state()) && Math.abs(p.y() - y) < 1.0
                        && Math.hypot(p.x() - x, p.z() - z) < LINK_MIN - EPS) why[0] = "too close to another post (1 block)";
            });
            if (why[0] != null) return why[0];
        }
        double search = reach + 1.5;
        forPieces(level, x - search, z - search, x + search, z + search, p -> {
            if (why[0] != null) return;
            double[] pd = dims(p.state());
            if (p.y() + pd[2] <= y + EPS || p.y() >= top - EPS) return;
            if (overlap(x, z, yaw, d[0], d[1], p.x(), p.z(), p.yaw(), pd[0], pd[1])) {
                why[0] = isBed(p.state()) ? "overlaps a bed" : isFence(p.state()) ? "overlaps a post" : "overlaps a carpet";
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
                if (isFence(p.state())) continue; // like vanilla fences: they stay up when the block under them goes
                if (!supported(level, p.x(), p.y(), p.z(), p.yaw(), p.state())) remove(level, p, true);
            }
        }
    }

    /** server: the player asked to place the carpet in their main hand here */
    static void place(ServerPlayer player, OffGridPlacePayload p) {
        ItemStack stack = player.getMainHandItem();
        if (!canGoOffGrid(stack) || !player.isAlive() || player.isSpectator()) return;
        // no re-snapping here: a carpet lined up with a turned neighbour sits on that neighbour's pixel grid
        double x = p.x(), z = p.z(), y = p.y();
        if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z) || !Float.isFinite(p.yaw())) return;
        float yaw = ((p.yaw() % 360f) + 360f) % 360f;
        double range = player.blockInteractionRange() + 1.0;
        if (player.getEyePosition().distanceToSqr(x, y, z) > range * range) return;
        ServerLevel level = player.level();
        BlockState state = ((BlockItem) stack.getItem()).getBlock().defaultBlockState();
        String why = check(level, x, y, z, yaw, state);
        if (why != null) {
            player.sendOverlayMessage(net.minecraft.network.chat.Component.literal("Can't place: " + why));
            return;
        }
        add(level, new OffGridPiece(state, x, y, z, yaw));
        BlockSoundSet sound = state.getSounds(level);
        sound.placeSound().ifPresent(place -> level.playSound(null, x, y, z, place.value(), SoundSource.BLOCKS, (sound.volume() + 1f) / 2f, sound.pitch() * 0.8f));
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
        forPieces(level, area.minX - 2, area.minZ - 2, area.maxX + 2, area.maxZ + 2, p -> {
            double h = collisionHeight(p.state());
            if (p.y() + h < area.minY - 1e-7 || p.y() > area.maxY + 1e-7) return;
            if (isFence(p.state())) {
                // rails: a row of small boxes along each rail (only the ones touching the area), owned by one end
                for (OffGridPiece q : links(level, p)) {
                    if (q.x() < p.x() || (q.x() == p.x() && q.z() < p.z())) continue;
                    double dx = q.x() - p.x(), dz = q.z() - p.z(), len = Math.hypot(dx, dz);
                    int n = (int) Math.ceil(len * 16.0);
                    for (int i = 0; i <= n; i++) {
                        double t = (double) i / n, rx = p.x() + dx * t, rz = p.z() + dz * t;
                        double x0 = Math.max(rx - RAIL_HALF, area.minX), x1 = Math.min(rx + RAIL_HALF, area.maxX);
                        double z0 = Math.max(rz - RAIL_HALF, area.minZ), z1 = Math.min(rz + RAIL_HALF, area.maxZ);
                        if (x1 - x0 < 1e-7 || z1 - z0 < 1e-7) continue;
                        if (out[0] == null) out[0] = new ArrayList<>(base);
                        out[0].add(Shapes.box(x0, p.y(), z0, x1, p.y() + h, z1));
                    }
                }
            }
            if (!overlapRect(p, cx, cz, hx, hz)) return;
            if (!isFence(p.state()) && h > SOLID_SIDES) {
                // pieces you can walk into (beds): the real turned shape as 1-pixel slices, so its sides block you.
                // One box over the whole bounding box would cover the empty corners too, already overlap you there,
                // and vanilla ignores boxes you're already inside (offgrid-bed-sides-1).
                List<VoxelShape> slices = turnedSlices(p, h, area);
                if (!slices.isEmpty()) {
                    if (out[0] == null) out[0] = new ArrayList<>(base);
                    out[0].addAll(slices);
                }
                return;
            }
            AABB box = p.box();
            double x0 = Math.max(box.minX, area.minX), x1 = Math.min(box.maxX, area.maxX);
            double z0 = Math.max(box.minZ, area.minZ), z1 = Math.min(box.maxZ, area.maxZ);
            if (x1 - x0 < 1e-7 || z1 - z0 < 1e-7) return;
            if (out[0] == null) out[0] = new ArrayList<>(base);
            out[0].add(Shapes.box(x0, p.y(), z0, x1, p.y() + h, z1));
        });
        return out[0] == null ? base : out[0];
    }

    /** pieces taller than this get real turned sides (slices); thinner ones (carpets) one box under your feet */
    static final double SOLID_SIDES = 2.0 / 16.0;

    /**
     * The turned footprint of a piece as 1-pixel-wide slices along x, each one box covering the footprint's z range
     * over that slice, only inside the area being checked. Exact to a pixel at any angle.
     */
    static List<VoxelShape> turnedSlices(OffGridPiece p, double h, AABB area) {
        double[] d = dims(p.state());
        double[] a = axes(p.yaw());
        double[] cxs = new double[4], czs = new double[4];
        int i = 0;
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                double lx = sx * d[0], lz = sz * d[1];
                cxs[i] = p.x() + lx * a[0] + lz * a[2];
                czs[i] = p.z() + lx * a[1] + lz * a[3];
                i++;
            }
        }
        // corners in order around the rectangle: (-,-) (-,+) (+,+) (+,-)
        double[] px = {cxs[0], cxs[1], cxs[3], cxs[2]}, pz = {czs[0], czs[1], czs[3], czs[2]};
        double minX = Math.min(Math.min(px[0], px[1]), Math.min(px[2], px[3]));
        double maxX = Math.max(Math.max(px[0], px[1]), Math.max(px[2], px[3]));
        double x0 = Math.max(minX, area.minX), x1 = Math.min(maxX, area.maxX);
        List<VoxelShape> out = new ArrayList<>();
        if (x1 - x0 < 1e-7) return out;
        double step = 1.0 / 16.0;
        double start = Math.floor(x0 / step) * step;
        for (double sx0 = start; sx0 < x1 - 1e-9; sx0 += step) {
            double sa = Math.max(sx0, x0), sb = Math.min(sx0 + step, x1);
            if (sb - sa < 1e-7) continue;
            double zLo = Double.POSITIVE_INFINITY, zHi = Double.NEGATIVE_INFINITY;
            for (int k = 0; k < 4; k++) {
                double ax = px[k], az = pz[k], bx = px[(k + 1) & 3], bz = pz[(k + 1) & 3];
                if (ax >= sa && ax <= sb) { zLo = Math.min(zLo, az); zHi = Math.max(zHi, az); }
                for (double cut : new double[] {sa, sb}) {
                    if ((ax - cut) * (bx - cut) <= 0 && Math.abs(bx - ax) > 1e-12) {
                        double z = az + (bz - az) * (cut - ax) / (bx - ax);
                        zLo = Math.min(zLo, z);
                        zHi = Math.max(zHi, z);
                    }
                }
            }
            double z0 = Math.max(zLo, area.minZ), z1 = Math.min(zHi, area.maxZ);
            if (z1 - z0 < 1e-7) continue;
            out.add(Shapes.box(sa, p.y(), z0, sb, p.y() + h, z1));
        }
        return out;
    }

    /** the off-grid carpet this entity is standing on or in (any part of its hitbox over it, feet within its pixel), or null */
    public static @Nullable BlockState carpetUnder(Entity e) {
        if (e instanceof OffGridCarpet) return null;
        AABB b = e.getBoundingBox();
        double feet = e.getY();
        double cx = (b.minX + b.maxX) / 2, cz = (b.minZ + b.maxZ) / 2, hx = (b.maxX - b.minX) / 2, hz = (b.maxZ - b.minZ) / 2;
        BlockState[] hit = {null};
        forPieces(e.level(), b.minX - 2, b.minZ - 2, b.maxX + 2, b.maxZ + 2, p -> {
            double h = collisionHeight(p.state());
            if (hit[0] != null || feet <= p.y() + h - HEIGHT - 0.01 || feet >= p.y() + h + 0.02) return;
            if (overlapRect(p, cx, cz, hx, hz)) {
                hit[0] = p.state();
                return;
            }
            // standing on a fence's rails: the rail is a thin rectangle from post to post
            if (isFence(p.state())) {
                for (OffGridPiece q : links(e.level(), p)) {
                    double dx = q.x() - p.x(), dz = q.z() - p.z(), len = Math.hypot(dx, dz);
                    float yaw = (float) Math.toDegrees(Math.atan2(dx, dz));
                    if (overlap((p.x() + q.x()) / 2, (p.z() + q.z()) / 2, yaw, RAIL_HALF, len / 2, cx, cz, 0, hx, hz)) {
                        hit[0] = p.state();
                        return;
                    }
                }
            }
        });
        return hit[0];
    }
}
