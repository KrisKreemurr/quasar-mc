package io.github.kriskreemurr.quasarmc.unbound;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import net.neoforged.fml.loading.FMLPaths;

/**
 * Quasar Unbound settings, saved to config/quasarmc_unbound.properties (server side: the host's file decides).
 * Read once at startup; edit the file and restart to change them.
 */
public final class UnboundConfig {
    /** Long days: the overworld clock follows the minutes below instead of vanilla's 20-minute day. */
    public static boolean longDays = true;
    /** Real minutes for each part of the day. Default 26 / 4 / 26 / 4 = one hour, 30 min light and 30 min dark. */
    public static double dayMinutes = 26, duskMinutes = 4, nightMinutes = 26, dawnMinutes = 4;

    /** Sleep rework: sleep any time, sleeping fast-forwards the clock, costs hunger and restores sanity. */
    public static boolean sleepRework = true;
    /** Real seconds one in-game hour takes while everyone is asleep. */
    public static double sleepSecondsPerHour = 3;
    /** Hunger points (half drumsticks) lost per in-game hour slept. */
    public static double sleepHungerPerHour = 2;
    /** Sanity gained per in-game hour slept (full bar is 100). */
    public static double sleepSanityPerHour = 10;
    /**
     * Share of overworld players (spectators don't count) that must be asleep for full fast-forward speed.
     * Fewer sleepers speed time up partly: with 50, a quarter of players asleep gives half the speed-up.
     */
    public static double sleepFullSpeedPercent = 50;

    /** Moon phases matter: full-moon nights brighter, new-moon nights light 0 outside and nearly black. */
    public static boolean moonPhases = true;

    private UnboundConfig() {}

    private static Path file() {
        return FMLPaths.CONFIGDIR.get().resolve("quasarmc_unbound.properties");
    }

    public static void load() {
        Path f = file();
        if (Files.exists(f)) {
            Properties p = new Properties();
            try (Reader r = Files.newBufferedReader(f)) {
                p.load(r);
                longDays = bool(p, "longDays", longDays);
                dayMinutes = num(p, "dayMinutes", dayMinutes, 0.5, 600);
                duskMinutes = num(p, "duskMinutes", duskMinutes, 0.1, 120);
                nightMinutes = num(p, "nightMinutes", nightMinutes, 0.5, 600);
                dawnMinutes = num(p, "dawnMinutes", dawnMinutes, 0.1, 120);
                sleepRework = bool(p, "sleepRework", sleepRework);
                sleepSecondsPerHour = num(p, "sleepSecondsPerHour", sleepSecondsPerHour, 0.25, 150);
                sleepHungerPerHour = num(p, "sleepHungerPerHour", sleepHungerPerHour, 0, 20);
                sleepSanityPerHour = num(p, "sleepSanityPerHour", sleepSanityPerHour, 0, 100);
                sleepFullSpeedPercent = num(p, "sleepFullSpeedPercent", sleepFullSpeedPercent, 1, 100);
                moonPhases = bool(p, "moonPhases", moonPhases);
            } catch (Exception e) {
                QuasarUnbound.LOGGER.warn("Couldn't read {}, using defaults", f, e);
            }
        }
        save(); // writes defaults for any missing key
    }

    private static void save() {
        Properties p = new Properties();
        p.setProperty("longDays", Boolean.toString(longDays));
        p.setProperty("dayMinutes", Double.toString(dayMinutes));
        p.setProperty("duskMinutes", Double.toString(duskMinutes));
        p.setProperty("nightMinutes", Double.toString(nightMinutes));
        p.setProperty("dawnMinutes", Double.toString(dawnMinutes));
        p.setProperty("sleepRework", Boolean.toString(sleepRework));
        p.setProperty("sleepSecondsPerHour", Double.toString(sleepSecondsPerHour));
        p.setProperty("sleepHungerPerHour", Double.toString(sleepHungerPerHour));
        p.setProperty("sleepSanityPerHour", Double.toString(sleepSanityPerHour));
        p.setProperty("sleepFullSpeedPercent", Double.toString(sleepFullSpeedPercent));
        p.setProperty("moonPhases", Boolean.toString(moonPhases));
        try (Writer w = Files.newBufferedWriter(file())) {
            p.store(w, "Quasar Unbound settings (restart to apply). Day parts are real minutes; "
                    + "sleep numbers are per in-game hour (1/24 of a day).");
        } catch (Exception e) {
            QuasarUnbound.LOGGER.warn("Couldn't write {}", file(), e);
        }
    }

    private static boolean bool(Properties p, String key, boolean def) {
        String v = p.getProperty(key);
        return v == null ? def : Boolean.parseBoolean(v.trim());
    }

    private static double num(Properties p, String key, double def, double min, double max) {
        try {
            String v = p.getProperty(key);
            return v == null ? def : Math.max(min, Math.min(max, Double.parseDouble(v.trim())));
        } catch (NumberFormatException e) {
            return def;
        }
    }
}
