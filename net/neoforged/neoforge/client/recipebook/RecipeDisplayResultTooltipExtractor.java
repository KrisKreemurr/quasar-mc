package net.neoforged.neoforge.client.recipebook;

import com.mojang.datafixers.util.Function4;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.network.chat.Component;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.crafting.display.DisplayContentsFactory;
import net.minecraft.world.item.crafting.display.SlotDisplay;

@FunctionalInterface
public interface RecipeDisplayResultTooltipExtractor {
   Stream<Component> extract(SlotDisplay var1, ContextMap var2, TooltipContext var3, TooltipFlag var4);

   static <STACK> RecipeDisplayResultTooltipExtractor forStack(
      DisplayContentsFactory<STACK> contentsFactory, Function4<STACK, TooltipContext, Player, TooltipFlag, List<Component>> tooltipGetter
   ) {
      return (result, recipeContext, context, tooltipFlag) -> result.resolve(recipeContext, contentsFactory)
         .flatMap(stack -> ((List)tooltipGetter.apply(stack, context, context.player(), tooltipFlag)).stream());
   }
}
