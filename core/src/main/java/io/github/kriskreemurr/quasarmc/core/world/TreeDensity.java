package io.github.kriskreemurr.quasarmc.core.world;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.core.Holder;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Quasar MC tree density: thins out trees in dense biomes (forests, taiga, jungle) while
 * chunks generate, so forests are less of a wall of leaves.
 *
 * - Only world generation: saplings and bonemeal grow trees as normal.
 * - Only biomes tagged forest / taiga / jungle; plains, savanna, swamps etc. keep their trees.
 * - Which trees stay is decided by the world seed and the tree's position, so the same seed
 *   always gives the same forest, and the trees that stay are exactly vanilla's trees.
 * - Only affects chunks generated after the change; existing chunks keep their trees.
 */
public final class TreeDensity {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.DoubleValue DENSITY;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        DENSITY = b.comment(
                        "Share of trees kept in forest, taiga and jungle biomes when new chunks generate.",
                        "1.0 = vanilla, 0.75 = three quarters, 0.5 = half. Already generated chunks are not changed.")
                .defineInRange("treeDensity", 0.5, 0.0, 1.0);
        SPEC = b.build();
    }

    private TreeDensity() {}

    /** True when the tree at this position should not be placed. */
    public static boolean skip(WorldGenLevel level, BlockPos origin) {
        if (!(level instanceof WorldGenRegion)) return false; // saplings, bonemeal, commands
        double keep;
        try {
            keep = DENSITY.get();
        } catch (IllegalStateException notLoaded) {
            return false;
        }
        if (keep >= 1.0) return false;
        Holder<Biome> biome = level.getBiome(origin);
        if (!biome.is(BiomeTags.IS_FOREST) && !biome.is(BiomeTags.IS_TAIGA) && !biome.is(BiomeTags.IS_JUNGLE)) return false;
        long h = level.getSeed() ^ (origin.asLong() * 0x9E3779B97F4A7C15L);
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        h ^= h >>> 31;
        double roll = (h >>> 11) * 0x1.0p-53;
        return roll >= keep;
    }
}
