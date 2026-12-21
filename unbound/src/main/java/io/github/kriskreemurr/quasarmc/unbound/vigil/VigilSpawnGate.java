package io.github.kriskreemurr.quasarmc.unbound.vigil;

import com.mojang.serialization.Codec;
import io.github.kriskreemurr.quasarmc.unbound.QuasarUnbound;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.level.storage.LevelData;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

/**
 * The world-spawn Vigil Gate (user, 2026-12-21: "make it spawn on world load"). The first time a world starts with
 * this mod (new worlds and existing ones alike) the user's gate build (`vigil_gate` structure) is placed at the
 * world spawn, standing on the ground with the gaps underneath filled, and the spawn moves onto the middle tile of
 * its ring, facing away from the gate, with a spawn radius of 0 so everyone arrives on the ring. Once per world.
 * `/vigil spawngate` places it again where you stand (ops).
 */
public final class VigilSpawnGate {
    private static final Identifier TEMPLATE = Identifier.fromNamespaceAndPath(QuasarUnbound.MODID, "vigil_gate");
    /** where the ring's middle tile is inside the template (floor layer) */
    private static final int RING_X = 4, RING_Z = 3;

    private static final class Placed extends SavedData {
        static final Codec<Placed> CODEC = Codec.BOOL.fieldOf("placed").codec().xmap(Placed::new, p -> p.placed);
        static final SavedDataType<Placed> TYPE = new SavedDataType<>(
                Identifier.fromNamespaceAndPath(QuasarUnbound.MODID, "vigil_spawn_gate"), () -> new Placed(false), CODEC);
        boolean placed;

        Placed(boolean placed) { this.placed = placed; }
    }

    private VigilSpawnGate() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(ServerStartedEvent.class, e -> {
            ServerLevel level = e.getServer().overworld();
            Placed data = level.getDataStorage().computeIfAbsent(Placed.TYPE);
            if (data.placed) return;
            BlockPos spawn = level.getRespawnData().globalPos().pos();
            if (place(level, spawn.getX(), spawn.getZ()) != null) {
                data.placed = true;
                data.setDirty();
            }
        });
        NeoForge.EVENT_BUS.addListener(RegisterCommandsEvent.class, e -> e.getDispatcher().register(
                Commands.literal("vigil")
                        .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                        .then(Commands.literal("spawngate").executes(ctx -> {
                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                            BlockPos at = place(p.level(), p.getBlockX(), p.getBlockZ());
                            if (at == null) {
                                ctx.getSource().sendFailure(Component.literal("Couldn't load the vigil_gate structure"));
                                return 0;
                            }
                            ctx.getSource().sendSuccess(() -> Component.literal("Vigil Gate placed; spawn set to its ring at "
                                    + at.getX() + " " + at.getY() + " " + at.getZ()), true);
                            return 1;
                        }))));
    }

    /**
     * Places the gate so its ring's middle tile is over (x, z), on the ground there, and moves the world spawn onto
     * it. Returns the spawn position (standing on the middle tile), or null if the template is missing.
     */
    static BlockPos place(ServerLevel level, int x, int z) {
        MinecraftServer server = level.getServer();
        StructureTemplate t = server.getStructureTemplateManager().get(TEMPLATE).orElse(null);
        if (t == null) return null;
        var size = t.getSize();
        int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        BlockPos origin = new BlockPos(x - RING_X, ground - 1, z - RING_Z);

        // fill gaps under the footprint so the platform doesn't float on uneven ground
        BlockState fill = Blocks.COBBLED_DEEPSLATE.defaultBlockState();
        for (int dx = 0; dx < size.getX(); dx++) {
            for (int dz = 0; dz < size.getZ(); dz++) {
                for (int dy = 1; dy <= 16; dy++) {
                    BlockPos p = origin.offset(dx, -dy, dz);
                    if (p.getY() < level.getMinY()) break;
                    BlockState s = level.getBlockState(p);
                    if (!(s.isAir() || s.canBeReplaced() || s.is(BlockTags.LEAVES) || !s.getFluidState().isEmpty())) break;
                    level.setBlock(p, fill, Block.UPDATE_CLIENTS);
                }
            }
        }
        // clear tree tops etc. right above it (the template's own air clears its box)
        for (int dx = -1; dx <= size.getX(); dx++) {
            for (int dz = -1; dz <= size.getZ(); dz++) {
                for (int dy = size.getY(); dy < size.getY() + 8; dy++) {
                    BlockPos p = origin.offset(dx, dy, dz);
                    BlockState s = level.getBlockState(p);
                    if (s.is(BlockTags.LEAVES) || s.is(BlockTags.LOGS)) level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }
        t.placeInWorld(level, origin, origin, new StructurePlaceSettings(), RandomSource.create(), Block.UPDATE_ALL);

        BlockPos spawn = origin.offset(RING_X, 1, RING_Z);
        // the ring is in front of the gate (toward -z in the template): face away from the gate
        level.setRespawnData(new LevelData.RespawnData(GlobalPos.of(level.dimension(), spawn), 180f, 0f));
        level.getGameRules().set(GameRules.RESPAWN_RADIUS, 0, server);
        org.slf4j.LoggerFactory.getLogger("quasarmc_unbound").info("Vigil Gate placed at {} (spawn on its ring at {})", origin, spawn);
        return spawn;
    }
}
