package net.neoforged.neoforge.common.loot;

import com.mojang.datafixers.Products.P2;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder.Instance;
import com.mojang.serialization.codecs.RecordCodecBuilder.Mu;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

public abstract class LootModifier implements IGlobalLootModifier {
   protected final Optional<Holder<LootItemCondition>> condition;
   protected final int priority;

   protected static <T extends LootModifier> P2<Mu<T>, Optional<Holder<LootItemCondition>>, Integer> codecStart(Instance<T> instance) {
      return instance.group(
         LootItemCondition.CODEC.optionalFieldOf("condition").forGetter(lm -> lm.condition),
         Codec.INT.optionalFieldOf("priority", 1000).forGetter(lm -> lm.priority)
      );
   }

   protected LootModifier(Optional<Holder<LootItemCondition>> condition, int priority) {
      this.condition = condition;
      this.priority = priority;
   }

   @Override
   public final ObjectArrayList<ItemStack> apply(ObjectArrayList<ItemStack> generatedLoot, LootContext context) {
      return !this.condition.isEmpty() && !((LootItemCondition)this.condition.get().value()).test(context)
         ? generatedLoot
         : this.doApply(generatedLoot, context);
   }

   @Override
   public int priority() {
      return this.priority;
   }

   protected abstract ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> var1, LootContext var2);
}
