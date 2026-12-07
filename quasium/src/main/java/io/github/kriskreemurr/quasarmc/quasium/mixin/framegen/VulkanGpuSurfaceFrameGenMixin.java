package io.github.kriskreemurr.quasarmc.quasium.mixin.framegen;

import com.mojang.renderpearl.backend.vulkan.VulkanGpuSurface;
import io.github.kriskreemurr.quasarmc.quasium.framegen.FrameGenNative;
import it.unimi.dsi.fastutil.longs.LongList;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Frame generation: Streamline is told about every new swapchain, and gets PC Latency markers around present. */
@Mixin(VulkanGpuSurface.class)
public class VulkanGpuSurfaceFrameGenMixin {
    @Shadow @Final private LongList swapchainImages;
    @Shadow @Final private int swapchainImageFormat;
    @Shadow private int swapchainWidth;
    @Shadow private int swapchainHeight;

    @Inject(method = "configure", at = @At("RETURN"))
    private void quasium$swapchainChanged(CallbackInfo ci) {
        FrameGenNative.swapchainChanged(swapchainImages.size(), swapchainWidth, swapchainHeight, swapchainImageFormat);
    }

    @Inject(method = "present", at = @At("HEAD"))
    private void quasium$presentStart(CallbackInfo ci) {
        FrameGenNative.marker(2);
        FrameGenNative.marker(3);
    }

    @Inject(method = "present", at = @At("RETURN"))
    private void quasium$presentEnd(CallbackInfo ci) {
        FrameGenNative.marker(4);
    }
}
