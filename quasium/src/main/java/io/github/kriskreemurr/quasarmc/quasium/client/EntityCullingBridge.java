package io.github.kriskreemurr.quasarmc.quasium.client;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

import net.minecraft.world.entity.Entity;

/**
 * Reads EntityCulling's (tr7zw) per-entity occlusion result without depending on the mod.
 *
 * <p>EntityCulling traces from the camera to every entity's hitbox on a background thread and stores the answer on
 * the entity ({@code dev.tr7zw.entityculling.access.Cullable}). The main view already skips entities it marks hidden;
 * Quasium's own passes (impostor card pictures, avatar sun shadows) didn't ask, so a player sealed inside a house
 * still cost a card refresh and a shadow build every update. Same test as EntityCulling's render check:
 * {@code isCulled() && !isForcedVisible()}. Occlusion only: an entity merely outside the view frustum is not hidden.
 * Without the mod (or if its API changes) everything counts as visible.</p>
 */
public final class EntityCullingBridge {
    private static Class<?> cullable;
    private static MethodHandle isCulled, isForcedVisible;
    private static boolean looked, broken;

    private EntityCullingBridge() {}

    /** True if EntityCulling says no line of sight from the camera reaches this entity right now. */
    public static boolean hidden(Entity e) {
        if (e == null || broken) return false;
        if (!looked) lookUp();
        if (cullable == null || !cullable.isInstance(e)) return false;
        try {
            return (boolean) isCulled.invoke(e) && !(boolean) isForcedVisible.invoke(e);
        } catch (Throwable t) {
            broken = true;
            return false;
        }
    }

    private static synchronized void lookUp() {
        if (looked) return;
        try {
            Class<?> c = Class.forName("dev.tr7zw.entityculling.access.Cullable", false,
                    Entity.class.getClassLoader()); // the loader that sees the interface mixed into Entity
            MethodHandles.Lookup l = MethodHandles.publicLookup();
            MethodType bool = MethodType.methodType(boolean.class);
            isCulled = l.findVirtual(c, "isCulled", bool).asType(MethodType.methodType(boolean.class, Object.class));
            isForcedVisible = l.findVirtual(c, "isForcedVisible", bool).asType(MethodType.methodType(boolean.class, Object.class));
            cullable = c;
        } catch (Throwable t) {
            cullable = null;
        }
        looked = true;
    }
}
