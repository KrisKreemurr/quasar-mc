package io.github.kriskreemurr.quasarmc.studio.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import io.github.kriskreemurr.quasarmc.core.render.HiddenEntities;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.world.entity.Entity;

/** Skips drawing the entity Quasar Studio hides (the player while the free camera is out). */
@Mixin(LevelExtractor.class)
public class LevelExtractorHideMixin {
    @Inject(method = "isEntityVisible", at = @At("HEAD"), cancellable = true)
    private void quasarstudio$hide(Entity entity, Frustum frustum, double camX, double camY, double camZ,
                                   float partialTicks, long chunkFadeDuration, CallbackInfoReturnable<Boolean> cir) {
        if (HiddenEntities.isHidden(entity.getId())) cir.setReturnValue(false);
    }
}
