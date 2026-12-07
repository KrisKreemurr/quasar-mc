package io.github.kriskreemurr.quasarmc.unbound.daycycle;

import java.util.Optional;

import io.github.kriskreemurr.quasarmc.unbound.UnboundConfig;
import net.minecraft.core.Holder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.clock.ServerClockManager;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.level.gamerules.GameRules;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Long days. The overworld clock still runs 24000 ticks a day (so every vanilla timeline, mob rule and the sun keep
 * working), but its speed changes per part of the day using the 26.x clock rate (synced to clients, so the sky moves
 * smoothly). The parts follow vanilla's own sky-light keyframes (data/minecraft/timeline/day.json):
 * <ul>
 * <li>Day: 133 .. 11867 (full sky light)</li>
 * <li>Dusk: 11867 .. 13670 (sky darkens; surface monsters start spawning near the end)</li>
 * <li>Night: 13670 .. 22330 (dark)</li>
 * <li>Dawn: 22330 .. 24133 (sky brightens; monsters stop spawning early, burn from 23460)</li>
 * </ul>
 * Default 26 / 4 / 26 / 4 real minutes = a one-hour day. While everyone is asleep {@link SleepRework} asks for a
 * faster rate. Only the rate changes, so a rate packet goes out 4 times a day (plus when sleep starts and stops).
 * If the mod is removed the saved rate stays: {@code /time rate minecraft:overworld 1} puts it back.
 */
public final class DayCycle {
    static final int DAY_START = 133, DUSK_START = 11867, NIGHT_START = 13670, DAWN_START = 22330;
    public static final float TICKS_PER_HOUR = 1000f;

    /** The overworld clock's total ticks last server tick; -1 before the first. */
    private static long lastTotal = -1;

    private DayCycle() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(ServerTickEvent.Post.class, e -> tick(e.getServer()));
    }

    /** Clock ticks per server tick for the part of the day at {@code time} (vanilla is 1). */
    static float phaseRate(long time) {
        if (!UnboundConfig.longDays) return 1f;
        int t = (int) Math.floorMod(time, 24000L);
        if (t >= DAY_START && t < DUSK_START) return rate(DUSK_START - DAY_START, UnboundConfig.dayMinutes);
        if (t >= DUSK_START && t < NIGHT_START) return rate(NIGHT_START - DUSK_START, UnboundConfig.duskMinutes);
        if (t >= NIGHT_START && t < DAWN_START) return rate(DAWN_START - NIGHT_START, UnboundConfig.nightMinutes);
        return rate(24000 - DAWN_START + DAY_START, UnboundConfig.dawnMinutes);
    }

    private static float rate(int clockTicks, double minutes) {
        return (float) (clockTicks / (minutes * 1200.0));
    }

    /** Daytime for sleeping purposes: the same half as Sanity's day (0..11999). */
    static boolean isDay(long time) {
        return Math.floorMod(time, 24000L) < 12000L;
    }

    static Optional<Holder<WorldClock>> overworldClock(MinecraftServer server) {
        ServerLevel ow = server.overworld();
        return ow == null ? Optional.empty() : ow.dimensionType().defaultClock();
    }

    private static void tick(MinecraftServer server) {
        if (!UnboundConfig.longDays && !UnboundConfig.sleepRework) return; // both off: leave the clock to vanilla
        ServerLevel ow = server.overworld();
        Optional<Holder<WorldClock>> clock = overworldClock(server);
        if (clock.isEmpty()) return;
        ServerClockManager clocks = server.clockManager();
        ServerClockManager.ServerClockInstance instance = clocks.getInstance(clock.get());
        long total = instance.totalTicks();

        // clock ticks that passed since last tick (a /time set jump counts as none)
        long delta = lastTotal < 0 ? 0 : total - lastTotal;
        if (delta < 0 || delta > 2000) delta = 0;
        lastTotal = total;

        boolean advancing = server.getGlobalGameRules().get(GameRules.ADVANCE_TIME);
        boolean fastForward = advancing && SleepRework.tick(ow, total, delta);

        float target = phaseRate(total);
        if (fastForward) target = Math.max(target, SleepRework.fastForwardRate());
        if (Math.abs(instance.rate() - target) > 1.0e-5f) clocks.setRate(clock.get(), target);
    }
}
