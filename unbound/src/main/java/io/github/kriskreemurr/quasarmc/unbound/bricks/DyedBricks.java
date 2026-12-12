package io.github.kriskreemurr.quasarmc.unbound.bricks;

import io.github.kriskreemurr.quasarmc.unbound.QuasarUnbound;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

/**
 * Bricks in all 16 dye colours (user, 2026-12-08): 8 bricks around a dye make 8 coloured bricks, like terracotta.
 * Each colour has bricks, a slab and stairs, behaving exactly like vanilla bricks. The mortar keeps its colour;
 * only the bricks are dyed. Plain bricks stay vanilla.
 */
public final class DyedBricks {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(Registries.BLOCK, QuasarUnbound.MODID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, QuasarUnbound.MODID);

    @SuppressWarnings("unchecked")
    public static final Supplier<Block>[] BRICKS = new Supplier[16];
    @SuppressWarnings("unchecked")
    public static final Supplier<Block>[] SLABS = new Supplier[16];
    @SuppressWarnings("unchecked")
    public static final Supplier<Block>[] STAIRS = new Supplier[16];

    static {
        for (DyeColor dye : DyeColor.values()) {
            int i = dye.getId();
            String c = dye.getSerializedName();
            Supplier<Block> bricks = BLOCKS.register(c + "_bricks", () -> new Block(props(c + "_bricks", dye)));
            BRICKS[i] = bricks;
            item(c + "_bricks", bricks);
            Supplier<Block> slab = BLOCKS.register(c + "_brick_slab", () -> new SlabBlock(props(c + "_brick_slab", dye)));
            SLABS[i] = slab;
            item(c + "_brick_slab", slab);
            Supplier<Block> stairs = BLOCKS.register(c + "_brick_stairs",
                    () -> new StairBlock(bricks.get().defaultBlockState(), props(c + "_brick_stairs", dye)));
            STAIRS[i] = stairs;
            item(c + "_brick_stairs", stairs);
        }
    }

    private DyedBricks() {}

    private static BlockBehaviour.Properties props(String name, DyeColor dye) {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.BRICKS)
                .setId(ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(QuasarUnbound.MODID, name)))
                .mapColor(net.minecraft.world.level.material.MapColor.DYE_TO_DEFAULT_COLOR.pick(dye));
    }

    private static void item(String name, Supplier<Block> block) {
        ITEMS.register(name, id -> new BlockItem(block.get(), new Item.Properties()
                .setId(ResourceKey.create(Registries.ITEM, id))
                .useBlockDescriptionPrefix()));
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener(BuildCreativeModeTabContentsEvent.class, e -> {
            if (e.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS || e.getTabKey() == CreativeModeTabs.COLORED_BLOCKS) {
                for (int i = 0; i < 16; i++) {
                    e.accept(BRICKS[i].get());
                    e.accept(STAIRS[i].get());
                    e.accept(SLABS[i].get());
                }
            }
        });
    }
}
