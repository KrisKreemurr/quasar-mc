package net.neoforged.neoforge.resource;

import java.io.InputStream;
import java.util.Collections;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.AbstractPackMetadataResources;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PackResources.ResourceOutput;
import net.minecraft.server.packs.metadata.MetadataSectionType;
import net.minecraft.server.packs.metadata.pack.PackMetadataSection;
import net.minecraft.server.packs.repository.Pack.Metadata;
import net.minecraft.server.packs.repository.Pack.ResourcesSupplier;
import net.minecraft.server.packs.resources.IoSupplier;
import org.jspecify.annotations.Nullable;

public class EmptyPackResources extends AbstractPackMetadataResources implements PackResources {
   private final PackMetadataSection packMeta;

   public EmptyPackResources(PackLocationInfo packId, PackMetadataSection packMeta) {
      super(packId);
      this.packMeta = packMeta;
   }

   @Nullable
   public <T> T getMetadataSection(MetadataSectionType<T> type) {
      return (T)(!PackMetadataSection.CLIENT_TYPE.equals(type) && !PackMetadataSection.SERVER_TYPE.equals(type) ? null : this.packMeta);
   }

   public void close() {
   }

   public void listResources(PackType type, String resourceNamespace, String paths, ResourceOutput resourceOutput) {
   }

   public Set<String> getNamespaces(PackType type) {
      return Collections.emptySet();
   }

   @Nullable
   public IoSupplier<InputStream> getRootResource(String... paths) {
      return null;
   }

   @Nullable
   public IoSupplier<InputStream> getResource(PackType type, Identifier location) {
      return null;
   }

   public static class EmptyResourcesSupplier implements ResourcesSupplier {
      private final PackMetadataSection packMeta;

      public EmptyResourcesSupplier(PackMetadataSection packMeta) {
         this.packMeta = packMeta;
      }

      public EmptyPackResources openMetadata(PackLocationInfo id) {
         return new EmptyPackResources(id, this.packMeta);
      }

      public Stream<PackResources> openResources(PackLocationInfo id, Metadata info) {
         return Stream.of(this.openMetadata(id));
      }
   }
}
