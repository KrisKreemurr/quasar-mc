package io.github.kriskreemurr.quasarmc.quasium.audio;

import com.mojang.blaze3d.audio.Channel;
import io.github.kriskreemurr.quasarmc.quasium.Quasium;
import io.github.kriskreemurr.quasarmc.quasium.QuasiumConfig;
import io.github.kriskreemurr.quasarmc.quasium.mixin.ChannelAccessor;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.neoforged.neoforge.client.event.SelectMusicEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundSourceEvent;
import net.neoforged.neoforge.client.event.sound.PlayStreamingSourceEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.EXTEfx;

/**
 * Music only comes from music objects (jukeboxes / discs): vanilla background music is switched off,
 * and jukebox songs play through a cheap "old speaker" band-pass filter (OpenAL EFX).
 */
public final class JukeboxRadio {
    private static int filter;          // EFX filter id, 0 = none yet
    private static boolean efxBroken;   // EFX missing on this device: stop trying

    private JukeboxRadio() {}

    public static void register() {
        // no background music anywhere (menus included); jukeboxes still play
        NeoForge.EVENT_BUS.addListener(SelectMusicEvent.class, e -> {
            if (!QuasiumConfig.backgroundMusic) e.setMusic(null);
        });
        // runs on the sound thread right after a source starts: the AL context is current here
        NeoForge.EVENT_BUS.addListener(PlayStreamingSourceEvent.class, e -> apply(e.getSound(), e.getChannel(), true));
        NeoForge.EVENT_BUS.addListener(PlaySoundSourceEvent.class, e -> apply(e.getSound(), e.getChannel(), false));
    }

    private static void apply(SoundInstance sound, Channel channel, boolean streaming) {
        if (efxBroken || channel == null || sound == null) return;
        try {
            int source = ((ChannelAccessor) channel).quasium$source();
            // sources are pooled and reused: always set or clear, never leave an old filter behind
            boolean radio = streaming && QuasiumConfig.jukeboxFilter && sound.getSource() == SoundSource.RECORDS;
            if (!radio) {
                if (filter != 0) AL10.alSourcei(source, EXTEfx.AL_DIRECT_FILTER, EXTEfx.AL_FILTER_NULL);
                return;
            }
            if (filter == 0 || !EXTEfx.alIsFilter(filter)) filter = createFilter();
            if (filter == 0) return;
            AL10.alSourcei(source, EXTEfx.AL_DIRECT_FILTER, filter);
        } catch (Throwable t) {
            efxBroken = true;
            Quasium.LOGGER.warn("Jukebox filter unavailable (OpenAL EFX missing?); jukeboxes play unfiltered", t);
        }
    }

    /** Band-pass: thin bass and dull treble, like a small old speaker. */
    private static int createFilter() {
        AL10.alGetError();
        int f = EXTEfx.alGenFilters();
        EXTEfx.alFilteri(f, EXTEfx.AL_FILTER_TYPE, EXTEfx.AL_FILTER_BANDPASS);
        EXTEfx.alFilterf(f, EXTEfx.AL_BANDPASS_GAIN, 0.95f);
        EXTEfx.alFilterf(f, EXTEfx.AL_BANDPASS_GAINLF, 0.30f);
        EXTEfx.alFilterf(f, EXTEfx.AL_BANDPASS_GAINHF, 0.35f);
        if (AL10.alGetError() != AL10.AL_NO_ERROR) {
            efxBroken = true;
            Quasium.LOGGER.warn("Jukebox filter could not be created; jukeboxes play unfiltered");
            return 0;
        }
        return f;
    }
}
