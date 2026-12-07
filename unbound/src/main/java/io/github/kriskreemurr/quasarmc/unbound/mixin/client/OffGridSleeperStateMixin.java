package io.github.kriskreemurr.quasarmc.unbound.mixin.client;

import io.github.kriskreemurr.quasarmc.unbound.client.OffGridSleeperState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(LivingEntityRenderState.class)
public abstract class OffGridSleeperStateMixin implements OffGridSleeperState {
    @Unique private float quasar$bedRot = Float.NaN;
    @Unique private float quasar$shiftX, quasar$shiftZ;

    @Override public float quasar$bedRot() { return quasar$bedRot; }
    @Override public float quasar$shiftX() { return quasar$shiftX; }
    @Override public float quasar$shiftZ() { return quasar$shiftZ; }
    @Override public void quasar$setBed(float rot, float shiftX, float shiftZ) {
        quasar$bedRot = rot;
        quasar$shiftX = shiftX;
        quasar$shiftZ = shiftZ;
    }
}
