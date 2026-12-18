package io.github.kriskreemurr.quasarmc.quasium.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import io.github.kriskreemurr.quasarmc.quasium.firstperson.QuasarFirstPerson;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.world.entity.Entity;

/** quasar-fp-1: in first person, extract your own player like any other (vanilla skips the camera entity). */
@Mixin(LevelExtractor.class)
public class FirstPersonBodyMixin {
    @Inject(method = "extractVisibleEntities", at = @At("HEAD"))
    private void quasium$fpBegin(Camera camera, Frustum frustum, DeltaTracker deltaTracker, LevelRenderState output,
                                 CallbackInfo ci) {
        QuasarFirstPerson.beginFrame();
    }

    @ModifyExpressionValue(method = "extractVisibleEntities",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;isDetached()Z"))
    private boolean quasium$fpDrawSelf(boolean detached) {
        return detached || QuasarFirstPerson.active();
    }

    @WrapOperation(method = "extractVisibleEntities", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/extract/LevelExtractor;extractEntity(Lnet/minecraft/world/entity/Entity;F)Lnet/minecraft/client/renderer/entity/state/EntityRenderState;"))
    private EntityRenderState quasium$fpPlaceBody(LevelExtractor self, Entity entity, float partialTicks,
                                                  Operation<EntityRenderState> original) {
        EntityRenderState state = original.call(self, entity, partialTicks);
        Minecraft mc = Minecraft.getInstance();
        if (state != null && entity == mc.player && QuasarFirstPerson.active())
            QuasarFirstPerson.placeBody(state, mc.player);
        return state;
    }
}
