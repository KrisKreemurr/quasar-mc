package io.github.kriskreemurr.quasarmc.unbound.daycycle;

import java.util.Map;
import java.util.WeakHashMap;

import io.github.kriskreemurr.quasarmc.unbound.UnboundConfig;
import io.github.kriskreemurr.quasarmc.unbound.sanity.Sanity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.CanContinueSleepingEvent;
import net.neoforged.neoforge.event.entity.player.CanPlayerSleepEvent;
import net.neoforged.neoforge.event.level.SleepFinishedTimeEvent;

/**
 * Sleep rework (overworld only; Nether/End beds still explode):
 * <ul>
 * <li>Sleep at any time of day. The "monsters nearby" check still applies, day or night.</li>
 * <li>No instant skip: sleeping fast-forwards the clock. The speed-up scales with the share of overworld players
 * asleep: {@link UnboundConfig#sleepFullSpeedPercent} (default 50%) or more gives full speed
 * ({@link UnboundConfig#sleepSecondsPerHour} real seconds per in-game hour), fewer gives part of it.</li>
 * <li>Every in-game hour asleep costs {@link UnboundConfig#sleepHungerPerHour} hunger (taken from the food bar
 * directly, not saturation) and gives {@link UnboundConfig#sleepSanityPerHour} sanity: a full food bar buys 0 to 100.</li>
 * <li>You wake the moment hunger hits 0 (and can't lie down at 0). Otherwise you sleep until you get up yourself
 * (user, Voices of the Void style: waking up is a deliberate choice, so pay attention).</li>
 * </ul>
 * Beds still set your spawn and sleeping still resets the phantom timer (both vanilla). Vanilla's own
 * "everyone woke up at morning" step is switched off by {@code SleepStatusNoSkipMixin}.
 */
public final class SleepRework {
    public static final Player.BedSleepingProblem TOO_HUNGRY =
            new Player.BedSleepingProblem(Component.literal("You're too hungry to sleep"));

    /** Hunger and sanity progress per sleeper, in fractions of a point. */
    private static final Map<ServerPlayer, float[]> PROGRESS = new WeakHashMap<>();

    private SleepRework() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(CanPlayerSleepEvent.class, SleepRework::canStart);
        NeoForge.EVENT_BUS.addListener(CanContinueSleepingEvent.class, SleepRework::canContinue);
        // in case anything else ever finishes a sleep: never jump the clock in the overworld
        NeoForge.EVENT_BUS.addListener(SleepFinishedTimeEvent.class, e -> {
            if (UnboundConfig.sleepRework && e.getLevel() instanceof ServerLevel l && l.dimension() == Level.OVERWORLD)
                e.setCanceled(true);
        });
    }

    static float fastForwardRate() {
        return (float) (DayCycle.TICKS_PER_HOUR / (UnboundConfig.sleepSecondsPerHour * 20.0));
    }

    private static boolean managed(Level level) {
        return UnboundConfig.sleepRework && !level.isClientSide() && level.dimension() == Level.OVERWORLD;
    }

    /** The bed-rule problem ("you can only sleep at night") is the one that isn't one of vanilla's fixed ones. */
    private static boolean isTimeProblem(Player.BedSleepingProblem problem) {
        return problem != null && !problem.equals(Player.BedSleepingProblem.TOO_FAR_AWAY)
                && !problem.equals(Player.BedSleepingProblem.OBSTRUCTED)
                && !problem.equals(Player.BedSleepingProblem.OTHER_PROBLEM)
                && !problem.equals(Player.BedSleepingProblem.NOT_SAFE);
    }

    private static void canStart(CanPlayerSleepEvent e) {
        ServerPlayer p = e.getEntity();
        if (!managed(p.level())) return;
        Player.BedSleepingProblem problem = e.getProblem();
        if (problem != null && !isTimeProblem(problem)) return; // too far, blocked, monsters...
        if (problem != null) {
            // vanilla skipped its monster check because it was daytime: run it ourselves
            if (!p.isCreative() && monstersNearby(p.level(), p, e.getPos())) {
                e.setProblem(Player.BedSleepingProblem.NOT_SAFE);
                return;
            }
            e.setProblem(null);
        }
        if (!p.isCreative() && p.getFoodData().getFoodLevel() <= 0) e.setProblem(TOO_HUNGRY);
    }

    /** Same box and rule as vanilla's bed check (8 blocks across, 5 up/down). */
    private static boolean monstersNearby(ServerLevel level, ServerPlayer p, BlockPos pos) {
        Vec3 c = Vec3.atBottomCenterOf(pos);
        return !level.getEntitiesOfClass(Monster.class,
                new AABB(c.x() - 8.0, c.y() - 5.0, c.z() - 8.0, c.x() + 8.0, c.y() + 5.0, c.z() + 8.0),
                m -> m.isPreventingPlayerRest(level, p)).isEmpty();
    }

    /** Vanilla kicks you out of bed when the bed rule says "not now" (daytime); keep sleeping instead. */
    private static void canContinue(CanContinueSleepingEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && managed(p.level())
                && Player.BedSleepingProblem.OTHER_PROBLEM.equals(e.getProblem())) {
            e.setContinueSleeping(true);
        }
    }

    /**
     * Once per server tick, from {@link DayCycle}: charges hunger and gives sanity for the clock ticks that just
     * passed, wakes starving sleepers, and returns how much fast-forward to apply (0 = none, 1 = full speed).
     */
    static float tick(ServerLevel ow, long time, long delta) {
        if (!UnboundConfig.sleepRework) return 0f;
        int active = 0, deep = 0;
        for (ServerPlayer p : ow.players()) {
            if (p.isSpectator()) continue;
            active++;
            if (!p.isSleeping()) {
                PROGRESS.remove(p);
                continue;
            }
            if (delta > 0 && sleepTick(p, delta)) continue; // woke up starving
            if (p.isSleepingLongEnough()) deep++;
        }
        if (active == 0 || deep == 0) return 0f;
        float share = deep / (float) active;
        float effect = Math.min(1f, share / (float) (UnboundConfig.sleepFullSpeedPercent / 100.0));
        if (ow.getServer().getTickCount() % 20 == 0) announce(ow, deep, active, effect, time);
        return effect;
    }

    /** Action-bar line for everyone in the overworld while anyone sleeps: who's asleep and how fast time runs. */
    private static void announce(ServerLevel ow, int deep, int active, float effect, long time) {
        float base = DayCycle.phaseRate(time), fast = fastForwardRate();
        float speed = fast > base ? (base + (fast - base) * effect) / base : 1f; // vs. this part of the day's speed
        Component msg = Component.literal(deep + "/" + active + " asleep \u00b7 time x" + Math.round(speed));
        for (ServerPlayer p : ow.players()) {
            if (!p.isSpectator()) p.sendOverlayMessage(msg);
        }
    }

    /** Hunger and sanity for {@code delta} clock ticks asleep. Returns true if the player woke up starving. */
    private static boolean sleepTick(ServerPlayer p, long delta) {
        float hours = delta / DayCycle.TICKS_PER_HOUR;
        float[] acc = PROGRESS.computeIfAbsent(p, k -> new float[1]);
        Sanity.add(p, (float) (hours * UnboundConfig.sleepSanityPerHour));
        if (p.isCreative()) return false;
        FoodData food = p.getFoodData();
        acc[0] += (float) (hours * UnboundConfig.sleepHungerPerHour);
        int lose = (int) acc[0];
        if (lose > 0) {
            acc[0] -= lose;
            int level = Math.max(0, food.getFoodLevel() - lose);
            food.setFoodLevel(level);
            if (food.getSaturationLevel() > level) food.setSaturation(level); // saturation can't exceed the bar
        }
        if (food.getFoodLevel() <= 0) {
            p.stopSleepInBed(false, true);
            p.sendOverlayMessage(Component.literal("You woke up starving"));
            return true;
        }
        return false;
    }
}
