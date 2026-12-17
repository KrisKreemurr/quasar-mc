package io.github.kriskreemurr.quasarmc.unbound.lapis;

import io.github.kriskreemurr.quasarmc.unbound.QuasarUnbound;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Decorative lapis blocks (user, 2026-12-17): gold-inlaid lapis tiles, lapis bricks with gold mortar and a
 * polished lapis panel with a gold edge. Each has a slab and stairs and behaves like the vanilla lapis block.
 * Lapis block + gold nugget makes the tiles; the stonecutter turns tiles into bricks, panels, slabs and stairs.
 */
public final class LapisBlocks {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(Registries.BLOCK, QuasarUnbound.MODID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, QuasarUnbound.MODID);
    private static final List<Supplier<Block>> TAB = new ArrayList<>();

    /** base name, slab name, stairs name */
    private static final String[][] SETS = {
            {"gold_inlaid_lapis_tiles", "gold_inlaid_lapis_tile_slab", "gold_inlaid_lapis_tile_stairs"},
            {"lapis_bricks", "lapis_brick_slab", "lapis_brick_stairs"},
            {"polished_lapis_panel", "polished_lapis_panel_slab", "polished_lapis_panel_stairs"},
    };

    static {
        for (String[] set : SETS) {
            Supplier<Block> base = BLOCKS.register(set[0], () -> new Block(props(set[0])));
            item(set[0], base);
            Supplier<Block> stairs = BLOCKS.register(set[2], () -> new StairBlock(base.get().defaultBlockState(), props(set[2])));
            item(set[2], stairs);
            Supplier<Block> slab = BLOCKS.register(set[1], () -> new SlabBlock(props(set[1])));
            item(set[1], slab);
        }
    }

    private LapisBlocks() {}

    private static BlockBehaviour.Properties props(String name) {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.LAPIS_BLOCK)
                .setId(ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(QuasarUnbound.MODID, name)));
    }

    private static void item(String name, Supplier<Block> block) {
        TAB.add(block);
        ITEMS.register(name, id -> new BlockItem(block.get(), new Item.Properties()
                .setId(ResourceKey.create(Registries.ITEM, id))
                .useBlockDescriptionPrefix()));
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener(BuildCreativeModeTabContentsEvent.class, e -> {
            if (e.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) {
                for (Supplier<Block> b : TAB) e.accept(b.get());
            }
        });
    }
}
