package net.neoforged.neoforge.internal;

import net.minecraft.Optionull;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.VersionChecker;
import net.neoforged.neoforgespi.language.IModInfo;
import org.jspecify.annotations.Nullable;

public class NeoForgeVersionCheck {
   @Nullable
   public static VersionChecker.Status getStatus() {
      return (VersionChecker.Status)Optionull.map(
         VersionChecker.getResult((IModInfo)ModList.get().getModFileById("neoforge").getMods().getFirst()), VersionChecker.CheckResult::status
      );
   }

   @Nullable
   public static String getTarget() {
      VersionChecker.CheckResult res = VersionChecker.getResult((IModInfo)ModList.get().getModFileById("neoforge").getMods().getFirst());
      return res != null && res.target() != null ? res.target().toString() : "";
   }
}
