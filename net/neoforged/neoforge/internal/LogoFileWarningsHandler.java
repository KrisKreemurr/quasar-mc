package net.neoforged.neoforge.internal;

import java.util.Optional;
import net.neoforged.fml.ModList;
import net.neoforged.fml.ModLoader;
import net.neoforged.fml.ModLoadingIssue;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;

@Mod("neoforge")
public class LogoFileWarningsHandler {
   private static final boolean HIDE_WARNING_SCREEN = Boolean.getBoolean("neoforge.warnings.logofile.hide");

   public LogoFileWarningsHandler() {
      if (!FMLEnvironment.isProduction() && !HIDE_WARNING_SCREEN) {
         ModList.get()
            .getMods()
            .forEach(
               info -> {
                  Optional<String> logoFile = info.getLogoFile().or(() -> info.getOwningFile().getConfig().getConfigElement(new String[]{"logoFile"}));
                  if (!logoFile.isEmpty()) {
                     Optional<Object> bannerFile = info.getConfig()
                        .getConfigElement(new String[]{"bannerFile"})
                        .or(() -> info.getOwningFile().getConfig().getConfigElement(new String[]{"bannerFile"}));
                     Optional<Object> iconFile = info.getConfig()
                        .getConfigElement(new String[]{"iconFile"})
                        .or(() -> info.getOwningFile().getConfig().getConfigElement(new String[]{"iconFile"}));
                     if (bannerFile.isEmpty() && iconFile.isEmpty()) {
                        ModLoader.addLoadingIssue(
                           ModLoadingIssue.warning(
                                 "Mod %s uses the deprecated `logoFile` property; change to `bannerFile` and/or (for square icons) `iconFile`",
                                 new Object[]{info.getModId()}
                              )
                              .withAffectedMod(info)
                        );
                     }
                  }
               }
            );
      }
   }
}
