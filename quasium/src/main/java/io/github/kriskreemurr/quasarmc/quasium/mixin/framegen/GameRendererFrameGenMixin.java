package io.github.kriskreemurr.quasarmc.quasium.mixin.framegen;

import com.llamalad7.mixinextras.sugar.Local;
import io.github.kriskreemurr.quasarmc.quasium.framegen.FrameGen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Frame generation: where in Minecraft's frame the inputs are recorded (see FrameGen). */
@Mixin(GameRenderer.class)
public class GameRendererFrameGenMixin {
    @Inject(method = "render", at = @At("HEAD"))
    private void quasium$renderStart(CallbackInfo ci) {
        FrameGen.renderStart();
    }

    /** The level's projection with view bobbing / nausea, as the world is drawn with it. */
    @ModifyArg(method = "renderLevel", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/ProjectionMatrixBuffer;getBuffer(Lorg/joml/Matrix4f;)Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;"))
    private Matrix4f quasium$levelProjection(Matrix4f projection) {
        FrameGen.levelProjection(projection);
        return projection;
    }

    /** World drawn, hand not yet (it clears depth first): depth + motion vectors. */
    @Inject(method = "render3dHud", at = @At("HEAD"))
    private void quasium$afterLevel(CallbackInfo ci, @Local(argsOnly = true) CameraRenderState camera) {
        FrameGen.afterLevel(camera);
    }

    /** Post effects done, HUD next: HUD-less colour, then the frame goes to Streamline. */
    @Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/fog/FogRenderer;endFrame()V"))
    private void quasium$beforeGui(CallbackInfo ci) {
        FrameGen.beforeGui();
    }
}
