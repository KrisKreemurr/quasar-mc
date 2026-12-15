package io.github.kriskreemurr.quasarmc.quasium.client;

import io.github.kriskreemurr.quasarmc.quasium.QuasiumConfig;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;

import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Quasium's crowd settings (avatar impostors), shown on the Figura page of Video Settings under Figura's own rows:
 * they decide how avatars are drawn, so they sit with the other avatar graphics settings.
 */
public final class AvatarCrowdOptions {
    private AvatarCrowdOptions() {}

    public static void addRows(Consumer<Component> header, BiConsumer<AbstractWidget, AbstractWidget> small) {
        header.accept(Component.literal("Crowds"));
        Button impostors = Button.builder(impostorLabel(), b -> {
                    QuasiumConfig.avatarImpostors = !QuasiumConfig.avatarImpostors;
                    QuasiumConfig.save();
                    b.setMessage(impostorLabel());
                })
                .tooltip(Tooltip.create(Component.literal("Players beyond the nearest \"Max Full Avatars\" (or more than 16 blocks away) "
                        + "are drawn as a picture card that refreshes a few times a second, with a matching shadow. "
                        + "Big savings in crowds. You are never a card.")))
                .width(150)
                .build();
        small.accept(impostors, new MaxFullSlider());
    }

    private static Component impostorLabel() {
        return Component.literal("Impostors: ").append(Component.translatable(QuasiumConfig.avatarImpostors ? "options.on" : "options.off"));
    }

    private static final class MaxFullSlider extends AbstractSliderButton {
        private static final int MAX = 32;

        MaxFullSlider() {
            super(0, 0, 150, 20, Component.empty(), QuasiumConfig.maxFullAvatars / (double) MAX);
            setTooltip(Tooltip.create(Component.literal("How many other players (the nearest, within 16 blocks) are drawn as "
                    + "full avatars before the rest become impostor cards. Lower is cheaper in crowds.")));
            updateMessage();
        }

        private int count() {
            return (int) Math.round(value * MAX);
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.literal("Max Full Avatars: " + count()));
        }

        @Override
        protected void applyValue() {
            int n = count();
            if (n != QuasiumConfig.maxFullAvatars) {
                QuasiumConfig.maxFullAvatars = n;
                QuasiumConfig.save();
            }
        }
    }
}
