package io.github.kriskreemurr.quasarmc.quasium.mixin;

import io.github.kriskreemurr.quasarmc.quasium.entity.MobMeshes;
import net.minecraft.client.renderer.feature.FeatureFrameContext;
import net.minecraft.client.renderer.feature.FeatureRendererMap;
import net.minecraft.client.renderer.feature.FeatureRendererType;
import net.minecraft.client.renderer.feature.RenderTypeFeatureRenderer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/** Quasium mob-mesh-1: a mob whose parts go through a renderer the recorder can't catch is left to vanilla. */
@Mixin(targets = "net.minecraft.client.renderer.feature.FeatureRenderDispatcher$PreparedGroup")
public abstract class PreparedGroupRecordMixin {
    @Shadow @Final private FeatureRendererType<?> featureType;

    @Inject(method = "prepare", at = @At("HEAD"))
    private void quasium$checkRecordable(FeatureFrameContext context, FeatureRendererMap renderers, List<?> submits, CallbackInfo ci) {
        MobMeshes.Recorder r = MobMeshes.recording;
        if (r == null) return;
        Object renderer = renderers.getOrThrow((FeatureRendererType) featureType);
        if (!(renderer instanceof RenderTypeFeatureRenderer)) r.unsupported = true;
    }
}
