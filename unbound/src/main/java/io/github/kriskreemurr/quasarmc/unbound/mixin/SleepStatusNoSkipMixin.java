package io.github.kriskreemurr.quasarmc.unbound.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;

import io.github.kriskreemurr.quasarmc.unbound.UnboundConfig;
import net.minecraft.server.players.SleepStatus;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Sleep rework: vanilla's "enough players slept long enough" check is what jumps the clock to morning and wakes
 * everyone (ServerLevel.tick). It's never true now: sleeping fast-forwards the clock instead (SleepRework).
 * SleepStatus is only used by ServerLevel, and only overworld beds can be slept in.
 */
@Mixin(SleepStatus.class)
public abstract class SleepStatusNoSkipMixin {
    @ModifyReturnValue(method = "areEnoughDeepSleeping(ILjava/util/List;)Z", at = @At("RETURN"))
    private boolean quasarmc$noInstantSkip(boolean enough) {
        return enough && !UnboundConfig.sleepRework;
    }
}
