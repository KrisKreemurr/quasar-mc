package net.neoforged.neoforge.client.event;

import net.minecraft.client.gui.Hud.HeartType;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

public class PlayerHeartTypeEvent extends PlayerEvent {
   private final HeartType originalType;
   private HeartType type;

   public PlayerHeartTypeEvent(Player player, HeartType type) {
      super(player);
      this.type = type;
      this.originalType = type;
   }

   public HeartType getOriginalType() {
      return this.originalType;
   }

   public HeartType getType() {
      return this.type;
   }

   public void setType(HeartType type) {
      this.type = type;
   }
}
