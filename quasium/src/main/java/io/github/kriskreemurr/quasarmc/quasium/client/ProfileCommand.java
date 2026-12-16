package io.github.kriskreemurr.quasarmc.quasium.client;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import io.github.kriskreemurr.quasarmc.quasium.Quasium;
import jdk.jfr.Configuration;
import jdk.jfr.Recording;
import jdk.jfr.RecordingState;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * jfr-command-1: {@code /jfr [seconds]} starts a Java Flight Recording right now (profile settings, default
 * 60 s, up to 600), saved to {@code quasium/jfr/<time>.jfr} in the game folder. {@code /jfr stop} ends it early.
 * Replaces relaunching with -XX:StartFlightRecording, which records only once per launch.
 */
public final class ProfileCommand {
    private static final DateTimeFormatter FILE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss");
    private static Recording current;
    private static Path currentFile;

    private ProfileCommand() {}

    public static void register(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("jfr")
                .executes(c -> start(c.getSource(), 60))
                .then(Commands.literal("stop").executes(c -> stop(c.getSource())))
                .then(Commands.argument("seconds", IntegerArgumentType.integer(5, 600))
                        .executes(c -> start(c.getSource(), IntegerArgumentType.getInteger(c, "seconds")))));
    }

    private static synchronized int start(CommandSourceStack source, int seconds) {
        if (current != null && current.getState() == RecordingState.RUNNING) {
            source.sendSystemMessage(Component.literal("[Quasium] A recording is already running (" + currentFile.getFileName() + "). /jfr stop ends it."));
            return 0;
        }
        try {
            Path dir = Minecraft.getInstance().gameDirectory.toPath().resolve("quasium").resolve("jfr");
            Files.createDirectories(dir);
            Path file = dir.resolve(LocalDateTime.now().format(FILE_TIME) + ".jfr");
            Recording r = new Recording(Configuration.getConfiguration("profile"));
            r.setName("Quasium /jfr");
            r.setToDisk(true);
            r.setDestination(file);
            r.setDuration(Duration.ofSeconds(seconds));
            r.start();
            current = r;
            currentFile = file;
            source.sendSystemMessage(Component.literal("[Quasium] Recording " + seconds + " s to quasium/jfr/" + file.getFileName()));
            Thread done = new Thread(() -> {
                try {
                    while (r.getState() == RecordingState.NEW || r.getState() == RecordingState.DELAYED
                            || r.getState() == RecordingState.RUNNING) {
                        Thread.sleep(500);
                    }
                    Thread.sleep(500); // let the file finish writing
                } catch (InterruptedException ignored) {
                    return;
                }
                Minecraft mc = Minecraft.getInstance();
                mc.execute(() -> mc.gui.hud.getChat().addClientSystemMessage(
                        Component.literal("[Quasium] Recording saved: quasium/jfr/" + file.getFileName())));
            }, "Quasium JFR waiter");
            done.setDaemon(true);
            done.start();
            return Command.SINGLE_SUCCESS;
        } catch (Throwable t) {
            Quasium.LOGGER.warn("Could not start a JFR recording", t);
            source.sendSystemMessage(Component.literal("[Quasium] Could not start a recording: " + t));
            return 0;
        }
    }

    private static synchronized int stop(CommandSourceStack source) {
        if (current == null || current.getState() != RecordingState.RUNNING) {
            source.sendSystemMessage(Component.literal("[Quasium] No recording running."));
            return 0;
        }
        current.stop(); // writes the file; the waiter posts the "saved" message
        return Command.SINGLE_SUCCESS;
    }
}
