package net.neoforged.neoforge.event.entity.player;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.ICancellableEvent;
import org.jetbrains.annotations.ApiStatus.Internal;

public class ArrowLooseEvent extends PlayerEvent implements ICancellableEvent {
   private final ItemStack bow;
   private final Level level;
   private final boolean hasAmmo;
   private int charge;

   @Internal
   public ArrowLooseEvent(Player player, ItemStack bow, Level level, int charge) {
      super(player);
      this.bow = bow;
      this.level = level;
      this.charge = charge;
      this.hasAmmo = true;
   }

   @Deprecated(
      forRemoval = true,
      since = "26.3"
   )
   public ArrowLooseEvent(Player player, ItemStack bow, Level level, int charge, boolean hasAmmo) {
      super(player);
      this.bow = bow;
      this.level = level;
      this.charge = charge;
      this.hasAmmo = hasAmmo;
   }

   public ItemStack getBow() {
      return this.bow;
   }

   public Level getLevel() {
      return this.level;
   }

   @Deprecated(
      forRemoval = true,
      since = "26.3"
   )
   public boolean hasAmmo() {
      return this.hasAmmo;
   }

   public int getCharge() {
      return this.charge;
   }

   public void setCharge(int charge) {
      this.charge = charge;
   }
}
