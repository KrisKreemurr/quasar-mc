package net.neoforged.neoforge.client.gui.modlist;

import com.mojang.logging.LogUtils;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.Objects;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.ClickEvent.OpenUrl;
import net.minecraft.resources.Identifier;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.resource.ResourcePackLoader;
import net.neoforged.neoforgespi.language.IModFileInfo;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

public class DefaultModDisplayInfo implements ModDisplayInfo {
   private static final Logger LOGGER = LogUtils.getLogger();
   private final ModContainer container;

   public DefaultModDisplayInfo(ModContainer container) {
      this.container = container;
   }

   @Override
   public String id() {
      return this.container.getModId();
   }

   @Override
   public Component displayName() {
      return Component.literal(this.container.getModInfo().getDisplayName());
   }

   @Override
   public String version() {
      return this.container.getModInfo().getVersion().toString();
   }

   @Override
   public Component authors() {
      return this.container.getModInfo().getConfig().getConfigElement(new String[]{"authors"}).<Component>map(Component::literal).orElseGet(Component::empty);
   }

   @Override
   public Component credits() {
      return this.container.getModInfo().getConfig().getConfigElement(new String[]{"credits"}).<Component>map(Component::literal).orElseGet(Component::empty);
   }

   @Override
   public Component description() {
      return Component.translatableWithFallback("neoforge.screen.mods.info.description." + this.id(), this.container.getModInfo().getDescription());
   }

   @Override
   public Component license() {
      MutableComponent licenseText = Component.literal(this.container.getModInfo().getOwningFile().getLicense());
      if (this.container.getModInfo().getOwningFile().getConfig().getConfigElement(new String[]{"licenseURL"}).orElse(null) instanceof String licenseURL) {
         try {
            URI uri = new URI(licenseURL);
            return licenseText.withStyle(style -> style.withUnderlined(true).withClickEvent(new OpenUrl(uri)));
         } catch (URISyntaxException var4) {
            LOGGER.warn("Failed to create license URL {} for mod ID {}", licenseURL, this.id());
         }
      }

      return licenseText;
   }

   @Nullable
   @Override
   public ImageResource banner() {
      return this.container
            .getModInfo()
            .getConfig()
            .getConfigElement(new String[]{"bannerFile"})
            .or(() -> this.container.getModInfo().getOwningFile().getConfig().getConfigElement(new String[]{"bannerFile"}))
            .or(() -> this.container.getModInfo().getLogoFile())
            .or(() -> this.container.getModInfo().getOwningFile().getConfig().getConfigElement(new String[]{"logoFile"}))
            .orElse(null) instanceof String iconFile
         ? this.convertPath(iconFile)
         : null;
   }

   @Nullable
   @Override
   public ImageResource icon() {
      return this.container
            .getModInfo()
            .getConfig()
            .getConfigElement(new String[]{"iconFile"})
            .or(() -> this.container.getModInfo().getOwningFile().getConfig().getConfigElement(new String[]{"iconFile"}))
            .orElse(null) instanceof String iconFile
         ? this.convertPath(iconFile)
         : null;
   }

   @Override
   public boolean iconBlur() {
      return this.container
         .getModInfo()
         .getConfig()
         .getConfigElement(new String[]{"iconBlur"})
         .or(() -> this.container.getModInfo().getOwningFile().getConfig().getConfigElement(new String[]{"iconBlur"}))
         .orElse(false);
   }

   public ImageResource convertPath(String path) {
      if (path.indexOf(35) > 0) {
         String[] split = path.split("#", 2);
         return ImageResource.packRoot(split[0], split[1]);
      } else if (path.indexOf(58) > 0) {
         return ImageResource.packAsset(Identifier.parse(path));
      } else {
         IModFileInfo modFileInfo = ModList.get().getModFileById(this.id());
         String packId = ResourcePackLoader.getPackName(modFileInfo.getFile());
         return ImageResource.packRoot(packId, path);
      }
   }

   @Nullable
   @Override
   public URI displayUrl() {
      return this.container
         .getModInfo()
         .getConfig()
         .getConfigElement(new String[]{"displayURL"})
         .or(() -> this.container.getModInfo().getConfig().getConfigElement(new String[]{"modUrl"}))
         .map(URI::create)
         .orElse(null);
   }

   @Nullable
   @Override
   public URI issuesUrl() {
      return this.container
         .getModInfo()
         .getConfig()
         .getConfigElement(new String[]{"issueTrackerURL"})
         .or(() -> this.container.getModInfo().getOwningFile().getConfig().getConfigElement(new String[]{"issueTrackerURL"}))
         .map(URI::create)
         .orElse(null);
   }

   public ModContainer container() {
      return this.container;
   }

   @Override
   public boolean equals(@Nullable Object obj) {
      if (obj == this) {
         return true;
      } else if (obj != null && obj.getClass() == this.getClass()) {
         DefaultModDisplayInfo that = (DefaultModDisplayInfo)obj;
         return Objects.equals(this.container, that.container);
      } else {
         return false;
      }
   }

   @Override
   public int hashCode() {
      return Objects.hash(this.container);
   }

   @Override
   public String toString() {
      return "DefaultModDisplayInfo[" + this.container.getModId() + "]";
   }
}
