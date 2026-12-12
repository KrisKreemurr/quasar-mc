package io.github.kriskreemurr.quasarmc.unbound.grate;

import io.github.kriskreemurr.quasarmc.unbound.QuasarUnbound;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.WaterloggedTransparentBlock;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.WeatheringCopperBarsBlock;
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

    // copper grate panes: oxidize like copper (NeoForge oxidizables/waxables data maps), axe scrapes, honeycomb waxes
    private static final String[] STAGES = {"", "exposed_", "weathered_", "oxidized_"};
    private static final MapColor[] STAGE_COLORS = {MapColor.COLOR_ORANGE, MapColor.TERRACOTTA_LIGHT_GRAY,
            MapColor.WARPED_STEM, MapColor.WARPED_NYLIUM};
    private static final WeatheringCopper.WeatherState[] STATES = WeatheringCopper.WeatherState.values();
    @SuppressWarnings("unchecked")
    public static final Supplier<Block>[] COPPER_GRATE_PANES = new Supplier[4];
    @SuppressWarnings("unchecked")
    public static final Supplier<Block>[] WAXED_COPPER_GRATE_PANES = new Supplier[4];
    static {
        for (int i = 0; i < 4; i++) {
            String name = STAGES[i] + "copper_grate_pane";
            WeatheringCopper.WeatherState state = STATES[i];
            MapColor color = STAGE_COLORS[i];
            Supplier<Block> b = BLOCKS.register(name, () -> new WeatheringCopperBarsBlock(state, props(name, color, 3.0f)));
            item(name, b);
            COPPER_GRATE_PANES[i] = b;
            String waxed = "waxed_" + name;
            Supplier<Block> w = BLOCKS.register(waxed, () -> new IronBarsBlock(props(waxed, color, 3.0f)));
            item(waxed, w);
            WAXED_COPPER_GRATE_PANES[i] = w;
        }
    }

    private Grates() {}

    private static BlockBehaviour.Properties props(String name, MapColor color, float hardness) {
        return BlockBehaviour.Properties.of()
                .setId(ResourceKey.create(Registries.BLOCK, net.minecraft.resources.Identifier.parse(QuasarUnbound.MODID + ":" + name)))
                .mapColor(color)
                .strength(hardness, 6.0f)
                .sound(BlockSoundSets.COPPER_GRATE)
                .requiresCorrectToolForDrops()
                .noOcclusion()
                .isValidSpawn((state, level, pos, type) -> false)
                .isRedstoneConductor((state, level, pos) -> false)
                .isSuffocating((state, level, pos) -> false);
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
                for (Supplier<Block> b : COPPER_GRATE_PANES) e.accept(b.get());
                for (Supplier<Block> b : WAXED_COPPER_GRATE_PANES) e.accept(b.get());
            }
        });
    }
}
