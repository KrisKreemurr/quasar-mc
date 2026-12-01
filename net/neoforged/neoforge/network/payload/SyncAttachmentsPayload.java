package net.neoforged.neoforge.network.payload;

import java.util.List;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.attachment.AttachmentSync;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;
import org.jetbrains.annotations.ApiStatus.Internal;

@Internal
public record SyncAttachmentsPayload(SyncAttachmentsPayload.Target target, List<AttachmentType<?>> types, byte[] syncPayload) implements CustomPacketPayload {
   public static final Type<SyncAttachmentsPayload> TYPE = new Type(Identifier.fromNamespaceAndPath("neoforge", "sync_attachments"));
   public static final StreamCodec<RegistryFriendlyByteBuf, SyncAttachmentsPayload> STREAM_CODEC = StreamCodec.composite(
      SyncAttachmentsPayload.Target.STREAM_CODEC,
      SyncAttachmentsPayload::target,
      ByteBufCodecs.registry(AttachmentSync.SYNCED_ATTACHMENT_TYPES.key()).apply(ByteBufCodecs.list()),
      SyncAttachmentsPayload::types,
      NeoForgeStreamCodecs.UNBOUNDED_BYTE_ARRAY,
      SyncAttachmentsPayload::syncPayload,
      SyncAttachmentsPayload::new
   );

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public record BlockEntityTarget(BlockPos pos) implements SyncAttachmentsPayload.Target {
   }

   public record ChunkTarget(ChunkPos pos) implements SyncAttachmentsPayload.Target {
   }

   public record EntityTarget(int entity) implements SyncAttachmentsPayload.Target {
   }

   public record LevelTarget() implements SyncAttachmentsPayload.Target {
   }

   public record SessionTarget() implements SyncAttachmentsPayload.Target {
   }

   public sealed interface Target
      permits SyncAttachmentsPayload.BlockEntityTarget,
      SyncAttachmentsPayload.ChunkTarget,
      SyncAttachmentsPayload.EntityTarget,
      SyncAttachmentsPayload.LevelTarget,
      SyncAttachmentsPayload.SessionTarget {
      StreamCodec<RegistryFriendlyByteBuf, SyncAttachmentsPayload.Target> STREAM_CODEC = StreamCodec.of((buf, target) -> {
         Objects.requireNonNull(target);
         SyncAttachmentsPayload.Target selector5$temp = target;

         while (true) {
            switch (selector5$temp) {
               case SyncAttachmentsPayload.BlockEntityTarget(BlockPos patt7$temp):
                  buf.writeByte(0);
                  buf.writeBlockPos(patt7$temp);
                  break;
               case SyncAttachmentsPayload.ChunkTarget(ChunkPos patt8$temp):
                  buf.writeByte(1);
                  buf.writeChunkPos(patt8$temp);
                  break;
               case SyncAttachmentsPayload.EntityTarget(int var18):
                  int patt9$temp = var18;
                  if (false) {
                     int index$6 = 3;
                     continue;
                  }

                  buf.writeByte(2);
                  buf.writeVarInt(patt9$temp);
                  break;
               case SyncAttachmentsPayload.LevelTarget $b$3:
                  buf.writeByte(3);
                  break;
               case SyncAttachmentsPayload.SessionTarget $b$4:
                  buf.writeByte(4);
                  break;
               default:
                  throw new MatchException(null, null);
            }

            return;
         }
      }, buf -> {
         int type = buf.readByte();
         switch (type) {
            case 0:
               return new SyncAttachmentsPayload.BlockEntityTarget(buf.readBlockPos());
            case 1:
               return new SyncAttachmentsPayload.ChunkTarget(buf.readChunkPos());
            case 2:
               return new SyncAttachmentsPayload.EntityTarget(buf.readVarInt());
            case 3:
               return new SyncAttachmentsPayload.LevelTarget();
            case 4:
               return new SyncAttachmentsPayload.SessionTarget();
            default:
               throw new IllegalArgumentException("Unknown target type: " + type);
         }
      });
   }
}
