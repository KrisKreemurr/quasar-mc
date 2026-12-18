package io.github.kriskreemurr.quasarmc.quasium;

import net.neoforged.fml.loading.FMLPaths;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Quasium settings, saved to config/quasarmc_quasium.properties. */
public final class QuasiumConfig {
    /** Skip chunk faces that point away from the camera. Takes effect on the next frame. */
    public static volatile boolean faceCulling = true;
    /** interior leaves (all six neighbours leaves or solid) block the view in the section visibility graph */
    public static volatile boolean leafOcclusion = true;
    /** frames slower than this (ms) get logged with what the render thread was doing; 0 = off */
    public static volatile int hitchLogMs = 50;

    /** Far entities rebuild their animation/pose fewer times per second. */
    public static volatile boolean entityLod = true;

    /** Entities blend light between blocks and ease over time instead of snapping between light levels. */
    public static volatile boolean smoothEntityLight = true;

    /** Terrain block light falls off by straight-line distance (round, no rings) instead of vanilla's diamond. */
    public static volatile boolean roundLight = true;

    /** Dynamic lights (held torches etc.): 0 off, 1 eco (~2 moves/s), 2 balanced (~5/s), 3 smooth (every block). */
    public static volatile int dynamicLights = 3;

    /** Block light takes the color of its source (needs Quasar Meshelium). */
    public static volatile boolean coloredLight = true;

    /** Quasar Horizons: draw far LODs from a rarely-refreshed 360° panorama instead of every frame. */
    public static volatile boolean lodPanorama = false;
    /** Quasar Horizons: distance (blocks) where the panorama takes over from live LOD drawing. */
    public static volatile int panoramaStart = 512;
    public static final int[] PANORAMA_STARTS = {256, 512, 768, 1024, 1536, 2048};

    /** Player shadows (sharp sun shadows cast by players). */
    public static volatile boolean playerShadows = true;
    /** Block shadows (terrain and trees cast sun shadows; full blocks and leaves for now). */
    public static volatile boolean blockShadows = true;
    /** Entity shadows: mobs, vehicles and Create contraptions (trains) cast sun shadows near you. */
    public static volatile boolean entityShadows = true;
    /** Avatar impostors: players past the nearest maxFullAvatars (or past 16 blocks) become cards. */
    public static volatile boolean avatarImpostors = true;
    /** Other players drawn as full avatars, nearest first, within 16 blocks (0-32); you are never a card. */
    public static volatile int maxFullAvatars = 8; // user 2026-12-14: 8 "just generally better" than 16
    /** Particles hidden behind terrain aren't drawn (config file only: particleCulling=false turns it off). */
    public static volatile boolean particleCulling = true;
    /** Mobs built once per game tick and drawn from a GPU copy in between (config file: mobMeshes=false turns it off). */
    public static volatile boolean mobMeshes = true;
    /** How far block shadows reach, in chunks: 2 / 4 (near map only) or 8 / 16 (plus a coarse far cascade). */
    public static volatile int shadowDistance = 8;
    /** lit-shadows-1: sun shadows evaluated in the terrain shader (only sunlight dims) instead of a pass over the picture. */
    public static volatile boolean litShadows = true; // user 2026-12-15: "lit should be the default"
    /** Character shadow map size (pixels across the 4.5 blocks around each nearby player): 512 / 1024 / 2048. */
    public static volatile int characterShadowSize = 1024; // user 2026-12-15: 1024 "looks most normal", 2048 shows new artifacts
    /** Debug: Lit avatars show what shades each pixel (red players, green terrain, blue turned away). Not saved. */
    public static volatile boolean shadowDebug = false;
    /** ambient-occlusion-1: screen-space AO over the main view (creases and corners darken). On by default. */
    public static volatile boolean ambientOcclusion = true; // user 2026-12-15: ~0.03 ms standing still, "basically free"
    public static final int[] CHARACTER_SHADOW_SIZES = {512, 1024, 2048};
    public static final int[] SHADOW_DISTANCES = {2, 4, 8, 16};
    /** Players are shadowed by players too (themselves included). Off: player shadows land on the world only. */
    public static volatile boolean selfShadows = false;
    /** Players standing in the shade of terrain, trees and roofs are darkened (never by their own shadow). */
    public static volatile boolean playersInShade = true;
    /** Players' shadows on players (their own and each other's), from a sharp shadow map that follows each player. */
    public static volatile boolean characterShadows = true;
    /** self-shadow-toggle-1: a body's own character shadow (arms on the chest, hair on the back). Off keeps the
     *  shadows other players cast on it. Lit avatars only. */
    public static volatile boolean characterSelfShadows = true;
    /** quasar-fp-1: draw your own body in first person (our first person; off while the FirstPerson mod is installed) */
    public static volatile boolean firstPersonBody = true;
    /** quasar-fp-2b: how far the head (and eye) tilts down / up before the view turns on its own (degrees) */
    public static volatile float firstPersonTiltDown = 45f, firstPersonTiltUp = 55f;
    /** Smooth camera (Voices of the Void style): 0 off, 1 snappy, 2 smooth. */
    public static volatile int smoothCamera = 1;
    /** Vanilla background music (menus, overworld, Nether...). Off: music only comes from jukeboxes/discs. Config file only. */
    public static volatile boolean backgroundMusic = false;
    /** Jukebox songs play through an "old speaker" band-pass filter. Config file only. */
    public static volatile boolean jukeboxFilter = true;

    /** NVIDIA DLSS Frame Generation: 0 off, 1 = 2x, 2 = 3x, 3 = 4x (3x/4x need an RTX 50; clamped to what the GPU can).
     * Switching it on the first time needs a restart: Streamline has to be in place before Vulkan starts. */
    public static volatile int frameGen = 0;

    /** Colour grading (percent). Saturation 0..200 (100 = unchanged), contrast 50..150 (100 = unchanged),
     * whiteness 0..100 (50 = unchanged; higher = bright colours reach white sooner). */
    public static volatile int saturation = 150;
    public static volatile int contrast = 100;
    public static volatile int whiteness = 40;

    private QuasiumConfig() {}

    private static Path file() {
        return FMLPaths.CONFIGDIR.get().resolve("quasarmc_quasium.properties");
    }

    /** Pass the settings that other Quasar mods read (Quasar Horizons) through system properties. */
    public static void apply() {
        System.setProperty("quasarhorizons.panorama", Boolean.toString(lodPanorama));
        System.setProperty("quasarhorizons.panoramaStart", Integer.toString(panoramaStart));
    }

    public static void load() {
        Path f = file();
        if (!Files.exists(f)) {
            save();
            apply();
            return;
        }
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(f)) {
            p.load(r);
            faceCulling = Boolean.parseBoolean(p.getProperty("faceCulling", "true"));
            leafOcclusion = Boolean.parseBoolean(p.getProperty("leafOcclusion", "true"));
            try { hitchLogMs = Integer.parseInt(p.getProperty("hitchLogMs", "50").trim()); } catch (NumberFormatException e) { hitchLogMs = 50; }
            entityLod = Boolean.parseBoolean(p.getProperty("entityLod", "true"));
            smoothEntityLight = Boolean.parseBoolean(p.getProperty("smoothEntityLight", "true"));
            roundLight = Boolean.parseBoolean(p.getProperty("roundLight", "true"));
            dynamicLights = clamp(Integer.parseInt(p.getProperty("dynamicLights", "3")), 0, 3);
            coloredLight = Boolean.parseBoolean(p.getProperty("coloredLight", "true"));
            lodPanorama = Boolean.parseBoolean(p.getProperty("lodPanorama", "false"));
            panoramaStart = Integer.parseInt(p.getProperty("panoramaStart", "512"));
            // older configs stored 0 / 16 / 32
            String ps = p.getProperty("playerShadows", "true");
            playerShadows = !(ps.equals("false") || ps.equals("0"));
            blockShadows = Boolean.parseBoolean(p.getProperty("blockShadows", "true"));
            entityShadows = Boolean.parseBoolean(p.getProperty("entityShadows", "true"));
            avatarImpostors = Boolean.parseBoolean(p.getProperty("avatarImpostors", "true"));
            try { maxFullAvatars = Math.max(0, Math.min(32, Integer.parseInt(p.getProperty("maxFullAvatars", "8").trim()))); } catch (NumberFormatException ignored) { maxFullAvatars = 8; }
            particleCulling = Boolean.parseBoolean(p.getProperty("particleCulling", "true"));
            mobMeshes = Boolean.parseBoolean(p.getProperty("mobMeshes", "true"));
            litShadows = Boolean.parseBoolean(p.getProperty("litShadows", "true"));
            ambientOcclusion = Boolean.parseBoolean(p.getProperty("ambientOcclusion", "true"));
            try {
                int cs = Integer.parseInt(p.getProperty("characterShadowSize", "1024").trim());
                characterShadowSize = cs >= 2048 ? 2048 : cs >= 1024 ? 1024 : 512;
            } catch (NumberFormatException ignored) { characterShadowSize = 1024; }
            shadowDistance = Integer.parseInt(p.getProperty("shadowDistance", "8"));
            if (java.util.Arrays.stream(SHADOW_DISTANCES).noneMatch(d -> d == shadowDistance)) shadowDistance = 8;
            smoothCamera = clamp(Integer.parseInt(p.getProperty("smoothCamera", "1")), 0, 2);
            selfShadows = Boolean.parseBoolean(p.getProperty("selfShadows", "false"));
            playersInShade = Boolean.parseBoolean(p.getProperty("playersInShade", "true"));
            characterShadows = Boolean.parseBoolean(p.getProperty("characterShadows", "true"));
            characterSelfShadows = Boolean.parseBoolean(p.getProperty("characterSelfShadows", "true"));
            firstPersonBody = Boolean.parseBoolean(p.getProperty("firstPersonBody", "true"));
            try {
                firstPersonTiltDown = Float.parseFloat(p.getProperty("firstPersonTiltDown", "45"));
                firstPersonTiltUp = Float.parseFloat(p.getProperty("firstPersonTiltUp", "55"));
            } catch (NumberFormatException ignored) { }
            backgroundMusic = Boolean.parseBoolean(p.getProperty("backgroundMusic", "false"));
            jukeboxFilter = Boolean.parseBoolean(p.getProperty("jukeboxFilter", "true"));
            saturation = clamp(Integer.parseInt(p.getProperty("saturation", "150")), 0, 200);
            contrast = clamp(Integer.parseInt(p.getProperty("contrast", "100")), 50, 150);
            whiteness = clamp(Integer.parseInt(p.getProperty("whiteness", "40")), 0, 100);
            frameGen = clamp(Integer.parseInt(p.getProperty("frameGen", "0").trim()), 0, 3);
        } catch (Exception e) {
            Quasium.LOGGER.warn("Could not read Quasium config, using defaults", e);
        }
        apply();
    }

    public static void save() {
        apply();
        Properties p = new Properties();
        p.setProperty("faceCulling", Boolean.toString(faceCulling));
        p.setProperty("leafOcclusion", Boolean.toString(leafOcclusion));
        p.setProperty("hitchLogMs", Integer.toString(hitchLogMs));
        p.setProperty("entityLod", Boolean.toString(entityLod));
        p.setProperty("smoothEntityLight", Boolean.toString(smoothEntityLight));
        p.setProperty("roundLight", Boolean.toString(roundLight));
        p.setProperty("dynamicLights", Integer.toString(dynamicLights));
        p.setProperty("coloredLight", Boolean.toString(coloredLight));
        p.setProperty("lodPanorama", Boolean.toString(lodPanorama));
        p.setProperty("panoramaStart", Integer.toString(panoramaStart));
        p.setProperty("playerShadows", Boolean.toString(playerShadows));
        p.setProperty("blockShadows", Boolean.toString(blockShadows));
        p.setProperty("entityShadows", Boolean.toString(entityShadows));
        p.setProperty("particleCulling", Boolean.toString(particleCulling));
        p.setProperty("mobMeshes", Boolean.toString(mobMeshes));
        p.setProperty("avatarImpostors", Boolean.toString(avatarImpostors));
        p.setProperty("maxFullAvatars", Integer.toString(maxFullAvatars));
        p.setProperty("shadowDistance", Integer.toString(shadowDistance));
        p.setProperty("litShadows", Boolean.toString(litShadows));
        p.setProperty("ambientOcclusion", Boolean.toString(ambientOcclusion));
        p.setProperty("characterShadowSize", Integer.toString(characterShadowSize));
        p.setProperty("selfShadows", Boolean.toString(selfShadows));
        p.setProperty("playersInShade", Boolean.toString(playersInShade));
        p.setProperty("characterShadows", Boolean.toString(characterShadows));
        p.setProperty("characterSelfShadows", Boolean.toString(characterSelfShadows));
        p.setProperty("firstPersonBody", Boolean.toString(firstPersonBody));
        p.setProperty("firstPersonTiltDown", Float.toString(firstPersonTiltDown));
        p.setProperty("firstPersonTiltUp", Float.toString(firstPersonTiltUp));
        p.setProperty("smoothCamera", Integer.toString(smoothCamera));
        p.setProperty("backgroundMusic", Boolean.toString(backgroundMusic));
        p.setProperty("jukeboxFilter", Boolean.toString(jukeboxFilter));
        p.setProperty("saturation", Integer.toString(saturation));
        p.setProperty("contrast", Integer.toString(contrast));
        p.setProperty("whiteness", Integer.toString(whiteness));
        p.setProperty("frameGen", Integer.toString(frameGen));
        try (Writer w = Files.newBufferedWriter(file())) {
            p.store(w, "Quasium settings");
        } catch (Exception e) {
            Quasium.LOGGER.warn("Could not save Quasium config", e);
        }
    }

    private static int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }
}
