package net.neoforged.neoforge.network.payload;

import java.util.Set;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.ApiStatus.Internal;

@Internal
public record MinecraftUnregisterPayload(Set<Identifier> forgottenChannels) implements CustomPacketPayload {
   public static final Identifier ID = Identifier.withDefaultNamespace("unregister");
   public static final Type<MinecraftUnregisterPayload> TYPE = new Type(ID);
   public static final StreamCodec<FriendlyByteBuf, MinecraftUnregisterPayload> STREAM_CODEC = DinnerboneProtocolUtils.CHANNELS_CODEC
      .map(MinecraftUnregisterPayload::new, MinecraftUnregisterPayload::forgottenChannels);

   public Type<MinecraftUnregisterPayload> type() {
      return TYPE;
   }
}
