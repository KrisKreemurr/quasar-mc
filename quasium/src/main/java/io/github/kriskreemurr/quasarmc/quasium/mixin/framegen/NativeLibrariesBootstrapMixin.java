package io.github.kriskreemurr.quasarmc.quasium.mixin.framegen;

import com.mojang.blaze3d.platform.NativeLibrariesBootstrap;
import io.github.kriskreemurr.quasarmc.quasium.framegen.FrameGenNative;
import org.lwjgl.system.Configuration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Frame generation: just before Minecraft loads its Vulkan loader, start NVIDIA Streamline and hand LWJGL its
 * interposer instead (SDL then loads the same file). Only when frame generation is on in the Quasium settings and
 * everything checks out; otherwise Vulkan loads exactly as before.
 */
@Mixin(NativeLibrariesBootstrap.class)
public class NativeLibrariesBootstrapMixin {
    @Inject(method = "tryLoadingVulkan", at = @At("HEAD"))
    private static void quasium$streamline(CallbackInfoReturnable<Boolean> cir) {
        String interposer = FrameGenNative.boot();
        if (interposer != null && Configuration.VULKAN_LIBRARY_NAME.get() == null) {
            Configuration.VULKAN_LIBRARY_NAME.set(interposer);
        }
    }
}
