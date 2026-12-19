package io.github.kriskreemurr.quasarmc.quasium.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import io.github.kriskreemurr.quasarmc.quasium.firstperson.QuasarFirstPerson;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.client.renderer.state.level.LevelRenderState;

/** quasar-fp-1: in first person, extract your own player like any other (vanilla skips the camera entity). */
@Mixin(LevelExtractor.class)
public class FirstPersonBodyMixin {
    @Inject(method = "extractVisibleEntities", at = @At("HEAD"))
    private void quasium$fpBegin(Camera camera, Frustum frustum, DeltaTracker deltaTracker, LevelRenderState output,
                                 CallbackInfo ci) {
        QuasarFirstPerson.beginFrame();
    }

    // quasar-fp-3: remember your own player's state for this frame's main view, so its vanilla head can be hidden
    @com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(method = "extractVisibleEntities", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/extract/LevelExtractor;extractEntity(Lnet/minecraft/world/entity/Entity;F)Lnet/minecraft/client/renderer/entity/state/EntityRenderState;"))
    private net.minecraft.client.renderer.entity.state.EntityRenderState quasium$fpMarkSelf(LevelExtractor self,
            net.minecraft.world.entity.Entity entity, float partialTicks,
            com.llamalad7.mixinextras.injector.wrapoperation.Operation<net.minecraft.client.renderer.entity.state.EntityRenderState> original) {
        net.minecraft.client.renderer.entity.state.EntityRenderState state = original.call(self, entity, partialTicks);
        if (entity == net.minecraft.client.Minecraft.getInstance().player)
            QuasarFirstPerson.mainViewState = QuasarFirstPerson.active() ? state : null;
        return state;
    }

    @ModifyExpressionValue(method = "extractVisibleEntities",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;isDetached()Z"))
    private boolean quasium$fpDrawSelf(boolean detached) {
        return detached || QuasarFirstPerson.active();
    }
}
