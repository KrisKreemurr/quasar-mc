package net.neoforged.neoforge.network.payload;

import java.util.Set;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.ApiStatus.Internal;

@Internal
public record MinecraftRegisterPayload(Set<Identifier> newChannels) implements CustomPacketPayload {
   public static final Identifier ID = Identifier.withDefaultNamespace("register");
   public static final Type<MinecraftRegisterPayload> TYPE = new Type(ID);
   public static final StreamCodec<FriendlyByteBuf, MinecraftRegisterPayload> STREAM_CODEC = DinnerboneProtocolUtils.CHANNELS_CODEC
      .map(MinecraftRegisterPayload::new, MinecraftRegisterPayload::newChannels);

   public Type<MinecraftRegisterPayload> type() {
      return TYPE;
   }
}
