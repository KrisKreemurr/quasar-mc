package io.github.kriskreemurr.quasarmc.unbound.thirst;

import io.github.kriskreemurr.quasarmc.unbound.QuasarUnbound;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Server → client: the player's own thirst (0..20), and whether the current point is half drained (HUD quarters). */
public record ThirstSyncPayload(int value, boolean half) implements CustomPacketPayload {
    public static final Type<ThirstSyncPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(QuasarUnbound.MODID, "thirst"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ThirstSyncPayload> STREAM_CODEC =
            StreamCodec.composite(ByteBufCodecs.VAR_INT, ThirstSyncPayload::value, ByteBufCodecs.BOOL, ThirstSyncPayload::half, ThirstSyncPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
