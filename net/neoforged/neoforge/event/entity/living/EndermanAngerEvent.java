package net.neoforged.neoforge.event.entity.living;

import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.ICancellableEvent;

public class EndermanAngerEvent extends LivingEvent implements ICancellableEvent {
   private final Player player;

   public EndermanAngerEvent(Enderman enderman, Player player) {
      super(enderman);
      this.player = player;
   }

   public Player getPlayer() {
      return this.player;
   }

   public Enderman getEntity() {
      return (Enderman)super.getEntity();
   }
}
