package net.neoforged.neoforge.data.event;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import net.minecraft.DetectedVersion;
import net.minecraft.SharedConstants;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.DataGenerator.Cached;
import net.minecraft.data.DataGenerator.Uncached;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.metadata.pack.PackFormat;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.repository.ServerPacksSource;
import net.minecraft.server.packs.repository.Pack.Metadata;
import net.minecraft.server.packs.repository.Pack.ResourcesSupplier;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import net.minecraft.server.packs.resources.ResourceManager;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.resource.ResourcePackLoader;
import net.neoforged.neoforgespi.language.IModFileInfo;
import org.jetbrains.annotations.ApiStatus.Internal;

@Internal
public final class DataGeneratorConfig {
   private final Set<String> mods;
   private final Path path;
   private final Collection<Path> inputs;
   final CompletableFuture<Provider> worldLookupProvider;
   final boolean dev;
   final boolean reports;
   final boolean validate;
   private final boolean flat;
   private final List<DataGenerator> generators = new ArrayList<>();
   final ResourceManager clientResourceManager;
   final ResourceManager serverResourceManager;

   public DataGeneratorConfig(
      Set<String> mods,
      Path path,
      Collection<Path> inputs,
      CompletableFuture<Provider> worldLookupProvider,
      boolean dev,
      boolean reports,
      boolean validate,
      boolean flat,
      DataGenerator vanillaGenerator,
      Collection<Path> existingPacks,
      Consumer<Consumer<PackResources>> vanillaClientAssets
   ) {
      this.mods = mods;
      this.path = path;
      this.inputs = inputs;
      this.worldLookupProvider = worldLookupProvider;
      this.dev = dev;
      this.reports = reports;
      this.validate = validate;
      this.flat = flat;
      this.clientResourceManager = createResourceManager(PackType.CLIENT_RESOURCES, mods::contains, existingPacks, vanillaClientAssets);
      this.serverResourceManager = createResourceManager(
         PackType.SERVER_DATA, mods::contains, existingPacks, consumer -> consumer.accept(ServerPacksSource.createVanillaPackSource().fullResources())
      );
      if (mods.contains("minecraft") || mods.isEmpty()) {
         this.generators.add(vanillaGenerator);
      }
   }

   public Collection<Path> getInputs() {
      return this.inputs;
   }

   public Set<String> getMods() {
      return this.mods;
   }

   public boolean isFlat() {
      return this.flat || this.getMods().size() == 1;
   }

   public DataGenerator makeGenerator(Function<Path, Path> pathEnhancer, boolean uncached) {
      Path path = pathEnhancer.apply(this.path);
      DataGenerator generator = (DataGenerator)(uncached ? new Uncached(path) : new Cached(path, DetectedVersion.tryDetectVersion(), true));
      this.generators.add(generator);
      return generator;
   }

   public void runAll() {
      Map<Path, List<DataGenerator>> paths = this.generators
         .stream()
         .collect(Collectors.groupingBy(gen -> gen.getPackOutput().getOutputFolder(), LinkedHashMap::new, Collectors.toList()));
      paths.values().forEach(lst -> {
         DataGenerator parent = lst.getFirst();

         for (int x = 1; x < lst.size(); x++) {
            parent.merge(lst.get(x));
         }

         try {
            parent.run();
         } catch (IOException var3) {
            throw new UncheckedIOException(var3);
         }
      });
   }

   private static ResourceManager createResourceManager(
      PackType packType, Predicate<String> isGeneratedMod, Collection<Path> existingPacks, Consumer<Consumer<PackResources>> consumer
   ) {
      List<PackResources> packs = new ArrayList<>();
      consumer.accept(packs::add);
      existingPacks.forEach(path -> {
         PackLocationInfo packInfo = new PackLocationInfo(path.getFileName().toString(), Component.empty(), PackSource.BUILT_IN, Optional.empty());
         packs.add(new PathPackResources(packInfo, path));
      });
      PackFormat packVersion = SharedConstants.getCurrentVersion().packVersion(packType);
      ModList.get()
         .getSortedMods()
         .stream()
         .filter(Predicate.not(mod -> mod.getModId().equals("minecraft")))
         .filter(Predicate.not(mod -> isGeneratedMod.test(mod.getModId())))
         .flatMap(mod -> {
            IModFileInfo owningFile = mod.getModInfo().getOwningFile();
            PackLocationInfo packInfo = new PackLocationInfo("mod/" + mod.getModId(), Component.empty(), PackSource.BUILT_IN, Optional.empty());
            ResourcesSupplier packSupplier = ResourcePackLoader.createPackForMod(owningFile);
            Metadata metadata = Pack.readPackMetadata(packInfo, packSupplier, packVersion, packType);
            return metadata != null ? packSupplier.openResources(packInfo, metadata) : null;
         })
         .filter(Objects::nonNull)
         .forEach(packs::add);
      return new MultiPackResourceManager(packType, packs);
   }
}
