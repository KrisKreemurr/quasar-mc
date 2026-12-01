package io.github.kriskreemurr.quasarmc.unbound.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.kriskreemurr.quasarmc.unbound.offgrid.OffGrid;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Off-grid carpets hold you up like vanilla carpets: their collision joins the entity colliders. */
@Mixin(Entity.class)
public class OffGridCarpetCollisionMixin {
    private static final String GET = "Lnet/minecraft/world/level/Level;getEntityCollisions(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;";

    /** moving (instance method) */
    @WrapOperation(method = "collide", at = @At(value = "INVOKE", target = GET))
    private List<VoxelShape> quasarmc$carpetsMove(Level level, Entity source, AABB area, Operation<List<VoxelShape>> original) {
        return OffGrid.withCarpets(original.call(level, source, area), source, level, area);
    }

    /** ground checks and other collider lookups (static method) */
    @WrapOperation(method = "collectAllColliders", at = @At(value = "INVOKE", target = GET))
    private static List<VoxelShape> quasarmc$carpetsAll(Level level, Entity source, AABB area, Operation<List<VoxelShape>> original) {
        return OffGrid.withCarpets(original.call(level, source, area), source, level, area);
    }
}
