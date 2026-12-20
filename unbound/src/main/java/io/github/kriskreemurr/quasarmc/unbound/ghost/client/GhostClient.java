package io.github.kriskreemurr.quasarmc.unbound.ghost.client;

import io.github.kriskreemurr.quasarmc.unbound.ghost.Ghosts;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

import java.util.function.IntPredicate;

/** Client side of ghosts: who is a ghost (for rendering), the low float, and telling Figura to step aside. */
public final class GhostClient {
    /** how high a ghost may float above the ground or water */
    public static final double HOVER = 3.0;

    private GhostClient() {}

    public static boolean isGhostId(int id) {
        Level level = Minecraft.getInstance().level;
        if (level == null) return false;
        Entity e = level.getEntity(id);
        return e != null && Ghosts.isGhost(e);
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, e -> hover());
        // ghosts always use the pack's ghost look, so Figura doesn't draw its avatar for them (see quasar-figura)
        try {
            Class<?> c = Class.forName("org.figuramc.figura.quasar.QuasarRenderPasses");
            c.getField("quasarGhost").set(null, (IntPredicate) GhostClient::isGhostId);
        } catch (Throwable ignored) {
            // Figura absent or older fork
        }
    }

    private static void hover() {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null || !Ghosts.isGhost(p)) return;
        double h = heightAboveGround(p);
        Vec3 v = p.getDeltaMovement();
        if (h > HOVER + 0.5) p.setDeltaMovement(v.x, Math.min(v.y, -0.22), v.z);
        else if (h > HOVER && v.y > 0) p.setDeltaMovement(v.x, 0, v.z);
    }

    private static double heightAboveGround(LocalPlayer p) {
        Level level = p.level();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        double y0 = p.getY();
        for (int i = 0; i <= 6; i++) {
            m.set(p.getBlockX(), (int) Math.floor(y0) - i, p.getBlockZ());
            BlockState s = level.getBlockState(m);
            if (!s.getFluidState().isEmpty()) return y0 - (m.getY() + 1);
            if (!s.getCollisionShape(level, m).isEmpty()) return y0 - (m.getY() + s.getCollisionShape(level, m).max(net.minecraft.core.Direction.Axis.Y));
        }
        return 99;
    }
}
