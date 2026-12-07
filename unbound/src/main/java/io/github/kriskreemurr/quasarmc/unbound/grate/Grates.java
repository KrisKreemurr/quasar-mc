package io.github.kriskreemurr.quasarmc.unbound.grate;

import io.github.kriskreemurr.quasarmc.unbound.QuasarUnbound;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.WaterloggedTransparentBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

/**
 * Gold and iron grates (like copper grates: see-through, waterloggable, crafted the same way from metal blocks)
 * plus thin pane versions shaped like bars.
 */
public final class Grates {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(Registries.BLOCK, QuasarUnbound.MODID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, QuasarUnbound.MODID);

    public static final Supplier<Block> GOLD_GRATE = grate("gold_grate", MapColor.GOLD, 3.0f);
    public static final Supplier<Block> IRON_GRATE = grate("iron_grate", MapColor.METAL, 5.0f);
    public static final Supplier<Block> GOLD_GRATE_PANE = pane("gold_grate_pane", MapColor.GOLD, 3.0f);
    public static final Supplier<Block> IRON_GRATE_PANE = pane("iron_grate_pane", MapColor.METAL, 5.0f);

    private Grates() {}

    private static BlockBehaviour.Properties props(String name, MapColor color, float hardness) {
        return BlockBehaviour.Properties.of()
                .setId(ResourceKey.create(Registries.BLOCK, net.minecraft.resources.Identifier.parse(QuasarUnbound.MODID + ":" + name)))
                .mapColor(color)
                .strength(hardness, 6.0f)
                .sound(SoundType.COPPER_GRATE)
                .requiresCorrectToolForDrops()
                .noOcclusion()
                .isValidSpawn((state, level, pos, type) -> false)
                .isRedstoneConductor((state, level, pos) -> false)
                .isSuffocating((state, level, pos) -> false)
                .isViewBlocking((state, level, pos) -> false);
    }

    private static Supplier<Block> grate(String name, MapColor color, float hardness) {
        Supplier<Block> block = BLOCKS.register(name, () -> new WaterloggedTransparentBlock(props(name, color, hardness)));
        item(name, block);
        return block;
    }

    private static Supplier<Block> pane(String name, MapColor color, float hardness) {
        Supplier<Block> block = BLOCKS.register(name, () -> new IronBarsBlock(props(name, color, hardness)));
        item(name, block);
        return block;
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
            if (e.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) {
                e.accept(IRON_GRATE.get());
                e.accept(IRON_GRATE_PANE.get());
                e.accept(GOLD_GRATE.get());
                e.accept(GOLD_GRATE_PANE.get());
            }
        });
    }
}
