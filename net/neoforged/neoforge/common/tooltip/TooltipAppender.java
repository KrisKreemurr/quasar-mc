package net.neoforged.neoforge.common.tooltip;

import java.util.function.Consumer;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.component.TooltipProvider;
import net.minecraft.world.item.component.TooltipProvider.Getter;
import org.jspecify.annotations.Nullable;

public interface TooltipAppender {
   void append(ItemStack var1, TooltipContext var2, TooltipDisplay var3, @Nullable Player var4, TooltipFlag var5, Consumer<Component> var6);

   static <T extends TooltipProvider> TooltipAppender createComponentAppender(DataComponentType<T> type) {
      return (stack, context, display, var4, flag, builder) -> stack.addToTooltip(type, context, display, builder, flag);
   }

   static <T> TooltipAppender createComponentAppender(DataComponentType<T> type, Getter<T> tooltipGetter) {
      return (stack, context, display, var5, flag, builder) -> stack.addToTooltip(type, tooltipGetter, context, display, builder, flag);
   }
}
