package io.github.kriskreemurr.quasarmc.studio.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import io.github.kriskreemurr.quasarmc.studio.client.StudioLook;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;

/** While Studio's right-click look is held, mouse motion turns the camera instead of moving the cursor. */
@Mixin(MouseHandler.class)
public class MouseHandlerLookMixin {
    @Inject(method = "onMove", at = @At("HEAD"), cancellable = true)
    private void quasarstudio$look(long handle, double xpos, double ypos, double xrel, double yrel, CallbackInfo ci) {
        if (!StudioLook.looking()) return;
        if (handle == Minecraft.getInstance().getWindow().handle()) StudioLook.addMotion(xrel, yrel);
        ci.cancel();
    }
}
