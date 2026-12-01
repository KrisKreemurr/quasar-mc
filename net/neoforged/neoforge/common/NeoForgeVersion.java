package net.neoforged.neoforge.common;

import org.jetbrains.annotations.ApiStatus.Internal;

@Internal
public final class NeoForgeVersion {
   private static final NeoForgeBuildType BUILD_TYPE = NeoForgeBuildType.valueOf("STABLE");

   private NeoForgeVersion() {
   }

   public static String getVersion() {
      return "26.3.0.115";
   }

   public static NeoForgeBuildType getBuildType() {
      return BUILD_TYPE;
   }
}
