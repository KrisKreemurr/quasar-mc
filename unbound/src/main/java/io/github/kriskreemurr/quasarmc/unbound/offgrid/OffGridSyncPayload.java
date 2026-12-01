package io.github.kriskreemurr.quasarmc.unbound.offgrid;

import io.github.kriskreemurr.quasarmc.unbound.QuasarUnbound;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Server → client: all off-grid pieces of one chunk. Our own message instead of NeoForge's attachment sync: on 26.3 the
 * attachment sync for a newly sent chunk can arrive before the chunk itself and gets thrown away ("Received synced
 * attachments from unknown chunk"), which left carpets invisible after a relog. The client keeps a message for a chunk
 * it doesn't have yet and applies it when the chunk loads.
 */
public record OffGridSyncPayload(int cx, int cz, List<OffGridPiece> pieces) implements CustomPacketPayload {
    public static final Type<OffGridSyncPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(QuasarUnbound.MODID, "offgrid_sync"));
    public static final StreamCodec<RegistryFriendlyByteBuf, OffGridSyncPayload> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeVarInt(p.cx());
                buf.writeVarInt(p.cz());
                buf.writeVarInt(p.pieces().size());
                for (OffGridPiece piece : p.pieces()) piece.write(buf);
            },
            buf -> {
                int cx = buf.readVarInt(), cz = buf.readVarInt(), n = buf.readVarInt();
                List<OffGridPiece> list = new ArrayList<>(n);
                for (int i = 0; i < n; i++) list.add(OffGridPiece.read(buf));
                return new OffGridSyncPayload(cx, cz, list);
            });

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
