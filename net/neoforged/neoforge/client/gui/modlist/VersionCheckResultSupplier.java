package net.neoforged.neoforge.client.gui.modlist;

import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.VersionChecker;
import net.neoforged.neoforgespi.language.IModInfo;
import org.jetbrains.annotations.ApiStatus.Internal;
import org.jspecify.annotations.Nullable;

@FunctionalInterface
@Internal
interface VersionCheckResultSupplier {
   VersionCheckResultSupplier DEFAULT = modId -> ModList.get()
      .getModContainerById(modId)
      .<IModInfo>map(ModContainer::getModInfo)
      .map(VersionChecker::getResult)
      .filter(result -> result.status() == VersionChecker.Status.OUTDATED || result.status() == VersionChecker.Status.BETA_OUTDATED)
      .orElse(null);

   @Nullable
   VersionChecker.CheckResult get(String var1);
}
