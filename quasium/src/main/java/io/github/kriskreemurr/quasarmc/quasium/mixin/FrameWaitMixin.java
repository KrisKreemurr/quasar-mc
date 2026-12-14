package io.github.kriskreemurr.quasarmc.quasium.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.renderpearl.api.device.GpuSurface;
import io.github.kriskreemurr.quasarmc.quasium.FrameStats;
import net.minecraft.client.FramerateLimiter;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Work time (F3 [Quasium]): time the render thread spends waiting - the FPS cap's sleep and presenting the frame
 * (blocks with vsync or when the GPU is behind) - is subtracted from each frame, so the work time shows real cost
 * and headroom even while capped.
 */
@Mixin(Minecraft.class)
public class FrameWaitMixin {
    @WrapOperation(method = "runTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/FramerateLimiter;limitDisplayFPS(I)V"))
    private void quasium$timeLimiter(int limit, Operation<Void> original) {
        long t = System.nanoTime();
        original.call(limit);
        FrameStats.waited(System.nanoTime() - t);
    }

    @WrapOperation(method = "runTick", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/api/device/GpuSurface;present()V"))
    private void quasium$timePresent(GpuSurface surface, Operation<Void> original) {
        long t = System.nanoTime();
        original.call(surface);
        FrameStats.waited(System.nanoTime() - t);
    }
}
