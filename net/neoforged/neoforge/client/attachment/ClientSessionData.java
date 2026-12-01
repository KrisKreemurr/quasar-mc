package net.neoforged.neoforge.client.attachment;

import com.google.common.hash.Hashing;
import com.mojang.logging.LogUtils;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.ProblemReporter.PathElement;
import net.minecraft.util.ProblemReporter.ScopedCollector;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.neoforged.neoforge.attachment.AttachmentInternals;
import net.neoforged.neoforge.attachment.SessionData;
import net.neoforged.neoforge.common.IOUtilities;
import org.jetbrains.annotations.ApiStatus.Internal;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

@Internal
public final class ClientSessionData extends SessionData {
   private static final Logger LOGGER = LogUtils.getLogger();
   private static final int SAVE_INTERVAL_TICKS = 6000;
   private static final String DATA_KEY = "data";
   private static final int MAX_KEY_LENGTH = 64;
   private static final int HASH_LENGTH = 8;
   static final String SINGLEPLAYER_FILE = "neoforge/client_session_attachments.dat";
   static final String MULTIPLAYER_DIR = "neoforge/client_session_attachments";
   private final RegistryAccess registryAccess;
   private final Path file;
   private int ticksUntilSave = 6000;

   public ClientSessionData(RegistryAccess registryAccess, Path file) {
      this.registryAccess = registryAccess;
      this.file = file;
   }

   public static ClientSessionData create(Minecraft minecraft, ClientPacketListener listener) {
      Path file = resolveFile(minecraft.gameDirectory.toPath(), minecraft.getSingleplayerServer(), listener.getServerData());
      ClientSessionData data = new ClientSessionData(listener.registryAccess(), file);
      data.load();
      return data;
   }

   public static Path resolveFile(Path gameDirectory, @Nullable IntegratedServer singleplayerServer, @Nullable ServerData serverData) {
      if (serverData != null) {
         return gameDirectory.resolve("neoforge/client_session_attachments").resolve(storageKey(serverData) + ".dat");
      } else if (singleplayerServer != null) {
         return singleplayerServer.getWorldPath(LevelResource.DATA).resolve("neoforge/client_session_attachments.dat");
      } else {
         throw new IllegalStateException("Connection has neither a singleplayer world nor server data");
      }
   }

   public static String storageKey(ServerData serverData) {
      String key = switch (serverData.type()) {
         case REALM -> "realm_" + serverData.name;
         case LAN -> "lan_" + ServerAddress.parseString(serverData.ip).getHost() + "_" + serverData.name;
         case OTHER -> {
            if (!ServerAddress.isValidAddress(serverData.ip)) {
               yield serverData.ip;
            } else {
               ServerAddress address = ServerAddress.parseString(serverData.ip);
               yield address.getHost() + "_" + address.getPort();
            }
         }
         default -> throw new MatchException(null, null);
      };
      String sanitized = Util.sanitizeName(key, c -> c != '/' && Identifier.validPathChar(c));
      if (sanitized.length() <= 64) {
         return sanitized;
      } else {
         String hash = Hashing.sha1().hashUnencodedChars(key).toString().substring(0, 8);
         return sanitized.substring(0, 55) + "-" + hash;
      }
   }

   public void load() {
      if (Files.exists(this.file)) {
         try {
            ScopedCollector reporter = new ScopedCollector(this.problemPath(), LOGGER);

            try {
               CompoundTag tag = NbtIo.readCompressed(this.file, NbtAccounter.unlimitedHeap());
               AttachmentInternals.deserializeNonSyncedAttachments(this, TagValueInput.create(reporter, this.registryAccess, tag.getCompoundOrEmpty("data")));
            } catch (Throwable var5) {
               try {
                  reporter.close();
               } catch (Throwable var4) {
                  var5.addSuppressed(var4);
               }

               throw var5;
            }

            reporter.close();
         } catch (Exception var6) {
            LOGGER.error("Failed to read client session attachments from {}", this.file, var6);
         }
      }
   }

   public void save() {
      try {
         ScopedCollector reporter = new ScopedCollector(this.problemPath(), LOGGER);

         label35: {
            try {
               TagValueOutput output = TagValueOutput.createWithContext(reporter, this.registryAccess);
               AttachmentInternals.serializeNonSyncedAttachments(this, output);
               CompoundTag data = output.buildResult();
               if (!data.isEmpty() || Files.exists(this.file)) {
                  CompoundTag tag = new CompoundTag();
                  tag.put("data", data);
                  NbtUtils.addCurrentDataVersion(tag);
                  Files.createDirectories(this.file.getParent());
                  IOUtilities.writeNbtCompressed(tag, this.file);
                  break label35;
               }
            } catch (Throwable var6) {
               try {
                  reporter.close();
               } catch (Throwable var5) {
                  var6.addSuppressed(var5);
               }

               throw var6;
            }

            reporter.close();
            return;
         }

         reporter.close();
      } catch (Exception var7) {
         LOGGER.error("Failed to write client session attachments to {}", this.file, var7);
      }
   }

   public void tick() {
      if (--this.ticksUntilSave <= 0) {
         this.ticksUntilSave = 6000;
         this.save();
      }
   }

   private PathElement problemPath() {
      return () -> "client session attachments " + this.file;
   }
}
