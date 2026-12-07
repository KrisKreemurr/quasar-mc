package io.github.kriskreemurr.quasarmc.unbound.mixin.client;

/** Extra render-state for someone asleep in an off-grid bed (added to LivingEntityRenderState). */
public interface OffGridSleeperState {
    /** body rotation while asleep, or NaN when not in an off-grid bed */
    float quasar$bedRot();
    /** model shift from the pillow to the feet (world x / z, blocks) */
    float quasar$shiftX();
    float quasar$shiftZ();
    void quasar$setBed(float rot, float shiftX, float shiftZ);
}
