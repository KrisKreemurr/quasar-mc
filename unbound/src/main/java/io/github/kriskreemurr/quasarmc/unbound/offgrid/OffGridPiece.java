package io.github.kriskreemurr.quasarmc.unbound.offgrid;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * One off-grid piece (for now: a carpet). World position = centre of its bottom face; yaw in degrees (see
 * {@link OffGrid#axes}). Stored in the chunk that holds its centre.
 */
public record OffGridPiece(BlockState state, double x, double y, double z, float yaw) {
    public static final Codec<OffGridPiece> CODEC = RecordCodecBuilder.create(i -> i.group(
            BlockState.CODEC.fieldOf("block").forGetter(OffGridPiece::state),
            Codec.DOUBLE.fieldOf("x").forGetter(OffGridPiece::x),
            Codec.DOUBLE.fieldOf("y").forGetter(OffGridPiece::y),
            Codec.DOUBLE.fieldOf("z").forGetter(OffGridPiece::z),
            Codec.FLOAT.fieldOf("yaw").forGetter(OffGridPiece::yaw)
    ).apply(i, OffGridPiece::new));

    /** the block cell its centre sits in (where it is meshed, lit and stored) */
    public BlockPos cell() {
        return BlockPos.containing(x, y + 1e-4, z);
    }

    /** box around the turned square */
    public AABB box() {
        double r = Math.toRadians(yaw);
        double half = OffGrid.HALF * (Math.abs(Math.cos(r)) + Math.abs(Math.sin(r)));
        return new AABB(x - half, y, z - half, x + half, y + OffGrid.HEIGHT, z + half);
    }

    /** same spot (for finding it again from a network message) */
    public boolean at(double px, double py, double pz) {
        return Math.abs(px - x) < 1e-3 && Math.abs(py - y) < 1e-3 && Math.abs(pz - z) < 1e-3;
    }

    void write(FriendlyByteBuf buf) {
        buf.writeVarInt(Block.getId(state));
        buf.writeDouble(x);
        buf.writeDouble(y);
        buf.writeDouble(z);
        buf.writeFloat(yaw);
    }

    static OffGridPiece read(FriendlyByteBuf buf) {
        return new OffGridPiece(Block.stateById(buf.readVarInt()), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readFloat());
    }
}
