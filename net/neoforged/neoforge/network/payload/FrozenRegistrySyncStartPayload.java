package net.neoforged.neoforge.network.payload;

import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.ApiStatus.Internal;

@Internal
public record FrozenRegistrySyncStartPayload(List<Identifier> toAccess) implements CustomPacketPayload {
   public static final Type<FrozenRegistrySyncStartPayload> TYPE = new Type(Identifier.fromNamespaceAndPath("neoforge", "frozen_registry_sync_start"));
   public static final StreamCodec<FriendlyByteBuf, FrozenRegistrySyncStartPayload> STREAM_CODEC = StreamCodec.composite(
      Identifier.STREAM_CODEC.apply(ByteBufCodecs.list()), FrozenRegistrySyncStartPayload::toAccess, FrozenRegistrySyncStartPayload::new
   );

   public Type<FrozenRegistrySyncStartPayload> type() {
      return TYPE;
   }
}
