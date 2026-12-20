package io.github.kriskreemurr.quasarmc.unbound.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Lets a ghost death drop items and XP exactly like a vanilla death (keepInventory, curses, LivingDropsEvent). */
@Mixin(LivingEntity.class)
public interface LivingEntityDeathLootInvoker {
    @Invoker("dropAllDeathLoot")
    void quasar$dropAllDeathLoot(ServerLevel level, DamageSource source);
}
