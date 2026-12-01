package io.github.kriskreemurr.quasarmc.unbound.offgrid;

import io.github.kriskreemurr.quasarmc.unbound.QuasarUnbound;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Client → server: "I punched the off-grid piece at this spot". The server finds it and checks reach. */
public record OffGridBreakPayload(double x, double y, double z) implements CustomPacketPayload {
    public static final Type<OffGridBreakPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(QuasarUnbound.MODID, "offgrid_break"));
    public static final StreamCodec<RegistryFriendlyByteBuf, OffGridBreakPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.DOUBLE, OffGridBreakPayload::x,
            ByteBufCodecs.DOUBLE, OffGridBreakPayload::y,
            ByteBufCodecs.DOUBLE, OffGridBreakPayload::z,
            OffGridBreakPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
