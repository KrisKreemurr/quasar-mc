package net.neoforged.neoforge.event.entity.player;

import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.ICancellableEvent;
import org.jetbrains.annotations.ApiStatus.Internal;

public abstract class PlayerSwitchHotbarSlotEvent extends PlayerEvent {
   private final int oldSlotIndex;
   private final int newSlotIndex;

   private PlayerSwitchHotbarSlotEvent(Player player, int oldSlotIndex, int newSlotIndex) {
      super(player);
      this.oldSlotIndex = oldSlotIndex;
      this.newSlotIndex = newSlotIndex;
   }

   public int getOldSlotIndex() {
      return this.oldSlotIndex;
   }

   public int getNewSlotIndex() {
      return this.newSlotIndex;
   }

   public static class Post extends PlayerSwitchHotbarSlotEvent {
      @Internal
      public Post(Player player, int oldSlotIndex, int newSlotIndex) {
         super(player, oldSlotIndex, newSlotIndex);
      }
   }

   public static class Pre extends PlayerSwitchHotbarSlotEvent implements ICancellableEvent {
      @Internal
      public Pre(Player player, int oldSlotIndex, int newSlotIndex) {
         super(player, oldSlotIndex, newSlotIndex);
      }

      public void setCanceled(boolean canceled) {
         super.setCanceled(canceled);
      }
   }
}
