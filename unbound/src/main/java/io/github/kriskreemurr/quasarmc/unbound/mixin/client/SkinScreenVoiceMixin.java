package io.github.kriskreemurr.quasarmc.unbound.mixin.client;

import io.github.kriskreemurr.quasarmc.unbound.voice.client.VoiceClient;
import net.minecraft.client.Options;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.client.gui.screens.options.SkinCustomizationScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/** Adds "Voice: Auto / Steve / Alex / Vanilla" under the skin options. */
@Mixin(SkinCustomizationScreen.class)
public abstract class SkinScreenVoiceMixin extends OptionsSubScreen {
    private SkinScreenVoiceMixin(Screen last, Options options, Component title) {
        super(last, options, title);
    }

    @Inject(method = "addOptions", at = @At("TAIL"))
    private void quasar$voice(CallbackInfo ci) {
        if (this.list == null) return;
        this.list.addSmall(List.of(CycleButton.<VoiceClient.Choice>builder(VoiceClient.Choice::label, VoiceClient.choice())
                .withValues(VoiceClient.Choice.values())
                .create(Component.translatable("quasarmc_unbound.voice"), (button, value) -> VoiceClient.set(value))));
    }
}
