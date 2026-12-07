package io.github.kriskreemurr.quasarmc.unbound.daycycle;

import io.github.kriskreemurr.quasarmc.unbound.UnboundConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.MoonPhase;
import net.minecraft.world.level.dimension.DimensionType;

/**
 * Moon phases matter (user, 2026-12-07). Vanilla nights are the same whatever the moon: sky light counts as 4 outside.
 * Here a full moon keeps vanilla's 4 and looks brighter; a new moon is light 0 outside (sanity's darkness drain, a few
 * more monster spawns) and looks nearly black. Phases in between scale smoothly.
 */
public final class MoonNights {
    private MoonNights() {}

    /** 1 at full moon … 0 at new moon (vanilla's per-phase moon brightness) */
    public static float moonBrightness(Level level) {
        MoonPhase phase = level.environmentAttributes().getValue(EnvironmentAttributes.MOON_PHASE, BlockPos.ZERO);
        return DimensionType.MOON_BRIGHTNESS_PER_PHASE[phase.index()];
    }

    /**
     * Gameplay: extra sky darkening on top of vanilla's (0 … 11). A dark moon removes up to the 4 levels vanilla
     * leaves at night, in proportion to how dark the sky already is (so dusk and dawn ease in).
     */
    public static int extraDarken(Level level, int vanillaDarken) {
        if (!UnboundConfig.moonPhases || level.dimensionType().hasFixedTime() || vanillaDarken <= 0) return 0;
        float night = Math.min(1f, vanillaDarken / 11f);
        return Math.round((1f - moonBrightness(level)) * 4f * night);
    }

    /** how much it is night by the sun's height (0 = day … 1 = night), for the look */
    public static float nightAmount(Level level) {
        double t = Math.floorMod(level.getDefaultClockTime(), 24000L) / 24000.0;
        float elev = (float) Math.sin(t * Math.PI * 2.0);
        float x = Math.max(0f, Math.min(1f, (elev + 0.15f) / 0.2f)); // 1 at elevation +0.05, 0 at -0.15
        float day = x * x * (3f - 2f * x);
        return 1f - day;
    }

    /** Look: multiplier for the sky light factor. Full moon 1.35 (brighter nights), new moon 0.25 (nearly black). */
    public static float skyFactorScale(Level level) {
        if (!UnboundConfig.moonPhases || level.dimensionType().hasFixedTime()) return 1f;
        float night = nightAmount(level);
        if (night <= 0f) return 1f;
        float moon = 0.25f + (1.35f - 0.25f) * moonBrightness(level);
        return 1f + (moon - 1f) * night;
    }
}
