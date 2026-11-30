package net.minecraft.client.data;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.List;
import joptsimple.OptionParser;
import joptsimple.OptionSet;
import joptsimple.OptionSpec;
import net.minecraft.SharedConstants;
import net.minecraft.SuppressForbidden;
import net.minecraft.client.ClientBootstrap;
import net.minecraft.client.data.models.EquipmentAssetProvider;
import net.minecraft.client.data.models.ModelProvider;
import net.minecraft.client.data.models.WaypointStyleProvider;
import net.minecraft.client.resources.ClientPackSource;
import net.minecraft.client.resources.IndexedAssetSource;
import net.minecraft.data.DataGenerator;
import net.minecraft.util.Util;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.client.ClientHooks;
import net.neoforged.neoforge.data.event.GatherDataEvent.Client;
import net.neoforged.neoforge.data.loading.DatagenModLoader;

@OnlyIn(Dist.CLIENT)
public class Main {
   @SuppressForbidden(
      reason = "System.out needed before bootstrap"
   )
   public static void main(String[] args) throws IOException {
      SharedConstants.tryDetectVersion();
      OptionParser parser = new OptionParser();
      OptionSpec<Void> helpOption = parser.accepts("help", "Show the help menu").forHelp();
      OptionSpec<Void> clientOption = parser.accepts("client", "Include client generators");
      OptionSpec<Void> allOption = parser.accepts("all", "Include all generators");
      OptionSpec<String> outputOption = parser.accepts("output", "Output folder").withRequiredArg().defaultsTo("generated", new String[0]);
      OptionSpec<String> inputOption = parser.accepts("input", "Input folder").withRequiredArg();
      OptionSpec<String> existingOption = parser.accepts("existing", "Existing resource packs that generated resources can reference").withRequiredArg();
      OptionSpec<String> modOption = parser.accepts("mod", "A modid to dump").withRequiredArg().withValuesSeparatedBy(",");
      OptionSpec<Void> flatOption = parser.accepts("flat", "Do not append the mod ID prefix to output directory when generating for multiple mods");
      OptionSpec<String> assetIndexOption = parser.accepts("assetIndex").withRequiredArg();
      OptionSpec<File> assetsDirOption = parser.accepts("assetsDir").withRequiredArg().ofType(File.class);
      OptionSpec<Void> validateOption = parser.accepts("validate", "Validate inputs");
      OptionSpec<Void> uncachedOption = parser.accepts("uncached", "Disables cached data generation");
      OptionSet optionSet = parser.parse(args);
      if (!optionSet.has(helpOption) && optionSet.hasOptions()) {
         Path output = Paths.get((String)outputOption.value(optionSet));
         boolean allOptions = optionSet.has(allOption);
         boolean client = allOptions || optionSet.has(clientOption);
         List<Path> input = optionSet.valuesOf(inputOption).stream().map(x$0 -> Path.of(x$0)).toList();
         List<Path> existingPacks = optionSet.valuesOf(existingOption).stream().map(x$0 -> Path.of(x$0)).toList();
         HashSet<String> mods = new HashSet<>(optionSet.valuesOf(modOption));
         boolean flat = mods.isEmpty() || optionSet.has(flatOption);
         boolean validate = optionSet.has(validateOption);
         boolean uncached = optionSet.has(uncachedOption);
         Path outputPath = flat ? output : output.resolve("minecraft");
         DataGenerator generator = (DataGenerator)(uncached
            ? new DataGenerator.Uncached(outputPath)
            : new DataGenerator.Cached(outputPath, SharedConstants.getCurrentVersion(), true));
         if (mods.contains("minecraft") || mods.isEmpty()) {
            addClientProviders(generator, client);
            Util.shutdownExecutors();
         }

         File assetsDir = (File)optionSet.valueOf(assetsDirOption);
         String assetIndex = (String)optionSet.valueOf(assetIndexOption);
         DatagenModLoader.begin(mods, output, input, existingPacks, false, false, validate, flat, uncached, () -> {
            ClientBootstrap.bootstrap();
            ClientHooks.initClientRegistries();
         }, Client::new, generator, packConsumer -> {
            if (assetsDir != null && assetIndex != null) {
               packConsumer.accept(ClientPackSource.createVanillaPackSource(IndexedAssetSource.createIndexFs(assetsDir.toPath(), assetIndex)).fullResources());
            }
         });
      } else {
         parser.printHelpOn(System.out);
      }
   }

   public static void addClientProviders(DataGenerator generator, boolean client) {
      DataGenerator.PackGenerator clientVanillaPack = generator.getVanillaPack(client);
      clientVanillaPack.addProvider(ModelProvider::new);
      clientVanillaPack.addProvider(EquipmentAssetProvider::new);
      clientVanillaPack.addProvider(WaypointStyleProvider::new);
      clientVanillaPack.addProvider(AtlasProvider::new);
   }
}
