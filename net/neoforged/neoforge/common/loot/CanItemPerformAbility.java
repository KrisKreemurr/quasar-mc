package net.neoforged.neoforge.common.loot;

import com.google.common.collect.ImmutableSet;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Set;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition.Builder;
import net.neoforged.neoforge.common.ItemAbility;

public class CanItemPerformAbility implements LootItemCondition {
   public static MapCodec<CanItemPerformAbility> CODEC = RecordCodecBuilder.mapCodec(
      builder -> builder.group(ItemAbility.CODEC.fieldOf("ability").forGetter(action -> action.ability)).apply(builder, CanItemPerformAbility::new)
   );
   final ItemAbility ability;

   public CanItemPerformAbility(ItemAbility ability) {
      this.ability = ability;
   }

   public MapCodec<? extends LootItemCondition> codec() {
      return CODEC;
   }

   public Set<ContextKey<?>> getReferencedContextParams() {
      return ImmutableSet.of(LootContextParams.TOOL);
   }

   public boolean test(LootContext lootContext) {
      ItemInstance stack = (ItemInstance)lootContext.getOptional(LootContextParams.TOOL);
      return stack != null && stack.canPerformAction(this.ability);
   }

   public static Builder canItemPerformAbility(ItemAbility action) {
      return () -> new CanItemPerformAbility(action);
   }
}
