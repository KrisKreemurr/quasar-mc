package net.neoforged.neoforge.client.model.generators.template;

import com.google.common.base.Preconditions;
import net.minecraft.client.resources.model.cuboid.CuboidRotation;
import net.minecraft.client.resources.model.cuboid.CuboidRotation.EulerXYZRotation;
import net.minecraft.client.resources.model.cuboid.CuboidRotation.RotationValue;
import net.minecraft.client.resources.model.cuboid.CuboidRotation.SingleAxisRotation;
import net.minecraft.core.Direction.Axis;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

public final class RotationBuilder {
   @Nullable
   private Vector3f origin;
   @Nullable
   private RotationValue value;
   private boolean rescale;

   public RotationBuilder origin(float x, float y, float z) {
      this.origin = new Vector3f(x, y, z);
      return this;
   }

   public RotationBuilder singleAxis(Axis axis, float angle) {
      Preconditions.checkNotNull(axis, "Axis must not be null");
      this.value = new SingleAxisRotation(axis, angle);
      return this;
   }

   public RotationBuilder eulerXYZ(float angleX, float angleY, float angleZ) {
      this.value = new EulerXYZRotation(angleX, angleY, angleZ);
      return this;
   }

   public RotationBuilder rescale(boolean rescale) {
      this.rescale = rescale;
      return this;
   }

   CuboidRotation build() {
      Preconditions.checkNotNull(this.origin, "No origin specified");
      Preconditions.checkNotNull(this.value, "No value specified");
      return new CuboidRotation(this.origin, this.value, this.rescale);
   }

   RotationBuilder copy() {
      RotationBuilder builder = new RotationBuilder();
      builder.origin = this.origin != null ? new Vector3f(this.origin) : null;
      builder.value = this.value;
      builder.rescale = this.rescale;
      return builder;
   }
}
