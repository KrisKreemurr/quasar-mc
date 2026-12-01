package net.neoforged.neoforge.common.util;

import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.jspecify.annotations.Nullable;

public interface AttributeTooltipContext extends TooltipContext {
   TooltipDisplay tooltipDisplay();

   TooltipFlag flag();

   static AttributeTooltipContext of(@Nullable final Player player, final TooltipContext itemCtx, final TooltipDisplay tooltipDisplay, final TooltipFlag flag) {
      return new AttributeTooltipContext() {
         @Nullable
         public Provider registries() {
            return itemCtx.registries();
         }

         public float tickRate() {
            return itemCtx.tickRate();
         }

         @Nullable
         public MapItemSavedData mapData(MapId id) {
            return itemCtx.mapData(id);
         }

         @Nullable
         public Level level() {
            return itemCtx.level();
         }

         public boolean isPeaceful() {
            return itemCtx.isPeaceful();
         }

         @Nullable
         public Player player() {
            return player;
         }

         @Override
         public TooltipDisplay tooltipDisplay() {
            return tooltipDisplay;
         }

         @Override
         public TooltipFlag flag() {
            return flag;
         }
      };
   }
}
