package net.neoforged.neoforge.server;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistrationInfo;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.Holder.Reference;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.jsonrpc.IncomingRpcMethod;
import net.minecraft.server.jsonrpc.OutgoingRpcMethod;
import net.minecraft.server.jsonrpc.api.Schema;
import net.minecraft.server.jsonrpc.api.SchemaComponent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.fml.config.ConfigTracker;
import net.neoforged.fml.config.ModConfig.Type;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.world.BiomeModifier;
import net.neoforged.neoforge.common.world.StructureModifier;
import net.neoforged.neoforge.event.server.RegisterRpcSchemaEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.mixins.MappedRegistryAccessor;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.server.permission.PermissionAPI;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.Marker;
import org.apache.logging.log4j.MarkerManager;
import org.jetbrains.annotations.ApiStatus.Internal;
import org.jspecify.annotations.Nullable;

public class ServerLifecycleHooks {
   private static final Logger LOGGER = LogManager.getLogger();
   private static final Marker SERVERHOOKS = MarkerManager.getMarker("SERVERHOOKS");
   private static final LevelResource SYNCEDCONFIG = new LevelResource("syncedconfig");
   @Nullable
   private static volatile CountDownLatch exitLatch = null;
   @Nullable
   private static MinecraftServer currentServer;

   private static Path getSyncedConfigPath(MinecraftServer server) {
      Path serverConfig = server.getWorldPath(SYNCEDCONFIG);
      if (!Files.isDirectory(serverConfig)) {
         try {
            Files.createDirectories(serverConfig);
         } catch (IOException var5) {
            throw new RuntimeException(var5);
         }
      }

      Path explanation = serverConfig.resolve("readme.txt");
      if (!Files.exists(explanation)) {
         try {
            Files.writeString(
               explanation,
               "Any synced configs put in this folder will override the corresponding synced config from <instance path>/config/<config path>.\nIf the config being transferred is in a subfolder of the base config folder make sure to include that folder here in the path to the file you are overwriting.\nFor example if you are overwriting a config with the path <instance path>/config/ExampleMod/config-synced.toml, you would need to put it in serverconfig/ExampleMod/config-shared.toml\n",
               StandardCharsets.UTF_8
            );
         } catch (IOException var4) {
            throw new RuntimeException(var4);
         }
      }

      return serverConfig;
   }

   public static void handleServerAboutToStart(MinecraftServer server) {
      currentServer = server;
      ConfigTracker.INSTANCE.loadConfigs(Type.SYNCED, FMLPaths.CONFIGDIR.get(), getSyncedConfigPath(server));
      runModifiers(server);
      NeoForge.EVENT_BUS.post(new ServerAboutToStartEvent(server));
   }

   public static void handleServerStarting(MinecraftServer server) {
      if (FMLEnvironment.getDist().isDedicatedServer()) {
         LanguageHook.loadModLanguages(server);
      }

      PermissionAPI.initializePermissionAPI();
      NeoForge.EVENT_BUS.post(new ServerStartingEvent(server));
   }

   public static void handleServerStarted(MinecraftServer server) {
      NeoForge.EVENT_BUS.post(new ServerStartedEvent(server));
   }

   public static void handleServerStopping(MinecraftServer server) {
      NeoForge.EVENT_BUS.post(new ServerStoppingEvent(server));
   }

   public static void expectServerStopped() {
      exitLatch = new CountDownLatch(1);
   }

   public static void handleServerStopped(MinecraftServer server) {
      NeoForge.EVENT_BUS.post(new ServerStoppedEvent(server));
      currentServer = null;
      CountDownLatch latch = exitLatch;
      if (latch != null) {
         latch.countDown();
         exitLatch = null;
      }

      ConfigTracker.INSTANCE.unloadConfigs(Type.SYNCED);
   }

   @Nullable
   public static MinecraftServer getCurrentServer() {
      return currentServer;
   }

   public static void handleExit(int retVal) {
      System.exit(retVal);
   }

   @Internal
   public static void fireSchemaRegistryEvent() {
      Map<String, SchemaComponent<?>> schemaRegistry = new HashMap<>();
      ArrayList<SchemaComponent<?>> vanillaSchemaRegistry = (ArrayList<SchemaComponent<?>>)Schema.getSchemaRegistry();

      for (SchemaComponent<?> schemaComponent : vanillaSchemaRegistry) {
         schemaRegistry.put(schemaComponent.name(), schemaComponent);
      }

      NeoForge.EVENT_BUS.post(new RegisterRpcSchemaEvent(schemaRegistry));
      vanillaSchemaRegistry.clear();
      vanillaSchemaRegistry.ensureCapacity(schemaRegistry.size());
      vanillaSchemaRegistry.addAll(schemaRegistry.values());
      vanillaSchemaRegistry.sort((o1, o2) -> {
         Identifier rl1 = Identifier.tryParse(o1.name());
         Identifier rl2 = Identifier.tryParse(o2.name());
         if (rl1 == null && rl2 == null) {
            return o1.name().compareTo(o2.name());
         } else if (rl1 == null) {
            return 1;
         } else {
            return rl2 == null ? -1 : CommonHooks.CMP_BY_NAMESPACE_VANILLA_FIRST.compare(rl1, rl2);
         }
      });
      Set<String> missing = Stream.concat(
            BuiltInRegistries.INCOMING_RPC_METHOD.stream().map(IncomingRpcMethod::info),
            BuiltInRegistries.OUTGOING_RPC_METHOD.stream().map(OutgoingRpcMethod::info)
         )
         .<URI>mapMulti((methodInfo, consumer) -> {
            methodInfo.result().flatMap(resultInfo -> resultInfo.schema().reference()).ifPresent((Consumer<? super URI>)consumer);
            methodInfo.params().flatMap(paramsInfo -> paramsInfo.schema().reference()).ifPresent((Consumer<? super URI>)consumer);
         })
         .map(URI::toString)
         .filter(uri -> uri.startsWith("#/components/schemas/"))
         .map(uri -> uri.substring("#/components/schemas/".length()))
         .filter(name -> !schemaRegistry.containsKey(name))
         .collect(Collectors.toSet());
      if (!missing.isEmpty()) {
         throw new IllegalStateException("Some schemas were not registered: " + String.join(", ", missing));
      }
   }

   private static <T> void ensureProperSync(boolean modified, Reference<T> holder, Registry<T> registry) {
      if (modified) {
         Optional<RegistrationInfo> originalInfo = registry.registrationInfo(holder.key());
         originalInfo.ifPresent(info -> {
            RegistrationInfo newInfo = new RegistrationInfo(Optional.empty(), info.lifecycle());
            ((MappedRegistryAccessor)registry).neoforge$getRegistrationInfos().put(holder.key(), newInfo);
         });
      }
   }

   private static void runModifiers(MinecraftServer server) {
      RegistryAccess registries = server.registryAccess();
      List<BiomeModifier> biomeModifiers = registries.lookupOrThrow(NeoForgeRegistries.Keys.BIOME_MODIFIERS)
         .listElements()
         .<BiomeModifier>map(Holder::value)
         .toList();
      List<StructureModifier> structureModifiers = registries.lookupOrThrow(NeoForgeRegistries.Keys.STRUCTURE_MODIFIERS)
         .listElements()
         .<StructureModifier>map(Holder::value)
         .toList();
      Set<EntityType<?>> entitiesWithoutPlacements = new HashSet<>();
      Registry<Biome> biomeRegistry = registries.lookupOrThrow(Registries.BIOME);
      biomeRegistry.listElements()
         .forEach(
            biomeHolder -> {
               Biome biome = (Biome)biomeHolder.value();
               ensureProperSync(
                  biome.modifiableBiomeInfo().applyBiomeModifiers((Reference<Biome>)biomeHolder, biomeModifiers, registries), biomeHolder, biomeRegistry
               );
            }
         );
      registries.lookupOrThrow(Registries.LEVEL_STEM).forEach(levelStem -> levelStem.generator().refreshFeaturesPerStep());
      registries.lookupOrThrow(Registries.STRUCTURE)
         .listElements()
         .forEach(
            structureHolder -> ((Structure)structureHolder.value())
               .modifiableStructureInfo()
               .applyStructureModifiers(registries, structureHolder, structureModifiers)
         );
      if (!entitiesWithoutPlacements.isEmpty() && !FMLEnvironment.isProduction()) {
         LOGGER.error(
            "The following entities have not registered to the RegisterSpawnPlacementsEvent, but a spawn entry was found. This will mean that the entity doesn't have restrictions on its spawn location, please register a spawn placement for the entity, you can register with NO_RESTRICTIONS if you don't want any restrictions."
               + entitiesWithoutPlacements.stream()
                  .map(EntityType::getKey)
                  .<CharSequence>map(Identifier::toString)
                  .collect(Collectors.joining("\n\t - ", "\n\t - ", ""))
         );
      }
   }
}
