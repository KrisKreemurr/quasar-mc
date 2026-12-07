package io.github.kriskreemurr.quasarmc.unbound.mixin;

import io.github.kriskreemurr.quasarmc.unbound.daycycle.MoonNights;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Dark moons darken the night sky light (new moon: 0 outside). See {@link MoonNights}. */
@Mixin(Level.class)
public abstract class MoonNightsLevelMixin {
    @Shadow private int skyDarken;

    @Inject(method = "updateSkyBrightness", at = @At("TAIL"))
    private void quasar$moonPhaseDarkness(CallbackInfo ci) {
        int extra = MoonNights.extraDarken((Level) (Object) this, this.skyDarken);
        if (extra > 0) this.skyDarken = Math.min(15, this.skyDarken + extra);
    }
}
