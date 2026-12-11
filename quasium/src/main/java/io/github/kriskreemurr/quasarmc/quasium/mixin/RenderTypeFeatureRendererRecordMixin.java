package io.github.kriskreemurr.quasarmc.quasium.mixin;

import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.kriskreemurr.quasarmc.quasium.entity.MobMeshes;
import net.minecraft.client.renderer.feature.RenderTypeFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Quasium mob-mesh-1: while a mob is recorded, its vertex writes go to the recorder (see {@link MobMeshes}). */
@Mixin(RenderTypeFeatureRenderer.class)
public abstract class RenderTypeFeatureRendererRecordMixin {
    @Inject(method = "getVertexBuilder", at = @At("HEAD"), cancellable = true)
    private void quasium$record(RenderType type, CallbackInfoReturnable<VertexConsumer> cir) {
        MobMeshes.Recorder r = MobMeshes.recording;
        if (r != null) cir.setReturnValue(r.builderFor(type));
    }
}
