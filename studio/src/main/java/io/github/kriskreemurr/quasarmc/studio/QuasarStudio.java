package io.github.kriskreemurr.quasarmc.studio;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

/**
 * Quasar Studio: a free in-game world editor. Ideas and workflows follow the
 * well-known editors (Axiom, WorldEdit, WorldPainter); no code, art or names are
 * taken from them. Server-side tools (sculpting, undo) will live here later.
 */
@Mod(QuasarStudio.MODID)
public class QuasarStudio {
    public static final String MODID = "quasarmc_studio";
    public static final Logger LOGGER = LogUtils.getLogger();

    public QuasarStudio(IEventBus modEventBus, ModContainer modContainer) {
        LOGGER.info("Quasar Studio loaded");
    }
}
