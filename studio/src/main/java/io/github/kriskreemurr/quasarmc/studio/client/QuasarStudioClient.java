package io.github.kriskreemurr.quasarmc.studio.client;

import com.mojang.blaze3d.platform.InputConstants;

import io.github.kriskreemurr.quasarmc.studio.QuasarStudio;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.GameType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Client side: the toggle key and the editor screen. */
@Mod(value = QuasarStudio.MODID, dist = Dist.CLIENT)
public class QuasarStudioClient {
    static final KeyMapping.Category CATEGORY =
            new KeyMapping.Category(Identifier.fromNamespaceAndPath(QuasarStudio.MODID, "studio"));

    /** Grave accent (`) by default, like a console key. Rebind in Controls. */
    public static final KeyMapping TOGGLE = new KeyMapping("key.quasarmc_studio.toggle",
            InputConstants.Type.KEYBOARD, InputConstants.KEY_GRAVE, CATEGORY);

    public QuasarStudioClient(IEventBus modBus, ModContainer container) {
        modBus.addListener(RegisterKeyMappingsEvent.class, e -> {
            e.registerCategory(CATEGORY);
            e.register(TOGGLE);
        });
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, e -> tick());
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        while (TOGGLE.consumeClick()) {
            if (mc.player == null || mc.gui.screen() != null) continue;
            open(mc);
        }
    }

    static void open(Minecraft mc) {
        if (mc.gameMode == null || mc.gameMode.getPlayerMode() != GameType.CREATIVE) {
            mc.gui.hud.getChat().addClientSystemMessage(
                    Component.literal("Quasar Studio needs creative mode."));
            return;
        }
        mc.gui.setScreen(new StudioScreen());
    }
}
