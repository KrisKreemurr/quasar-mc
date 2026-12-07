package io.github.kriskreemurr.quasarmc.unbound.offgrid;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The v1 off-grid carpet entity. Off-grid carpets are now pieces stored in their chunk ({@link OffGridPiece}); this
 * entity remains for two jobs: old saves (each one converts itself into a piece) and the client-only placement
 * preview ({@link #ghost}: never on the server, not clickable, outlined). Position = centre of its bottom face.
 */
public class OffGridCarpet extends Entity {
    static final EntityDataAccessor<BlockState> BLOCK = SynchedEntityData.defineId(OffGridCarpet.class, EntityDataSerializers.BLOCK_STATE);
    static final EntityDataAccessor<Float> YAW = SynchedEntityData.defineId(OffGridCarpet.class, EntityDataSerializers.FLOAT);

    /** client-only preview copy */
    public boolean ghost;
    /** preview: would the placement be accepted (green) or not (red) */
    public boolean ghostValid;

    public OffGridCarpet(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(BLOCK, Blocks.MOSS_CARPET.defaultBlockState());
        b.define(YAW, 0f);
    }

    public BlockState carpet() { return this.entityData.get(BLOCK); }
    public void setCarpet(BlockState state) { this.entityData.set(BLOCK, state); }
    /** rotation, degrees (see {@link OffGrid#axes}) */
    public float yaw() { return this.entityData.get(YAW); }
    public void setYaw(float yaw) {
        this.entityData.set(YAW, yaw);
        this.setBoundingBox(this.makeBoundingBox(this.position()));
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        super.onSyncedDataUpdated(accessor);
        if (YAW.equals(accessor) || BLOCK.equals(accessor)) this.setBoundingBox(this.makeBoundingBox(this.position()));
    }

    /** the box around the turned square (for clicking and culling) */
    @Override
    protected AABB makeBoundingBox(Vec3 p) {
        double[] d = OffGrid.dims(this.carpet());
        double r = Math.toRadians(this.yaw()), c = Math.abs(Math.cos(r)), s = Math.abs(Math.sin(r));
        double hx = d[0] * c + d[1] * s, hz = d[0] * s + d[1] * c;
        return new AABB(p.x - hx, p.y, p.z - hz, p.x + hx, p.y + d[2], p.z + hz);
    }

    /**
     * v1 carpets were entities; now pieces live in the chunk. An old carpet entity turns itself into a piece the first
     * time it ticks on the server (kept as placed, no rule checks), then goes away.
     */
    @Override
    public void tick() {
        if (this.ghost || !(this.level() instanceof ServerLevel sl) || this.isRemoved()) return;
        OffGrid.add(sl, new OffGridPiece(carpet(), this.getX(), this.getY(), this.getZ(), yaw()));
        this.discard();
    }

    /** broken: particles + sound like the block, drops the carpet (not for a creative player) */
    void breakOff(ServerLevel level, Player by) {
        BlockState state = carpet();
        level.levelEvent(LevelEvent.PARTICLES_AND_SOUND_DESTROY_BLOCK, this.blockPosition(), Block.getId(state));
        if (by == null || !by.getAbilities().instabuild) this.spawnAtLocation(level, new ItemStack(state.getBlock().asItem()), 0.0f);
        this.discard();
    }

    /** punching breaks it instantly (vanilla carpet breaks in one hit too); never takes damage */
    @Override
    public boolean skipAttackInteraction(Entity source) {
        if (!this.ghost && source instanceof Player p && this.level() instanceof ServerLevel sl && !this.isRemoved()) breakOff(sl, p);
        return true;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return false;
    }

    @Override
    public boolean isPickable() {
        return !this.ghost && !this.isRemoved();
    }

    @Override
    public boolean canBeHitByProjectile() {
        return false;
    }

    @Override
    public PushReaction getPistonPushReaction() {
        return PushReaction.IGNORE_ENTITY;
    }

    @Override
    public ItemStack getPickResult() {
        return new ItemStack(carpet().getBlock().asItem());
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        out.store("block", BlockState.CODEC, carpet());
        out.putFloat("yaw", yaw());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        in.read("block", BlockState.CODEC).ifPresent(this::setCarpet);
        setYaw(in.getFloatOr("yaw", 0f));
    }
}
