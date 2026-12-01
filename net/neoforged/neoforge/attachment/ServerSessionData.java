package net.neoforged.neoforge.attachment;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ProblemReporter.Collector;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import org.jetbrains.annotations.VisibleForTesting;
import org.jetbrains.annotations.ApiStatus.Internal;

@Internal
public final class ServerSessionData extends SessionData {
   private static final Identifier ID = Identifier.fromNamespaceAndPath("neoforge", "session_attachments");
   private final MinecraftServer server;
   private final SavedDataType<ServerSessionData.Storage> savedDataType;

   @VisibleForTesting
   public ServerSessionData(MinecraftServer server) {
      this.server = server;
      Codec<ServerSessionData.Storage> codec = this.makeCodec();
      this.savedDataType = new SavedDataType(ID, level -> new ServerSessionData.Storage(), level -> codec);
   }

   public static ServerSessionData create(MinecraftServer server) {
      ServerSessionData data = new ServerSessionData(server);
      server.getDataStorage().computeIfAbsent(data.savedDataType);
      return data;
   }

   public SavedDataType<? extends SavedData> savedDataType() {
      return this.savedDataType;
   }

   private Codec<ServerSessionData.Storage> makeCodec() {
      return CompoundTag.CODEC
         .flatXmap(
            tag -> {
               Collector reporter = new Collector();
               this.deserializeAttachments(TagValueInput.create(reporter, this.server.registryAccess(), tag));
               return !reporter.isEmpty()
                  ? DataResult.error(() -> "Deserialisation error in session attachments: " + reporter.getReport())
                  : DataResult.success(new ServerSessionData.Storage());
            },
            storage -> {
               Collector reporter = new Collector();
               TagValueOutput tag = TagValueOutput.createWithContext(reporter, this.server.registryAccess());
               this.serializeAttachments(tag);
               return !reporter.isEmpty()
                  ? DataResult.error(() -> "Serialisation error in session attachments: " + reporter.getReport())
                  : DataResult.success(tag.buildResult());
            }
         );
   }

   @Override
   public void syncData(AttachmentType<?> type) {
      AttachmentSync.syncSessionUpdate(this.server, this, type);
   }

   private static final class Storage extends SavedData {
      public boolean isDirty() {
         return true;
      }
   }
}
