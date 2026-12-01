package io.github.kriskreemurr.quasarmc.unbound.offgrid;

import com.mojang.serialization.MapCodec;
import java.util.ArrayList;
import java.util.List;

/** The off-grid pieces whose centres are in one chunk. Immutable: every change makes a new one (safe to read anywhere). */
public record OffGridChunkData(List<OffGridPiece> pieces) {
    public static final OffGridChunkData EMPTY = new OffGridChunkData(List.of());
    public static final MapCodec<OffGridChunkData> CODEC =
            OffGridPiece.CODEC.listOf().fieldOf("pieces").xmap(OffGridChunkData::new, OffGridChunkData::pieces);

    public OffGridChunkData {
        pieces = List.copyOf(pieces);
    }

    public boolean isEmpty() {
        return pieces.isEmpty();
    }

    public OffGridChunkData with(OffGridPiece p) {
        List<OffGridPiece> l = new ArrayList<>(pieces);
        l.add(p);
        return new OffGridChunkData(l);
    }

    public OffGridChunkData without(OffGridPiece p) {
        List<OffGridPiece> l = new ArrayList<>(pieces);
        l.remove(p);
        return new OffGridChunkData(l);
    }
}
