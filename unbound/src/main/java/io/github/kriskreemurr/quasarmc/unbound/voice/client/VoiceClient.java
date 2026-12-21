package io.github.kriskreemurr.quasarmc.unbound.voice.client;

import io.github.kriskreemurr.quasarmc.unbound.voice.Voices;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.PlayerModelType;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.common.NeoForge;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** The Voice option (Skin Customization): saved in config/quasarmc_unbound-voice.txt, sent on join and on change. */
public final class VoiceClient {
    public enum Choice {
        AUTO("auto"), STEVE("steve"), ALEX("alex"), VANILLA("vanilla");
        final String id;
        Choice(String id) { this.id = id; }
        public Component label() { return Component.translatable("quasarmc_unbound.voice." + id); }
    }

    private static Choice choice;

    private VoiceClient() {}

    private static Path file() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("config").resolve("quasarmc_unbound-voice.txt");
    }

    public static Choice choice() {
        if (choice == null) {
            choice = Choice.AUTO;
            try {
                String s = Files.readString(file()).trim();
                for (Choice c : Choice.values()) if (c.id.equals(s)) choice = c;
            } catch (IOException ignored) {
                // first run
            }
        }
        return choice;
    }

    public static void set(Choice c) {
        choice = c;
        try {
            Files.createDirectories(file().getParent());
            Files.writeString(file(), c.id);
        } catch (IOException ignored) {
            // best effort
        }
        send();
    }

    static int resolved() {
        return switch (choice()) {
            case STEVE -> Voices.STEVE;
            case ALEX -> Voices.ALEX;
            case VANILLA -> Voices.VANILLA;
            case AUTO -> {
                var p = Minecraft.getInstance().player;
                yield p != null && p.getSkin().model() == PlayerModelType.SLIM ? Voices.ALEX : Voices.STEVE;
            }
        };
    }

    static void send() {
        if (Minecraft.getInstance().getConnection() == null || Minecraft.getInstance().player == null) return;
        ClientPacketDistributor.sendToServer(new Voices.SetVoice(resolved()));
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingIn.class, e -> send());
    }
}
