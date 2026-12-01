package net.neoforged.neoforge.common.advancements.critereon;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.predicates.DataComponentPredicate;
import net.minecraft.core.component.predicates.DataComponentPredicate.ConcreteType;
import net.minecraft.core.component.predicates.DataComponentPredicate.Type;
import net.minecraft.world.item.ItemStack;

public class PiglinCurrencyItemPredicate implements DataComponentPredicate {
   public static final PiglinCurrencyItemPredicate INSTANCE = new PiglinCurrencyItemPredicate();
   public static final Codec<PiglinCurrencyItemPredicate> CODEC = MapCodec.unitCodec(INSTANCE);
   public static final Type<PiglinCurrencyItemPredicate> TYPE = new ConcreteType(CODEC);

   private PiglinCurrencyItemPredicate() {
   }

   public boolean matches(DataComponentGetter dataComponentGetter) {
      return dataComponentGetter instanceof ItemStack itemStack && itemStack.isPiglinCurrency();
   }
}
