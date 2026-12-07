package io.github.kriskreemurr.quasarmc.unbound.offgrid;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.attribute.BedRule;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * Sleeping in off-grid beds (user, 2026-12-07). A bed piece has no blocks, so vanilla's sleeping code (which looks the
 * bed up by block position) is pointed at the piece instead: the player's "sleeping position" is the block cell under
 * the bed's head, and {@link #bedAt} finds the bed piece whose head is in that cell. Vanilla still does the rest
 * (night / monsters / bed rules, spawn point, the sleep counter, waking up).
 *
 * <p>Local axes of a piece (see {@link OffGrid#axes}): u = width, v = length; the head is towards +v.
 */
public final class OffGridBeds {
    private OffGridBeds() {}

    /** where the head pillow is (world x/z, y = the bed's bottom) */
    public static Vec3 headCentre(OffGridPiece p) {
        double[] a = OffGrid.axes(p.yaw());
        return new Vec3(p.x() + 0.5 * a[2], p.y(), p.z() + 0.5 * a[3]);
    }

    /** the cell under the head: the "bed position" vanilla's sleeping code works with */
    public static BlockPos headCell(OffGridPiece p) {
        Vec3 h = headCentre(p);
        return BlockPos.containing(h.x, h.y + 1e-4, h.z);
    }

    /** the grid direction closest to head-wards (vanilla needs one for range / spawn checks) */
    public static Direction headDirection(OffGridPiece p) {
        double[] a = OffGrid.axes(p.yaw());
        return Direction.getApproximateNearest(a[2], 0, a[3]);
    }

    /** the off-grid bed whose head lies in this cell, or null (nearest head to the cell centre if several) */
    public static @Nullable OffGridPiece bedAt(Level level, BlockPos cell) {
        OffGridPiece[] best = {null};
        double[] bestD = {Double.MAX_VALUE};
        OffGrid.forPieces(level, cell.getX() - 2, cell.getZ() - 2, cell.getX() + 3, cell.getZ() + 3, p -> {
            if (!OffGrid.isBed(p.state()) || !headCell(p).equals(cell)) return;
            Vec3 h = headCentre(p);
            double d = h.distanceToSqr(cell.getX() + 0.5, h.y, cell.getZ() + 0.5);
            if (d < bestD[0]) {
                bestD[0] = d;
                best[0] = p;
            }
        });
        return best[0];
    }

    /** where a sleeper's position goes: over the head pillow at mattress height (vanilla: + sleep height + 0.125) */
    public static Vec3 sleepPos(OffGridPiece p) {
        Vec3 h = headCentre(p);
        return new Vec3(h.x, p.y() + OffGrid.BED_HEIGHT + 0.125, h.z);
    }

    /** the yaw a sleeper's body lies at (vanilla's sleep rotation for the head direction) */
    public static float sleepRotation(OffGridPiece p) {
        return 90f + p.yaw();
    }

    /** the camera's yaw while asleep: looking from the pillow down the bed (vanilla: head direction's yaw - 180) */
    public static float cameraYaw(OffGridPiece p) {
        return -p.yaw() - 180f;
    }

    /** a free spot next to the bed to stand up at (sides first, then the foot end, then on top) */
    public static Optional<Vec3> standUp(Level level, OffGridPiece p, EntityType<?> type) {
        double[] a = OffGrid.axes(p.yaw());
        double ux = a[0], uz = a[1], vx = a[2], vz = a[3];
        double[][] spots = {{1.1, 0.5}, {-1.1, 0.5}, {1.1, -0.5}, {-1.1, -0.5}, {0, -1.6}, {0, 1.6}};
        var dims = type.getDimensions();
        for (int lift = 0; lift <= 1; lift++) {
            for (double[] s : spots) {
                double x = p.x() + s[0] * ux + s[1] * vx, z = p.z() + s[0] * uz + s[1] * vz;
                double y = Math.floor(p.y() + 1e-4) + lift;
                AABB box = dims.makeBoundingBox(x, y, z);
                if (level.noCollision(box) && !level.noCollision(box.move(0, -0.6, 0).setMaxY(y))) return Optional.of(new Vec3(x, y, z));
            }
        }
        Vec3 top = sleepPos(p);
        return Optional.of(new Vec3(top.x, p.y() + OffGrid.BED_HEIGHT, top.z));
    }

    /** a living entity (other than this one) already asleep in this bed */
    private static boolean occupied(ServerLevel level, BlockPos head, Player self) {
        return !level.getEntitiesOfClass(LivingEntity.class, new AABB(head).inflate(2),
                e -> e != self && e.isSleeping() && e.getSleepingPos().map(head::equals).orElse(false)).isEmpty();
    }

    /** server: the player right-clicked an off-grid piece (only beds do something) */
    static void use(ServerPlayer player, OffGridUsePayload msg) {
        if (!player.isAlive() || player.isSpectator()) return;
        double range = player.blockInteractionRange() + 2.5;
        if (player.getEyePosition().distanceToSqr(msg.x(), msg.y(), msg.z()) > range * range) return;
        ServerLevel level = player.level();
        OffGridChunkData d = OffGrid.data(level, (int) Math.floor(msg.x()) >> 4, (int) Math.floor(msg.z()) >> 4);
        if (d == null) return;
        OffGridPiece bed = null;
        for (OffGridPiece p : d.pieces()) if (p.at(msg.x(), msg.y(), msg.z())) bed = p;
        if (bed == null || !(bed.state().getBlock() instanceof BedBlock block)) return;
        BlockPos head = headCell(bed);
        BedRule rule = block.getBedRule(level, head);
        if (rule.destroyOnUse()) {
            // the Nether / End: explodes like a vanilla bed
            rule.errorMessage().ifPresent(player::sendOverlayMessage);
            OffGrid.remove(level, bed, false);
            Vec3 boom = headCentre(bed).add(0, 0.5, 0);
            level.explode(null, level.damageSources().badRespawnPointExplosion(boom), null, boom, 5.0F, true,
                    Level.ExplosionInteraction.BLOCK);
            return;
        }
        if (occupied(level, head, player)) {
            player.sendOverlayMessage(Component.translatable("block.minecraft.bed.occupied"));
            return;
        }
        BlockState headState = bed.state().setValue(BedBlock.PART, BedPart.HEAD)
                .setValue(BedBlock.FACING, headDirection(bed));
        player.startSleepInBed(block, headState, rule, head).ifLeft(problem -> {
            if (problem.message() != null) player.sendOverlayMessage(problem.message());
        });
    }

    /** server/client: put a sleeper in an off-grid bed (vanilla's startSleeping, minus the block update) */
    public static void lieDown(LivingEntity e, OffGridPiece bed, BlockPos head) {
        if (e.isPassenger()) e.stopRiding();
        Vec3 pos = sleepPos(bed);
        e.setPos(pos.x, pos.y, pos.z);
        e.setPose(Pose.SLEEPING);
        e.setSleepingPos(head);
        e.setDeltaMovement(Vec3.ZERO);
    }

    /** waking up from an off-grid bed: stand up beside it, facing it */
    public static void getUp(LivingEntity e, OffGridPiece bed) {
        Vec3 stand = standUp(e.level(), bed, e.getType()).orElse(e.position());
        Vec3 look = headCentre(bed).subtract(stand);
        float yaw = (float) net.minecraft.util.Mth.wrapDegrees(net.minecraft.util.Mth.atan2(look.z, look.x) * 180.0 / Math.PI - 90.0);
        e.setPos(stand.x, stand.y, stand.z);
        e.setYRot(yaw);
        e.setXRot(0f);
    }
}
