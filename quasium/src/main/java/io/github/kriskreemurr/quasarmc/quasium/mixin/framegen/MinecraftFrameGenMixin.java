package io.github.kriskreemurr.quasarmc.quasium.mixin.framegen;

import io.github.kriskreemurr.quasarmc.quasium.framegen.FrameGen;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Frame generation: the top of each frame (Reflex sleep before input is read, frame generation state). */
@Mixin(Minecraft.class)
public class MinecraftFrameGenMixin {
    @Inject(method = "runTick", at = @At("HEAD"))
    private void quasium$frameStart(boolean advanceGameTime, CallbackInfo ci) {
        FrameGen.frameStart((Minecraft) (Object) this);
    }
}
