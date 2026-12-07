package io.github.kriskreemurr.quasarmc.quasium.mixin.framegen;

import com.mojang.renderpearl.backend.vulkan.VulkanDevice;
import com.mojang.renderpearl.backend.vulkan.VulkanGpuTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Frame generation: a texture's memory, for the handles Streamline is given. */
@Mixin(VulkanGpuTexture.class)
public interface VulkanGpuTextureAccessor {
    @Accessor("device")
    VulkanDevice quasium$device();

    @Accessor("vmaAllocation")
    long quasium$vmaAllocation();
}
