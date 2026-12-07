package io.github.kriskreemurr.quasarmc.quasium.mixin;

import io.github.kriskreemurr.quasarmc.quasium.QuasiumConfig;
import net.minecraft.client.gui.screens.options.SoundOptionsScreen;
import net.minecraft.sounds.SoundSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Background music is gone, so its volume slider goes too (Jukebox/Note Blocks stays). */
@Mixin(SoundOptionsScreen.class)
public abstract class SoundOptionsNoMusicMixin {
    @Inject(method = "lambda$getAllSoundOptionsExceptMaster$0", at = @At("RETURN"), cancellable = true, require = 0)
    private static void quasium$hideMusic(SoundSource source, CallbackInfoReturnable<Boolean> cir) {
        if (source == SoundSource.MUSIC && !QuasiumConfig.backgroundMusic) cir.setReturnValue(false);
    }
}
