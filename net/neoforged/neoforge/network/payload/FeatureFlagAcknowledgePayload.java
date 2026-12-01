package net.neoforged.neoforge.network.payload;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.ApiStatus.Internal;

@Internal
public final class FeatureFlagAcknowledgePayload implements CustomPacketPayload {
   public static final Type<FeatureFlagAcknowledgePayload> TYPE = new Type(Identifier.fromNamespaceAndPath("neoforge", "feature_flags_ack"));
   public static final FeatureFlagAcknowledgePayload INSTANCE = new FeatureFlagAcknowledgePayload();
   public static final StreamCodec<ByteBuf, FeatureFlagAcknowledgePayload> STREAM_CODEC = StreamCodec.unit(INSTANCE);

   private FeatureFlagAcknowledgePayload() {
   }

   public Type<FeatureFlagAcknowledgePayload> type() {
      return TYPE;
   }
}
