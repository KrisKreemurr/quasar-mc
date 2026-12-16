package io.github.kriskreemurr.quasarmc.quasium.entity;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.debug.DebugGroup;
import net.minecraft.client.gui.components.debug.DebugScreenDisplayer;
import net.minecraft.client.gui.components.debug.DebugScreenEntry;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;

/** F3 lines for Quasium. */
public class QuasiumDebugEntry implements DebugScreenEntry {
    // 26.4: F3 text is grouped; Quasium gets its own titled, pink group
    private static final DebugGroup GROUP = DebugGroup.Builder.titled("Quasium").withAccentColor(0xFF55FF).build();

    @Override
    public void display(DebugScreenDisplayer displayer, @Nullable Level level, @Nullable LevelChunk a, @Nullable LevelChunk b) {
        displayer.addToGroup(GROUP, io.github.kriskreemurr.quasarmc.quasium.FrameStats.line1());
        String lows = io.github.kriskreemurr.quasarmc.quasium.FrameStats.line2();
        if (!lows.isEmpty()) displayer.addToGroup(GROUP, lows);
        String work = io.github.kriskreemurr.quasarmc.quasium.FrameStats.line3();
        if (!work.isEmpty()) displayer.addToGroup(GROUP, work);
        displayer.addToGroup(GROUP, EntityLod.f3Line());
        displayer.addToGroup(GROUP, MobMeshes.f3Line());
        displayer.addToGroup(GROUP, io.github.kriskreemurr.quasarmc.quasium.light.RoundLight.f3Line());
        String roundSplit = io.github.kriskreemurr.quasarmc.quasium.light.RoundLight.f3Split();
        if (roundSplit != null) displayer.addToGroup(GROUP, roundSplit);
        displayer.addToGroup(GROUP, io.github.kriskreemurr.quasarmc.quasium.light.LightColorHooks.f3Line());
        displayer.addToGroup(GROUP, io.github.kriskreemurr.quasarmc.quasium.light.DynamicLights.f3Line());
        displayer.addToGroup(GROUP, io.github.kriskreemurr.quasarmc.quasium.shadow.PlayerShadows.f3Line());
        displayer.addToGroup(GROUP, io.github.kriskreemurr.quasarmc.quasium.shadow.AvatarImpostors.f3Line());
        displayer.addToGroup(GROUP, io.github.kriskreemurr.quasarmc.quasium.shadow.AmbientOcclusion.debugLine());
        displayer.addToGroup(GROUP, io.github.kriskreemurr.quasarmc.quasium.debug.GpuTimers.f3Line());
        displayer.addToGroup(GROUP, io.github.kriskreemurr.quasarmc.quasium.particle.ParticleCulling.f3Line());
        displayer.addToGroup(GROUP, io.github.kriskreemurr.quasarmc.quasium.world.BlockEntitySections.f3Line());
        displayer.addToGroup(GROUP, io.github.kriskreemurr.quasarmc.quasium.framegen.FrameGen.f3Line());
        String portals = portalLine();
        if (portals != null) displayer.addToGroup(GROUP, portals);
        String train = trainLine();
        if (train != null) displayer.addToGroup(GROUP, train);
        String meshes = contraptionLine();
        if (meshes != null) displayer.addToGroup(GROUP, meshes);
    }

    // Quasar Immersive Portals' timing line, looked up by name so Quasium does not depend on the portal mod
    private static java.lang.reflect.Method portalLineMethod;
    private static boolean portalLookupDone;

    private static String portalLine() {
        if (!portalLookupDone) {
            portalLookupDone = true;
            try {
                Class<?> c = Class.forName("qouteall.imm_ptl.core.render.quasar.PortalViewRenderer", false,
                        QuasiumDebugEntry.class.getClassLoader());
                portalLineMethod = c.getMethod("f3Line");
            } catch (Throwable ignored) {
                portalLineMethod = null;
            }
        }
        if (portalLineMethod == null) return null;
        try {
            return (String) portalLineMethod.invoke(null);
        } catch (Throwable t) {
            portalLineMethod = null;
            return null;
        }
    }

    // Quasar Create's train smoothness line, looked up by name so Quasium does not depend on Create
    private static java.lang.reflect.Method trainLineMethod;
    private static boolean trainLookupDone;

    private static String trainLine() {
        if (!trainLookupDone) {
            trainLookupDone = true;
            try {
                Class<?> c = Class.forName("com.simibubi.create.content.trains.entity.TrainJitterStats", false,
                        QuasiumDebugEntry.class.getClassLoader());
                trainLineMethod = c.getMethod("f3Line");
            } catch (Throwable ignored) {
                trainLineMethod = null;
            }
        }
        if (trainLineMethod == null) return null;
        try {
            return (String) trainLineMethod.invoke(null);
        } catch (Throwable t) {
            trainLineMethod = null;
            return null;
        }
    }

    // Quasar Create's cached contraption mesh line
    private static java.lang.reflect.Method contraptionLineMethod;
    private static boolean contraptionLookupDone;

    private static String contraptionLine() {
        if (!contraptionLookupDone) {
            contraptionLookupDone = true;
            try {
                Class<?> c = Class.forName("com.simibubi.create.content.contraptions.render.mesh.ContraptionMeshes", false,
                        QuasiumDebugEntry.class.getClassLoader());
                contraptionLineMethod = c.getMethod("f3Line");
            } catch (Throwable ignored) {
                contraptionLineMethod = null;
            }
        }
        if (contraptionLineMethod == null) return null;
        try {
            return (String) contraptionLineMethod.invoke(null);
        } catch (Throwable t) {
            contraptionLineMethod = null;
            return null;
        }
    }

    @Override
    public boolean isAllowed(boolean reducedDebugInfo) {
        return true;
    }
}
