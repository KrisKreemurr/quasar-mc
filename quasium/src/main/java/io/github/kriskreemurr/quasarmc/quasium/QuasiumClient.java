package io.github.kriskreemurr.quasarmc.quasium;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

/** Quasium's client-only setup (key bindings). */
@Mod(value = Quasium.MODID, dist = Dist.CLIENT)
public class QuasiumClient {
    public QuasiumClient(IEventBus modEventBus) {
        io.github.kriskreemurr.quasarmc.quasium.client.F3Snapshot.register(modEventBus);
        // music only from jukeboxes, played through an old-speaker filter
        io.github.kriskreemurr.quasarmc.quasium.audio.JukeboxRadio.register();
        // player shadows: the entity-pipeline variant that writes skin-pixel positions and normals
        modEventBus.addListener((net.neoforged.neoforge.client.pipeline.RegisterPipelineModifiersEvent e) ->
                e.register(io.github.kriskreemurr.quasarmc.quasium.shadow.PlayerShadows.DATA,
                        io.github.kriskreemurr.quasarmc.quasium.shadow.PlayerShadows::modify));
    }
}
