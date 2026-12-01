package net.neoforged.neoforge.event;

import com.mojang.datafixers.util.Pair;
import java.util.List;
import java.util.Map;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap.Builder;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;
import org.jetbrains.annotations.ApiStatus.Internal;

public final class ModifyDefaultComponentsEvent extends Event implements IModBusEvent {
   private final Map<Item, ModifyDefaultComponentsEvent.Initializer> modifiersByItem;
   private final List<Pair<ModifyDefaultComponentsEvent.ItemWithComponentsPredicate, ModifyDefaultComponentsEvent.Initializer>> modifiersByPredicate;

   @Internal
   public ModifyDefaultComponentsEvent(
      Map<Item, ModifyDefaultComponentsEvent.Initializer> modifiersByItem,
      List<Pair<ModifyDefaultComponentsEvent.ItemWithComponentsPredicate, ModifyDefaultComponentsEvent.Initializer>> modifiersByPredicate
   ) {
      this.modifiersByItem = modifiersByItem;
      this.modifiersByPredicate = modifiersByPredicate;
   }

   public void modify(ItemLike item, ModifyDefaultComponentsEvent.Initializer patch) {
      this.modifiersByItem.merge(item.asItem(), patch, ModifyDefaultComponentsEvent.Initializer::andThen);
   }

   public void modifyMatching(ModifyDefaultComponentsEvent.ItemWithComponentsPredicate predicate, ModifyDefaultComponentsEvent.Initializer patch) {
      this.modifiersByPredicate.add(Pair.of(predicate, patch));
   }

   @FunctionalInterface
   public interface Initializer {
      void run(Builder var1, Provider var2, Item var3);

      default ModifyDefaultComponentsEvent.Initializer andThen(ModifyDefaultComponentsEvent.Initializer other) {
         return (components, context, key) -> {
            this.run(components, context, key);
            other.run(components, context, key);
         };
      }
   }

   @FunctionalInterface
   public interface ItemWithComponentsPredicate {
      boolean test(Item var1, DataComponentGetter var2);
   }
}
