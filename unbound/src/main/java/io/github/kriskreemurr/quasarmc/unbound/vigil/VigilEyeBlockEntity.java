package io.github.kriskreemurr.quasarmc.unbound.vigil;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The Vigil Eye's brain (gate slice 1, 2026-12-20).
 *
 * <p>Frame rule (user, 2026-12-20: free materials): below the eye there must be a 3 wide, 5 tall opening of air
 * (one lintel row between the eye and the opening), and each pillar column next to the opening must hold at
 * least 4 Waking Vein Bricks. Everything else is decoration. When the frame is complete the gate wakes up and
 * snapshots its build: every non-natural block connected to the eye inside a 9x9x8 box around it, plus the air
 * of the opening. From then on those blocks can't be harvested (broken ones dissolve and grow back after 1.5–3 s)
 * and anything put in the opening is pushed out. Creative players can still edit; their changes update the
 * snapshot.</p>
 *
 * <p>The eye glares at whoever breaks part of the gate for 10 s. Revives, heat, offerings come in later slices.</p>
 */
public class VigilEyeBlockEntity extends BlockEntity {
    public static final int ANGER_TICKS = 200;
    private static final int HEAL_DELAY = 40;

    // synced
    private boolean active;
    private int angryAtId = -1;
    private long angryUntil;
    private long reviveUntil;

    // server only
    private final Map<BlockPos, BlockState> snapshot = new HashMap<>();
    private final Set<BlockPos> opening = new HashSet<>();
    private final Map<BlockPos, Long> pending = new HashMap<>();

    // client-side animation (owned by the renderer)
    public final VigilEyeAnim anim = new VigilEyeAnim();

    public VigilEyeBlockEntity(BlockPos pos, BlockState state) {
        super(VigilBlocks.EYE_TYPE.get(), pos, state);
    }

    public boolean isActive() { return active; }
    public int angryAtId() { return angryAtId; }
    public boolean isAngry(long gameTime) { return angryAtId >= 0 && gameTime < angryUntil; }
    public boolean isReviving(long gameTime) { return gameTime < reviveUntil; }
    public Direction facing() { return getBlockState().getValue(HorizontalDirectionalBlock.FACING); }

    // ---------------------------------------------------------------- geometry

    /** sideways axis of the gate (the eye's right when facing out) */
    private Direction side() { return facing().getClockWise(); }

    private BlockPos rel(int along, int up, int out) {
        return worldPosition.relative(side(), along).above(up).relative(facing(), out);
    }

    /** opening cells: 3 wide, rows 2..6 below the eye */
    private List<BlockPos> openingCells() {
        List<BlockPos> l = new ArrayList<>(15);
        for (int a = -1; a <= 1; a++) for (int d = 2; d <= 6; d++) l.add(rel(a, -d, 0));
        return l;
    }

    private BlockState stateFor(BlockPos p) {
        BlockState s = active ? snapshot.get(p) : null;
        return s != null ? s : level.getBlockState(p);
    }

    boolean frameComplete() {
        for (BlockPos p : openingCells()) {
            if (!(active && opening.contains(p)) && !level.getBlockState(p).isAir()) return false;
        }
        Block vein = VigilBlocks.WAKING_VEIN.get();
        for (int s = -2; s <= 2; s += 4) {
            int n = 0;
            for (int d = 2; d <= 6; d++) if (stateFor(rel(s, -d, 0)).is(vein)) n++;
            if (n < 4) return false;
        }
        return true;
    }

    private static boolean natural(BlockState s) {
        return s.is(BlockTags.DIRT) || s.is(BlockTags.SAND) || s.is(BlockTags.LEAVES) || s.is(BlockTags.LOGS)
                || s.is(BlockTags.FLOWERS) || s.is(BlockTags.REPLACEABLE) || s.is(BlockTags.BASE_STONE_OVERWORLD)
                || s.is(BlockTags.BASE_STONE_NETHER) || s.is(BlockTags.SNOW) || s.is(Blocks.GRAVEL)
                || s.is(Blocks.CLAY) || s.getBlock() instanceof net.minecraft.world.level.block.LiquidBlock;
    }

    private boolean inBox(BlockPos p) {
        BlockPos d = p.subtract(worldPosition);
        int along = d.getX() * side().getStepX() + d.getZ() * side().getStepZ();
        int out = d.getX() * facing().getStepX() + d.getZ() * facing().getStepZ();
        return Math.abs(along) <= 4 && d.getY() >= -7 && d.getY() <= 1 && out >= -2 && out <= 5;
    }

    private void takeSnapshot() {
        snapshot.clear();
        opening.clear();
        pending.clear();
        opening.addAll(openingCells());
        ArrayDeque<BlockPos> todo = new ArrayDeque<>();
        todo.add(worldPosition);
        Set<BlockPos> seen = new HashSet<>(opening);
        seen.add(worldPosition);
        while (!todo.isEmpty()) {
            BlockPos p = todo.poll();
            if (!p.equals(worldPosition)) snapshot.put(p, level.getBlockState(p));
            for (Direction d : Direction.values()) {
                BlockPos n = p.relative(d);
                if (!seen.add(n) || !inBox(n)) continue;
                BlockState s = level.getBlockState(n);
                if (s.isAir() || natural(s)) continue;
                todo.add(n);
            }
        }
    }

    // ---------------------------------------------------------------- server tick

    public static void serverTick(Level level, BlockPos pos, BlockState state, VigilEyeBlockEntity be) {
        long t = level.getGameTime();
        if ((t + pos.hashCode()) % 20 == 0) {
            boolean complete = be.frameComplete();
            if (!be.active && complete) be.wake();
            else if (be.active && !complete) be.sleep();
        }
        if (be.active && (t + pos.hashCode()) % 5 == 0) be.heal(t);
        if (be.angryAtId >= 0 && t >= be.angryUntil) {
            be.angryAtId = -1;
            be.sync();
        }
    }

    private void wake() {
        active = true;
        takeSnapshot();
        VigilGates.add(this);
        level.playSound(null, worldPosition, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.0f, 0.6f);
        sync();
    }

    private void sleep() {
        active = false;
        snapshot.clear();
        opening.clear();
        pending.clear();
        VigilGates.remove(this);
        level.playSound(null, worldPosition, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 1.0f, 0.6f);
        sync();
    }

    private void heal(long t) {
        ServerLevel sl = (ServerLevel) level;
        for (BlockPos p : opening) {
            BlockState now = level.getBlockState(p);
            if (now.isAir()) { pending.remove(p); continue; }
            long since = pending.computeIfAbsent(p, k -> t);
            if (t - since >= HEAL_DELAY / 2) {
                level.destroyBlock(p, true);
                level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                puff(sl, p);
                pending.remove(p);
            }
        }
        for (Map.Entry<BlockPos, BlockState> e : snapshot.entrySet()) {
            BlockPos p = e.getKey();
            if (level.getBlockState(p) == e.getValue()) { pending.remove(p); continue; }
            long since = pending.computeIfAbsent(p, k -> t);
            if (t - since >= HEAL_DELAY + (p.hashCode() & 15)) {
                if (!level.getBlockState(p).isAir()) level.destroyBlock(p, true);
                level.setBlock(p, e.getValue(), Block.UPDATE_ALL);
                puff(sl, p);
                level.playSound(null, p, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.8f, 0.7f);
                pending.remove(p);
            }
        }
    }

    static void puff(ServerLevel sl, BlockPos p) {
        sl.sendParticles(ParticleTypes.SOUL, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 6, 0.3, 0.3, 0.3, 0.02);
    }

    // ---------------------------------------------------------------- revives

    /** the opening, as a box ghosts float into */
    net.minecraft.world.phys.AABB portalBox() {
        BlockPos a = rel(-1, -6, 0), b = rel(1, -2, 0);
        return new net.minecraft.world.phys.AABB(Math.min(a.getX(), b.getX()), a.getY(), Math.min(a.getZ(), b.getZ()),
                Math.max(a.getX(), b.getX()) + 1, b.getY() + 1, Math.max(a.getZ(), b.getZ()) + 1);
    }

    /** a ghost floated into the opening: it steps out alive, onto the ring in front */
    void revive(net.minecraft.server.level.ServerPlayer p) {
        io.github.kriskreemurr.quasarmc.unbound.ghost.Ghosts.revive(p);
        BlockPos foot = rel(0, -6, 0);
        Direction f = facing();
        p.connection.teleport(foot.getX() + 0.5, foot.getY(), foot.getZ() + 0.5, f.toYRot(), 0f);
        p.setDeltaMovement(f.getStepX() * 0.5, 0.32, f.getStepZ() * 0.5);
        p.needsSync = true;
        p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOWNESS, 40, 1, false, false));
        reviveUntil = level.getGameTime() + 50;
        ServerLevel sl = (ServerLevel) level;
        BlockPos mid = rel(0, -4, 0);
        sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, mid.getX() + 0.5, mid.getY() + 0.5, mid.getZ() + 0.5, 60, 0.9, 1.6, 0.2, 0.05);
        sl.sendParticles(ParticleTypes.SOUL, foot.getX() + 0.5 + f.getStepX() * 2, foot.getY() + 0.3, foot.getZ() + 0.5 + f.getStepZ() * 2, 20, 0.6, 0.2, 0.6, 0.02);
        level.playSound(null, worldPosition, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 1.4f, 0.6f);
        level.playSound(null, foot, SoundEvents.RESPAWN_ANCHOR_SET_SPAWN, SoundSource.PLAYERS, 1.0f, 0.8f);
        sync();
    }

    // ---------------------------------------------------------------- protection hooks (VigilGates)

    boolean guards(BlockPos p) { return active && (snapshot.containsKey(p) || p.equals(worldPosition)); }

    /** a survival player broke part of the gate: it dissolves (no drops) and grows back; the eye glares */
    void onBroken(BlockPos p, Player player) {
        ServerLevel sl = (ServerLevel) level;
        if (!p.equals(worldPosition)) {
            level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            puff(sl, p);
            level.playSound(null, p, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1.0f, 0.6f);
        }
        angerAt(player);
    }

    /** a creative player edited the gate: forget that block so it isn't healed back */
    void onCreativeEdit(BlockPos p) {
        snapshot.remove(p);
        pending.remove(p);
        setChanged();
    }

    void angerAt(Player player) {
        angryAtId = player.getId();
        angryUntil = level.getGameTime() + ANGER_TICKS;
        sync();
    }

    // ---------------------------------------------------------------- lifecycle and sync

    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null && !level.isClientSide() && active) VigilGates.add(this);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        VigilGates.remove(this);
        if (anim.portalTexture != null) {
            try { anim.portalTexture.close(); } catch (Exception ignored) {}
            anim.portalTexture = null;
        }
    }

    private void sync() {
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    private static final Codec<List<Long>> LONGS = Codec.LONG.listOf();
    private static final Codec<List<BlockState>> STATES = BlockState.CODEC.listOf();

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putBoolean("Active", active);
        List<Long> pos = new ArrayList<>();
        List<BlockState> states = new ArrayList<>();
        for (Map.Entry<BlockPos, BlockState> e : snapshot.entrySet()) {
            pos.add(e.getKey().subtract(worldPosition).asLong());
            states.add(e.getValue());
        }
        out.store("SnapPos", LONGS, pos);
        out.store("SnapState", STATES, states);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        active = in.getBooleanOr("Active", false);
        angryAtId = in.getIntOr("AngryAt", -1);
        angryUntil = in.getLongOr("AngryUntil", 0L);
        reviveUntil = in.getLongOr("ReviveUntil", 0L);
        List<Long> pos = in.read("SnapPos", LONGS).orElse(null);
        List<BlockState> states = in.read("SnapState", STATES).orElse(null);
        if (pos != null && states != null && pos.size() == states.size()) {
            snapshot.clear();
            for (int i = 0; i < pos.size(); i++) snapshot.put(worldPosition.offset(BlockPos.of(pos.get(i))), states.get(i));
            opening.clear();
            if (active) opening.addAll(openingCellsSafe());
        }
    }

    private List<BlockPos> openingCellsSafe() {
        BlockState s = getBlockState();
        if (!s.hasProperty(HorizontalDirectionalBlock.FACING)) return List.of();
        return openingCells();
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        CompoundTag t = new CompoundTag();
        t.putBoolean("Active", active);
        t.putInt("AngryAt", angryAtId);
        t.putLong("AngryUntil", angryUntil);
        t.putLong("ReviveUntil", reviveUntil);
        return t;
    }
}
