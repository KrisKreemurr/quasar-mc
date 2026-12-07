package io.github.kriskreemurr.quasarmc.unbound.offgrid;

import io.github.kriskreemurr.quasarmc.unbound.QuasarUnbound;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Client → server: "I right-clicked the off-grid piece at this spot" (beds: sleep). The server finds it and checks reach. */
public record OffGridUsePayload(double x, double y, double z) implements CustomPacketPayload {
    public static final Type<OffGridUsePayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(QuasarUnbound.MODID, "offgrid_use"));
    public static final StreamCodec<RegistryFriendlyByteBuf, OffGridUsePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.DOUBLE, OffGridUsePayload::x,
            ByteBufCodecs.DOUBLE, OffGridUsePayload::y,
            ByteBufCodecs.DOUBLE, OffGridUsePayload::z,
            OffGridUsePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
