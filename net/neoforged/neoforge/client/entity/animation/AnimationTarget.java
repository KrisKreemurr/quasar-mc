package net.neoforged.neoforge.client.entity.animation;

import net.minecraft.client.animation.KeyframeAnimations;
import net.minecraft.client.animation.AnimationChannel.Target;
import net.minecraft.client.animation.AnimationChannel.Targets;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

public record AnimationTarget(Target channelTarget, AnimationKeyframeTarget keyframeTarget, AnimationKeyframeTarget inverseKeyframeTarget) {
   public static final AnimationTarget POSITION = new AnimationTarget(Targets.POSITION, KeyframeAnimations::posVec, KeyframeAnimations::posVec);
   public static final AnimationTarget ROTATION = new AnimationTarget(Targets.ROTATION, KeyframeAnimations::degreeVec, AnimationTarget::inverseDegreeVec);
   public static final AnimationTarget SCALE = new AnimationTarget(Targets.SCALE, KeyframeAnimations::scaleVec, AnimationTarget::inverseScaleVec);

   private static Vector3f inverseDegreeVec(float x, float y, float z) {
      return new Vector3f(x / (float) (Math.PI / 180.0), y / (float) (Math.PI / 180.0), z / (float) (Math.PI / 180.0));
   }

   private static Vector3f inverseScaleVec(double x, double y, double z) {
      return new Vector3f((float)(x + 1.0), (float)(y + 1.0), (float)(z + 1.0));
   }

   @Override
   public boolean equals(@Nullable Object obj) {
      return this == obj;
   }

   @Override
   public int hashCode() {
      return System.identityHashCode(this);
   }
}
