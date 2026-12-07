package io.github.kriskreemurr.quasarmc.unbound.mixin;

import io.github.kriskreemurr.quasarmc.unbound.offgrid.OffGridBeds;
import io.github.kriskreemurr.quasarmc.unbound.offgrid.OffGridPiece;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.block.AbstractBedBlock;
import net.minecraft.world.level.block.BedBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

/** Respawning at an off-grid bed: the spawn point is the cell under its head; stand up beside it. */
@Mixin(ServerPlayer.class)
public abstract class OffGridBedRespawnMixin {
    @Inject(method = "findRespawnAndUseSpawnBlock", at = @At("HEAD"), cancellable = true)
    private static void quasar$respawnAtOffGridBed(ServerLevel level, ServerPlayer.RespawnConfig config, boolean consume,
                                                    CallbackInfoReturnable<Optional<ServerPlayer.RespawnPosAngle>> cir) {
        BlockPos pos = config.respawnData().pos();
        level.getChunk(pos); // load it (and its off-grid pieces)
        if (level.getBlockState(pos).getBlock() instanceof AbstractBedBlock) return;
        OffGridPiece bed = OffGridBeds.bedAt(level, pos);
        if (bed == null || !(bed.state().getBlock() instanceof BedBlock block)) return;
        if (!block.getBedRule(level, pos).canSetSpawn(level)) return;
        cir.setReturnValue(OffGridBeds.standUp(level, bed, EntityTypes.PLAYER)
                .map(p -> ServerPlayer.RespawnPosAngle.of(p, pos, 0.0F)));
    }
}
