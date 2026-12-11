package io.github.kriskreemurr.quasarmc.quasium.mixin;

import io.github.kriskreemurr.quasarmc.quasium.entity.MobMeshes;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Quasium mob-mesh-1: which entity a render state was extracted from. */
@Mixin(EntityRenderState.class)
public abstract class EntityRenderStateMeshMixin implements MobMeshes.StateRef {
    @Unique private Entity quasium$entity;

    @Override public Entity quasium$entity() { return quasium$entity; }
    @Override public void quasium$setEntity(Entity e) { quasium$entity = e; }
}
