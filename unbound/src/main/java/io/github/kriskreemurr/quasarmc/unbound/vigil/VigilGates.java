package io.github.kriskreemurr.quasarmc.unbound.vigil;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.level.PistonEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;

import java.util.ArrayList;
import java.util.List;

/** Server-side list of awake gates and the hooks that protect their blocks. */
public final class VigilGates {
    private static final List<VigilEyeBlockEntity> GATES = new ArrayList<>();

    private VigilGates() {}

    static synchronized void add(VigilEyeBlockEntity g) { if (!GATES.contains(g)) GATES.add(g); }
    static synchronized void remove(VigilEyeBlockEntity g) { GATES.remove(g); }

    static synchronized VigilEyeBlockEntity guarding(Level level, BlockPos p) {
        for (VigilEyeBlockEntity g : GATES) {
            if (g.getLevel() == level && !g.isRemoved() && g.guards(p)) return g;
        }
        return null;
    }

    /** a ghost touching an awake gate's opening comes back through it */
    public static synchronized void tryRevive(net.minecraft.server.level.ServerPlayer p) {
        for (VigilEyeBlockEntity g : GATES) {
            if (g.getLevel() != p.level() || g.isRemoved() || !g.isActive()) continue;
            if (g.getBlockPos().distSqr(p.blockPosition()) > 16 * 16) continue;
            if (g.portalBox().intersects(p.getBoundingBox())) { g.revive(p); return; }
        }
    }

    public static void register(IEventBus gameBus) {
        gameBus.addListener(BreakBlockEvent.class, e -> {
            if (!(e.getLevel() instanceof Level level) || level.isClientSide()) return;
            VigilEyeBlockEntity g = guarding(level, e.getPos());
            if (g == null) return;
            if (e.getPlayer() != null && e.getPlayer().isCreative()) {
                g.onCreativeEdit(e.getPos());
                return;
            }
            e.setCanceled(true);
            if (e.getPlayer() != null) g.onBroken(e.getPos(), e.getPlayer());
        });
        gameBus.addListener(ExplosionEvent.Detonate.class, e -> {
            if (e.getLevel().isClientSide()) return;
            e.getAffectedBlocks().removeIf(p -> guarding(e.getLevel(), p) != null);
        });
        gameBus.addListener(PistonEvent.Pre.class, e -> {
            if (!(e.getLevel() instanceof Level level) || level.isClientSide()) return;
            var helper = e.getStructureHelper();
            if (helper == null || !helper.resolve()) return;
            for (BlockPos p : helper.getToPush()) if (guarding(level, p) != null) { e.setCanceled(true); return; }
            for (BlockPos p : helper.getToDestroy()) if (guarding(level, p) != null) { e.setCanceled(true); return; }
        });
    }
}
