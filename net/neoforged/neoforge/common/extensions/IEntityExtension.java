package net.neoforged.neoforge.common.extensions;

import java.util.Collection;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.attachment.AttachmentInternals;
import net.neoforged.neoforge.common.SoundAction;
import net.neoforged.neoforge.entity.IEntityWithComplexSpawn;
import net.neoforged.neoforge.entity.PartEntity;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.fluids.InFluidPredicate;
import net.neoforged.neoforge.network.payload.AdvancedAddEntityPayload;
import org.jspecify.annotations.Nullable;

public interface IEntityExtension {
   private Entity self() {
      return (Entity)this;
   }

   @Nullable
   Collection<ItemEntity> captureDrops();

   Collection<ItemEntity> captureDrops(@Nullable Collection<ItemEntity> var1);

   CompoundTag getPersistentData();

   default boolean shouldRiderSit() {
      return true;
   }

   default boolean canRiderInteract() {
      return false;
   }

   default boolean canBeRiddenUnderFluidType(FluidType type, Entity rider) {
      return type.canRideVehicleUnder(this.self(), rider);
   }

   boolean canTrample(ServerLevel var1, BlockState var2, BlockPos var3, double var4);

   default MobCategory getClassification(boolean forSpawnCount) {
      return this.self().getType().getCategory();
   }

   boolean isAddedToLevel();

   void onAddedToLevel();

   void onRemovedFromLevel();

   void revive();

   default boolean isMultipartEntity() {
      return false;
   }

   default PartEntity<?>[] getParts() {
      return null;
   }

   default double getFluidTypeHeight(FluidType type) {
      return this.self().getFluidInteraction().getFluidHeight(type);
   }

   default FluidType getMaxHeightFluidType() {
      return this.self().getFluidInteraction().getMaxHeightFluidType();
   }

   default boolean isInFluidType(FluidState state) {
      return this.isInFluidType(state.getFluidType());
   }

   default boolean isInFluidType(FluidType type) {
      return this.getFluidTypeHeight(type) > 0.0;
   }

   default boolean isInFluidType(InFluidPredicate<Entity> predicate) {
      return this.self().getFluidInteraction().isInFluidMatching(this.self(), predicate);
   }

   default boolean isInFluidType() {
      return this.self().getFluidInteraction().isInAnyFluid();
   }

   default FluidType getFirstEyeInFluidType() {
      return this.self().getFluidInteraction().getFirstEyeInFluid();
   }

   default boolean isEyeInFluidType(FluidType type) {
      return this.self().getFluidInteraction().isEyeInFluid(type);
   }

   default boolean canStartSwimming() {
      return this.self()
         .getFluidInteraction()
         .isEyeInFluidMatching(
            this.self(),
            (entity, type, var2) -> entity.canSwimInFluidType(type)
               && entity.canSwimInFluidType(entity.level().getFluidState(entity.blockPosition()).getFluidType())
         );
   }

   default double getFluidMotionScale(FluidType type) {
      return type.motionScale(this.self());
   }

   default boolean isPushedByFluid(FluidType type) {
      return this.self().isPushedByFluid() && type.canPushEntity(this.self());
   }

   default boolean canSwimInFluidType(FluidType type) {
      return type.canSwim(this.self());
   }

   default boolean canFluidExtinguish(FluidType type) {
      return type.canExtinguish(this.self());
   }

   default float getFluidFallDistanceModifier(FluidType type) {
      return type.getFallDistanceModifier(this.self());
   }

   default boolean canHydrateInFluidType(FluidType type) {
      return type.canHydrate(this.self());
   }

   @Nullable
   default SoundEvent getSoundFromFluidType(FluidType type, SoundAction action) {
      return type.getSound(this.self(), action);
   }

   default void sendPairingData(ServerPlayer serverPlayer, Consumer<CustomPacketPayload> bundleBuilder) {
      if (this instanceof IEntityWithComplexSpawn) {
         bundleBuilder.accept(new AdvancedAddEntityPayload(this.self()));
      }
   }

   default void copyAttachmentsFrom(Entity other, boolean isDeath) {
      AttachmentInternals.copyEntityAttachments(other, this.self(), isDeath);
   }

   default double getBlockBounciness(BlockPos pos, BlockState blockState) {
      float blockBounciness = blockState.getBounceRestitution(this.self().level(), pos, this.self());
      if (!(this instanceof LivingEntity)) {
         blockBounciness *= 0.8F;
      }

      return blockBounciness;
   }
}
