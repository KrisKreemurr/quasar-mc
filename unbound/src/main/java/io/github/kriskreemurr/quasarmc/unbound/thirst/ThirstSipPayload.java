package io.github.kriskreemurr.quasarmc.unbound.thirst;

import io.github.kriskreemurr.quasarmc.unbound.QuasarUnbound;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Client → server: "I'm sipping the water I'm looking at" (the server checks it again). */
public record ThirstSipPayload() implements CustomPacketPayload {
    public static final ThirstSipPayload INSTANCE = new ThirstSipPayload();
    public static final Type<ThirstSipPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(QuasarUnbound.MODID, "thirst_sip"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ThirstSipPayload> STREAM_CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
