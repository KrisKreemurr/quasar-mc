package io.github.kriskreemurr.quasarmc.unbound.vigil;

import io.github.kriskreemurr.quasarmc.unbound.QuasarUnbound;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Vigilstone, the Spawn Gate stone (decided 2026-12-20, see claude/spawn-gates-and-death.md): bricks, polished
 * and tiles (each with slab, stairs and wall), the glowing Waking Vein Bricks (the gate's portal parts), two
 * glowing polished inlays, the two revive-ring floor tiles and the Vigil Eye. Glow is a second model layer with
 * full light emission and a pulsing animated texture.
 *
 * Building blocks only for now: the gate logic (frame check, healing, revives, the eye's moods and moving
 * layers) comes later. The eye here is a static, half-lidded face.
 */
public final class VigilBlocks {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(Registries.BLOCK, QuasarUnbound.MODID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, QuasarUnbound.MODID);
    private static final DeferredRegister<net.minecraft.world.level.block.entity.BlockEntityType<?>> TYPES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, QuasarUnbound.MODID);
    private static final List<Supplier<Block>> TAB = new ArrayList<>();
    public static Supplier<Block> WAKING_VEIN;
    public static Supplier<Block> EYE;
    public static final Supplier<net.minecraft.world.level.block.entity.BlockEntityType<VigilEyeBlockEntity>> EYE_TYPE =
            TYPES.register("vigil_eye", () -> new net.minecraft.world.level.block.entity.BlockEntityType<>(
                    VigilEyeBlockEntity::new, java.util.Set.of(EYE.get())));

    /** base, slab, stairs, wall */
    private static final String[][] FAMILIES = {
            {"vigilstone_bricks", "vigilstone_brick_slab", "vigilstone_brick_stairs", "vigilstone_brick_wall"},
            {"polished_vigilstone", "polished_vigilstone_slab", "polished_vigilstone_stairs", "polished_vigilstone_wall"},
            {"vigilstone_tiles", "vigilstone_tile_slab", "vigilstone_tile_stairs", "vigilstone_tile_wall"},
    };

    static {
        for (String[] f : FAMILIES) {
            Supplier<Block> base = block(f[0], Block::new, 0);
            block(f[2], p -> new StairBlock(base.get().defaultBlockState(), p), 0);
            block(f[1], SlabBlock::new, 0);
            block(f[3], WallBlock::new, 0);
        }
        WAKING_VEIN = block("waking_vein_bricks", Block::new, 6);
        block("inlaid_polished_vigilstone", Block::new, 4);
        block("chiseled_vigilstone", Block::new, 4);
        block("vigil_ring_corner", FloorPiece::new, 3);
        block("vigil_ring_edge", FloorPiece::new, 3);
        EYE = block("vigil_eye", Eye::new, 7);
    }

    private VigilBlocks() {}

    private static Supplier<Block> block(String name, Function<BlockBehaviour.Properties, Block> make, int light) {
        BlockBehaviour.Properties p = BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE_BRICKS)
                .setId(ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(QuasarUnbound.MODID, name)));
        if (light > 0) p = p.lightLevel(s -> light);
        if (name.endsWith("_wall")) p = p.forceSolidOn();
        BlockBehaviour.Properties props = p;
        Supplier<Block> b = BLOCKS.register(name, () -> make.apply(props));
        TAB.add(b);
        ITEMS.register(name, id -> new BlockItem(b.get(), new Item.Properties()
                .setId(ResourceKey.create(Registries.ITEM, id))
                .useBlockDescriptionPrefix()));
        return b;
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        TYPES.register(modBus);
        VigilGates.register(net.neoforged.neoforge.common.NeoForge.EVENT_BUS);
        VigilSpawnGate.register();
        modBus.addListener(BuildCreativeModeTabContentsEvent.class, e -> {
            if (e.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) {
                for (Supplier<Block> b : TAB) e.accept(b.get());
            }
        });
    }

    /** A ring tile: the ring piece on top turns with the direction the player faces when placing it. */
    public static final class FloorPiece extends HorizontalDirectionalBlock {
        public FloorPiece(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, net.minecraft.core.Direction.NORTH));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection());
        }
    }

    /** The Vigil Eye: its eye faces the player who placed it. It is the gate's core (see VigilEyeBlockEntity). */
    public static final class Eye extends HorizontalDirectionalBlock implements net.minecraft.world.level.block.EntityBlock {
        public Eye(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, net.minecraft.core.Direction.NORTH));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
        }

        @Override
        public net.minecraft.world.level.block.entity.BlockEntity newBlockEntity(net.minecraft.core.BlockPos pos, BlockState state) {
            return new VigilEyeBlockEntity(pos, state);
        }

        @Override
        @SuppressWarnings("unchecked")
        public <T extends net.minecraft.world.level.block.entity.BlockEntity> net.minecraft.world.level.block.entity.BlockEntityTicker<T> getTicker(
                net.minecraft.world.level.Level level, BlockState state, net.minecraft.world.level.block.entity.BlockEntityType<T> type) {
            if (level.isClientSide() || type != EYE_TYPE.get()) return null;
            return (l, p, s, be) -> VigilEyeBlockEntity.serverTick(l, p, s, (VigilEyeBlockEntity) be);
        }
    }
}
