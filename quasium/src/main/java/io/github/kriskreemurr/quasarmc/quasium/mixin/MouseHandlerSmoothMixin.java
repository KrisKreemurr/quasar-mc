package io.github.kriskreemurr.quasarmc.quasium.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.kriskreemurr.quasarmc.quasium.QuasiumConfig;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Quasium Smooth Camera (Voices of the Void style): mouse movement still turns the camera at once, but the last part of
 * each movement eases in instead of stopping dead. Every frame the camera turns by a fraction of what is still owed,
 * exp(-dt / tau), so it feels the same at any frame rate. Snappy: tau 35 ms; Smooth: 70 ms. Not vanilla's cinematic
 * camera (which is slow and floaty). require = 0: if the method moved in a new version the setting just does nothing.
 */
@Mixin(MouseHandler.class)
public class MouseHandlerSmoothMixin {
    @Unique private static double quasium$owedX, quasium$owedY;
    @Unique private static long quasium$last;

    @WrapOperation(method = "turnPlayer", require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"))
    private void quasium$smooth(LocalPlayer player, double dx, double dy, Operation<Void> original) {
        int mode = QuasiumConfig.smoothCamera;
        long now = System.nanoTime();
        double dt = quasium$last == 0 ? 1.0 / 60.0 : Math.min(0.1, (now - quasium$last) / 1e9);
        quasium$last = now;
        if (mode == 0) {
            quasium$owedX = quasium$owedY = 0;
            original.call(player, dx, dy);
            return;
        }
        double tau = mode == 1 ? 0.035 : 0.070;
        quasium$owedX += dx;
        quasium$owedY += dy;
        double k = 1.0 - Math.exp(-dt / tau);
        double ax = quasium$owedX * k, ay = quasium$owedY * k;
        quasium$owedX -= ax;
        quasium$owedY -= ay;
        if (Math.abs(quasium$owedX) < 1e-4) quasium$owedX = 0;
        if (Math.abs(quasium$owedY) < 1e-4) quasium$owedY = 0;
        original.call(player, ax, ay);
    }
}
