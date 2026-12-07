package io.github.kriskreemurr.quasarmc.core.world;

import io.github.kriskreemurr.quasarmc.core.QuasarMCCore;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.border.WorldBorder;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

/**
 * Quasar MC world size: the playable world ends 1,000,000 blocks from 0,0
 * (a square 2,000,000 blocks across), instead of vanilla's 30,000,000.
 *
 * Why: everything past the border is reserved as storage space for moving and
 * rotated builds (trains, contraptions, off-grid frames — the "shipyard" plan).
 * 1M is still far more world than anyone explores, and the storage area left over
 * (about 14 trillion chunks) is effectively endless. Storage should start just past
 * the border and fill outward, far from the ~16M range where Java's floats get jittery.
 *
 * Rules:
 * - Only ever SHRINKS a border that is bigger than ours. A world that already has a
 *   smaller border (set by hand with /worldborder) is left alone.
 * - The Nether uses the same limit scaled by its coordinate scale (1M / 8 = 125k),
 *   so a Nether portal can never lead past the Overworld border. If the game already
 *   derives the Nether border from the Overworld, it will already be small enough
 *   and is skipped.
 * - The centre is moved to 0,0 only when we actually shrink the border.
 */
public final class QuasarWorldBorder {
    /** Blocks from 0,0 to the border in the Overworld. */
    public static final double RADIUS = 1_000_000.0;

    private QuasarWorldBorder() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(QuasarWorldBorder::onServerStarted);
    }

    private static void onServerStarted(ServerStartedEvent event) {
        for (ServerLevel level : event.getServer().getAllLevels()) {
            apply(level);
        }
    }

    private static void apply(ServerLevel level) {
        double scale = level.dimensionType().coordinateScale();
        if (!(scale > 0.0)) {
            scale = 1.0;
        }
        double diameter = (RADIUS * 2.0) / scale;

        WorldBorder border = level.getWorldBorder();
        double current = border.getSize();
        if (current <= diameter + 0.5) {
            return; // already ours or smaller: leave it
        }

        border.setCenter(0.0, 0.0);
        border.setSize(diameter);
        QuasarMCCore.LOGGER.info("[Quasar MC] World border for {} set to {} blocks across (was {})",
            level.dimension().identifier(), (long) diameter, (long) current);
    }
}
