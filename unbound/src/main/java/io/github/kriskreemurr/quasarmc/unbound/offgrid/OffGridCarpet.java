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
 * An off-grid carpet: a carpet lying at any pixel position and any angle, not tied to the block grid. A light object
 * (no physics, no ticking work except a support check once a second). Punch it to break it like a block (drops the
 * carpet). Pops off if what it lies on is removed. Position = centre of its bottom face.
 *
 * <p>{@link #ghost} marks the client-only preview copy (never on the server, not clickable, outlined).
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
        if (YAW.equals(accessor)) this.setBoundingBox(this.makeBoundingBox(this.position()));
    }

    /** the box around the turned square (for clicking and culling) */
    @Override
    protected AABB makeBoundingBox(Vec3 p) {
        double r = Math.toRadians(this.yaw());
        double half = OffGrid.HALF * (Math.abs(Math.cos(r)) + Math.abs(Math.sin(r)));
        return new AABB(p.x - half, p.y, p.z - half, p.x + half, p.y + OffGrid.HEIGHT, p.z + half);
    }

    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();
        if (!this.ghost) OffGrid.loaded(this.level(), 1);
    }

    @Override
    public void onRemovedFromLevel() {
        super.onRemovedFromLevel();
        if (!this.ghost) OffGrid.loaded(this.level(), -1);
    }

    @Override
    public void tick() {
        // no physics; once a second the server checks it still has something under it
        if (this.ghost || !(this.level() instanceof ServerLevel sl) || (this.tickCount + this.getId()) % 20 != 0) return;
        if (!OffGrid.supported(sl, this.getX(), this.getY(), this.getZ(), this.yaw())) breakOff(sl, null);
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
