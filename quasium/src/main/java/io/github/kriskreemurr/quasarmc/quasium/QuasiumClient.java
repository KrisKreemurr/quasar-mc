package io.github.kriskreemurr.quasarmc.quasium;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

/** Quasium's client-only setup (key bindings). */
@Mod(value = Quasium.MODID, dist = Dist.CLIENT)
public class QuasiumClient {
    public QuasiumClient(IEventBus modEventBus) {
        io.github.kriskreemurr.quasarmc.quasium.client.F3Snapshot.register(modEventBus);
        // /jfr [seconds]: profile on demand (jfr-command-1)
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                io.github.kriskreemurr.quasarmc.quasium.client.ProfileCommand::register);
        // 26.4: F3 entries are a client registry, filled through the normal RegisterEvent
        modEventBus.addListener(net.neoforged.neoforge.registries.RegisterEvent.class, e -> e.register(
                net.minecraft.client.core.registries.ClientRegistries.DEBUG_SCREEN_ENTRY,
                net.minecraft.resources.Identifier.fromNamespaceAndPath(Quasium.MODID, "quasium"),
                io.github.kriskreemurr.quasarmc.quasium.entity.QuasiumDebugEntry::new));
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
        // 26.4: pipeline modifiers are a NeoForge client registry
        modEventBus.addListener(net.neoforged.neoforge.registries.RegisterEvent.class, e -> e.register(
                net.neoforged.neoforge.client.registries.NeoForgeClientRegistries.Keys.RENDER_PIPELINE_MODIFIER,
                io.github.kriskreemurr.quasarmc.quasium.shadow.PlayerShadows.DATA.identifier(),
                () -> io.github.kriskreemurr.quasarmc.quasium.shadow.PlayerShadows::modify));
    }
}
