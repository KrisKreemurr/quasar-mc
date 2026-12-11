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
        // spot light colours: redraw once per tick, only where a colour really changed
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                (net.neoforged.neoforge.client.event.ClientTickEvent.Post e) ->
                        io.github.kriskreemurr.quasarmc.quasium.light.LightColorHooks.flush());
        // colored light baked into terrain when Quasar Meshelium can't draw it (GPUs without mesh shaders)
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                (net.neoforged.neoforge.client.event.ClientTickEvent.Post e) ->
                        io.github.kriskreemurr.quasarmc.quasium.light.VanillaColorLight.tick());
        // spot light colours (fairy lights) belong to the world being left
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                (net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut e) ->
                        io.github.kriskreemurr.quasarmc.quasium.light.LightColorHooks.clearAll(null));
        // mob meshes: the renderer that draws kept mob meshes (a game-bus event in 26.3)
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                io.github.kriskreemurr.quasarmc.quasium.entity.MobMeshes::register);
        // player shadows: the entity-pipeline variant that writes skin-pixel positions and normals
        modEventBus.addListener((net.neoforged.neoforge.client.pipeline.RegisterPipelineModifiersEvent e) ->
                e.register(io.github.kriskreemurr.quasarmc.quasium.shadow.PlayerShadows.DATA,
                        io.github.kriskreemurr.quasarmc.quasium.shadow.PlayerShadows::modify));
    }
}
