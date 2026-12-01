package net.neoforged.neoforge.common.util;

import java.util.function.Supplier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.block.SoundType;

public class DeferredSoundType extends SoundType {
   private final Supplier<SoundEvent> breakSound;
   private final Supplier<SoundEvent> stepSound;
   private final Supplier<SoundEvent> placeSound;
   private final Supplier<SoundEvent> hitSound;
   private final Supplier<SoundEvent> fallSound;

   public DeferredSoundType(
      float volumeIn,
      float pitchIn,
      Supplier<SoundEvent> breakSoundIn,
      Supplier<SoundEvent> stepSoundIn,
      Supplier<SoundEvent> placeSoundIn,
      Supplier<SoundEvent> hitSoundIn,
      Supplier<SoundEvent> fallSoundIn
   ) {
      super(volumeIn, pitchIn, (SoundEvent)null, (SoundEvent)null, (SoundEvent)null, (SoundEvent)null, (SoundEvent)null);
      this.breakSound = breakSoundIn;
      this.stepSound = stepSoundIn;
      this.placeSound = placeSoundIn;
      this.hitSound = hitSoundIn;
      this.fallSound = fallSoundIn;
   }

   public SoundEvent getBreakSound() {
      return this.breakSound.get();
   }

   public SoundEvent getStepSound() {
      return this.stepSound.get();
   }

   public SoundEvent getPlaceSound() {
      return this.placeSound.get();
   }

   public SoundEvent getHitSound() {
      return this.hitSound.get();
   }

   public SoundEvent getFallSound() {
      return this.fallSound.get();
   }
}
