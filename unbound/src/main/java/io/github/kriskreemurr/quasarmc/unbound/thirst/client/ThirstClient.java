package io.github.kriskreemurr.quasarmc.unbound.thirst.client;

import io.github.kriskreemurr.quasarmc.unbound.thirst.Thirst;
import io.github.kriskreemurr.quasarmc.unbound.thirst.ThirstSipPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/** Empty main hand + use key while looking at water (before any block) = sip. The server checks it again. */
public final class ThirstClient {
    private ThirstClient() {}

    public static void onUse(InputEvent.InteractionKeyMappingTriggered e) {
        if (e.isCanceled() || !e.isUseItem() || e.getHand() != InteractionHand.MAIN_HAND) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || p.isSpectator() || !p.getMainHandItem().isEmpty()) return;
        if (!Thirst.looksAtWater(p.level(), p.getEyePosition(), p.getViewVector(1f), p.blockInteractionRange(), p)) return;
        ClientPacketDistributor.sendToServer(ThirstSipPayload.INSTANCE);
        e.setSwingHand(true);
        e.setCanceled(true);
    }
}
