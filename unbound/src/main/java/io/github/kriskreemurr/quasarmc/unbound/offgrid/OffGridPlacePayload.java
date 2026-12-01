package io.github.kriskreemurr.quasarmc.unbound.offgrid;

import io.github.kriskreemurr.quasarmc.unbound.QuasarUnbound;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Client → server: "place the carpet in my main hand off-grid here". The server re-checks everything. */
public record OffGridPlacePayload(double x, double y, double z, float yaw) implements CustomPacketPayload {
    public static final Type<OffGridPlacePayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(QuasarUnbound.MODID, "offgrid_place"));
    public static final StreamCodec<RegistryFriendlyByteBuf, OffGridPlacePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.DOUBLE, OffGridPlacePayload::x,
            ByteBufCodecs.DOUBLE, OffGridPlacePayload::y,
            ByteBufCodecs.DOUBLE, OffGridPlacePayload::z,
            ByteBufCodecs.FLOAT, OffGridPlacePayload::yaw,
            OffGridPlacePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
