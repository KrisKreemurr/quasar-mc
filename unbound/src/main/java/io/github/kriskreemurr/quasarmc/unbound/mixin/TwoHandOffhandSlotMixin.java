package io.github.kriskreemurr.quasarmc.unbound.mixin;

import io.github.kriskreemurr.quasarmc.unbound.twohand.TwoHanded;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Two-handed blocks can't go in the offhand slot: clicking, dragging and shift-clicking all check this. Both sides, so
 * the client doesn't predict a move the server refuses.
 */
@Mixin(Slot.class)
public abstract class TwoHandOffhandSlotMixin {
    @Shadow @Final public Container container;

    @Shadow public abstract int getContainerSlot();

    @Inject(method = "mayPlace", at = @At("HEAD"), cancellable = true)
    private void quasarmc$noTwoHandedInOffhand(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (this.container instanceof Inventory inv && this.getContainerSlot() == Inventory.SLOT_OFFHAND
                && TwoHanded.appliesTo(inv.player) && TwoHanded.twoHanded(stack)) {
            cir.setReturnValue(false);
        }
    }
}
