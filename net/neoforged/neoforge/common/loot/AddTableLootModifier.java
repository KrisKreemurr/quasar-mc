package net.neoforged.neoforge.common.loot;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.NeoForgeMod;
import org.jetbrains.annotations.ApiStatus.Internal;

public class AddTableLootModifier extends LootModifier {
   @Internal
   public static final MapCodec<AddTableLootModifier> CODEC = RecordCodecBuilder.mapCodec(
      instance -> codecStart(instance)
         .and(ResourceKey.codec(Registries.LOOT_TABLE).fieldOf("table").forGetter(AddTableLootModifier::table))
         .apply(instance, AddTableLootModifier::new)
   );
   private final ResourceKey<LootTable> table;

   public AddTableLootModifier(Optional<Holder<LootItemCondition>> condition, int priority, ResourceKey<LootTable> table) {
      super(condition, priority);
      this.table = table;
   }

   public ResourceKey<LootTable> table() {
      return this.table;
   }

   @Override
   protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generatedLoot, LootContext context) {
      context.getResolver()
         .lookupOrThrow(Registries.LOOT_TABLE)
         .get(this.table)
         .ifPresent(
            extraTable -> ((LootTable)extraTable.value()).getRandomItemsRaw(context, LootTable.createStackSplitter(context.getLevel(), generatedLoot::add))
         );
      return generatedLoot;
   }

   @Override
   public MapCodec<? extends IGlobalLootModifier> codec() {
      return NeoForgeMod.ADD_TABLE_LOOT_MODIFIER_TYPE.get();
   }
}
