package net.neoforged.neoforge.client.textures;

import com.google.common.base.Suppliers;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import java.util.function.Supplier;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.client.renderer.texture.atlas.SpriteSource.Output;
import net.minecraft.client.renderer.texture.atlas.sources.LazyLoadedImage;
import net.minecraft.client.renderer.texture.atlas.sources.PalettedPermutations;
import net.minecraft.client.renderer.texture.atlas.sources.PalettedPermutations.PalettedSpriteSupplier;
import net.minecraft.client.resources.palette.Palette;
import net.minecraft.client.resources.palette.PaletteMapping;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

public record DirectoryPalettedPermutations(String texturePath, Identifier paletteKey, String palettePath) implements SpriteSource {
   public static final Identifier ID = Identifier.fromNamespaceAndPath("neoforge", "directory_paletted_permutations");
   public static final MapCodec<DirectoryPalettedPermutations> CODEC = RecordCodecBuilder.mapCodec(
      instance -> instance.group(
            Codec.STRING.fieldOf("textures").forGetter(DirectoryPalettedPermutations::texturePath),
            Identifier.CODEC.fieldOf("palette_key").forGetter(DirectoryPalettedPermutations::paletteKey),
            Codec.STRING.fieldOf("palettes").forGetter(DirectoryPalettedPermutations::palettePath)
         )
         .apply(instance, DirectoryPalettedPermutations::new)
   );

   public void run(ResourceManager manager, Output output) {
      Map<Identifier, Resource> trimTextures = new HashMap<>();
      FileToIdConverter trimID = new FileToIdConverter(TEXTURE_ID_CONVERTER.prefix() + "/" + this.texturePath(), TEXTURE_ID_CONVERTER.extension());
      trimID.listMatchingResources(manager).forEach((identifier, resource) -> {
         Identifier id = trimID.fileToId(identifier).withPrefix(this.texturePath() + "/");
         trimTextures.put(id, resource);
      });
      Map<String, Identifier> paletteTextures = new HashMap<>();
      FileToIdConverter paletteID = new FileToIdConverter(Palette.ID_CONVERTER.prefix() + "/" + this.palettePath(), Palette.ID_CONVERTER.extension());
      paletteID.listMatchingResources(manager).forEach((identifier, var4x) -> {
         Identifier id = paletteID.fileToId(identifier).withPrefix(this.palettePath() + "/");
         String path = paletteID.fileToId(identifier).getPath();
         paletteTextures.put(path, id);
      });
      Supplier<Palette> palette = Suppliers.memoize(() -> PalettedPermutations.loadPaletteEntryFromImage(manager, this.paletteKey()));
      Map<String, Supplier<PaletteMapping>> mappedTextures = new HashMap<>();
      paletteTextures.forEach(
         (name, location) -> mappedTextures.put(
            name, Suppliers.memoize(() -> PaletteMapping.create(palette.get(), PalettedPermutations.loadPaletteEntryFromImage(manager, location)))
         )
      );

      for (Entry<Identifier, Resource> trimEntry : trimTextures.entrySet()) {
         Identifier trimLocation = TEXTURE_ID_CONVERTER.idToFile(trimEntry.getKey());
         LazyLoadedImage lazyloadedimage = new LazyLoadedImage(trimLocation, trimEntry.getValue(), mappedTextures.size());

         for (Entry<String, Supplier<PaletteMapping>> mappedEntry : mappedTextures.entrySet()) {
            Identifier mappedTrimLocation = trimEntry.getKey().withSuffix("_" + mappedEntry.getKey());
            output.add(mappedTrimLocation, new PalettedSpriteSupplier(lazyloadedimage, mappedEntry.getValue(), mappedTrimLocation));
         }
      }
   }

   public MapCodec<? extends SpriteSource> codec() {
      return CODEC;
   }
}
