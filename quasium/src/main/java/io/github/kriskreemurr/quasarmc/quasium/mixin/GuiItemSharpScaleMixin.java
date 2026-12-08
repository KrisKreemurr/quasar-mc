package io.github.kriskreemurr.quasarmc.quasium.mixin;

import com.mojang.renderpearl.api.textures.FilterMode;
import io.github.kriskreemurr.quasarmc.quasium.QuasiumConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.GuiRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * "Sharp bilinear" GUI items. Vanilla renders each inventory item into an atlas slot of
 * 16 x GUI-scale pixels with nearest filtering, so a 32x item texture at GUI scale 3 lands on
 * 1.5 screen pixels per texel and comes out 1-2-1-2 pixels wide. At odd GUI scales we render the
 * slot at the next even scale instead (every texel a whole number of atlas pixels) and blit it
 * with linear filtering: each texel stays a solid, equal-sized block and only the half pixel
 * where two texels meet is blended. Even scales stay exactly vanilla.
 */
@Mixin(GuiRenderer.class)
public abstract class GuiItemSharpScaleMixin {
    private static boolean quasarmc$oversample() {
        return QuasiumConfig.sharpItems && Minecraft.getInstance().getWindow().getGuiScale() % 2 == 1;
    }

    @ModifyArg(method = "prepareItemElements", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/render/GuiRenderer;prepareItemAtlas(Ljava/util/Set;I)Lnet/minecraft/client/gui/render/GuiItemAtlas;"),
            index = 1)
    private int quasarmc$evenSlotSize(int slotSize) {
        return quasarmc$oversample() ? slotSize + 16 : slotSize;
    }

    @ModifyArg(method = "submitBlitFromItemAtlas", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/systems/SamplerCache;getRepeat(Lcom/mojang/renderpearl/api/textures/FilterMode;)Lcom/mojang/renderpearl/api/textures/GpuSampler;"),
            index = 0)
    private FilterMode quasarmc$smoothDownscale(FilterMode mode) {
        return quasarmc$oversample() ? FilterMode.LINEAR : mode;
    }
}
