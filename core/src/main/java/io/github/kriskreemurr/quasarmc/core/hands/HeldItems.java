package io.github.kriskreemurr.quasarmc.core.hands;

import java.util.function.Predicate;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * What an entity really has in its hands, for systems outside the mod that owns the hand rules (held light, ...).
 * Quasar Unbound plugs in its two-handed block rule here: while the offhand is disabled, the offhand item is put away
 * and counts as empty (a hidden torch gives no light).
 */
public final class HeldItems {
    private HeldItems() {}

    /** true while this entity's offhand item is put away; set by the mod that owns the rule */
    private static volatile Predicate<LivingEntity> offhandHidden = e -> false;

    public static void setOffhandHiddenRule(Predicate<LivingEntity> rule) {
        offhandHidden = rule == null ? e -> false : rule;
    }

    public static boolean offhandHidden(LivingEntity entity) {
        return offhandHidden.test(entity);
    }

    /** the offhand item, or empty while it is put away */
    public static ItemStack offhand(LivingEntity entity) {
        return offhandHidden(entity) ? ItemStack.EMPTY : entity.getOffhandItem();
    }
}
