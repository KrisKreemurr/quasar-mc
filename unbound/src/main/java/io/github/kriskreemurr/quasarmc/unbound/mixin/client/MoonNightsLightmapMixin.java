package io.github.kriskreemurr.quasarmc.unbound.mixin.client;

import io.github.kriskreemurr.quasarmc.unbound.daycycle.MoonNights;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.minecraft.client.renderer.state.LightmapRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Full-moon nights look brighter, new-moon nights nearly black. See {@link MoonNights}. */
@Mixin(LightmapRenderStateExtractor.class)
public abstract class MoonNightsLightmapMixin {
    @Inject(method = "extract", at = @At("TAIL"))
    private void quasar$moonPhaseLook(LightmapRenderState state, float partialTicks, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (!state.needsUpdate || mc.level == null) return;
        state.skyFactor = Math.min(1f, state.skyFactor * MoonNights.skyFactorScale(mc.level));
    }
}
