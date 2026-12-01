package net.neoforged.neoforge.client.gui.modlist;

import java.io.InputStream;
import java.util.regex.Pattern;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.jetbrains.annotations.ApiStatus.Internal;
import org.jspecify.annotations.Nullable;

public sealed interface ImageResource permits ImageResource.PackRoot, ImageResource.PackAsset {
   @Nullable
   IoSupplier<InputStream> get(ResourceManager var1);

   static ImageResource packRoot(String packId, String path) {
      return new ImageResource.PackRoot(packId, path);
   }

   static ImageResource packAsset(Identifier id) {
      return new ImageResource.PackAsset(id);
   }

   @Internal
   public record PackAsset(Identifier path) implements ImageResource {
      @Nullable
      @Override
      public IoSupplier<InputStream> get(ResourceManager resourceManager) {
         Resource resource = (Resource)resourceManager.getResource(this.path).orElse(null);
         return resource == null ? null : resource::open;
      }

      @Override
      public String toString() {
         return this.path.toString();
      }
   }

   @Internal
   public record PackRoot(String packId, String path) implements ImageResource {
      private static final Pattern PATH_SPLITTER = Pattern.compile("[/\\\\]");

      @Nullable
      @Override
      public IoSupplier<InputStream> get(ResourceManager resourceManager) {
         PackResources packResources = resourceManager.listPacks().filter(resource -> resource.packId().equals(this.packId)).findAny().orElse(null);
         return packResources == null ? null : packResources.getRootResource(PATH_SPLITTER.split(this.path));
      }

      @Override
      public String toString() {
         return this.packId + "[" + this.path + "]";
      }
   }
}
