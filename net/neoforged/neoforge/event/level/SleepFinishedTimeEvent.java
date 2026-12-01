package net.neoforged.neoforge.event.level;

import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.neoforge.common.util.ClockAdjustment;

public class SleepFinishedTimeEvent extends LevelEvent implements ICancellableEvent {
   private ClockAdjustment adjustment;

   public SleepFinishedTimeEvent(ServerLevel level, ClockAdjustment defaultAdjustment) {
      super(level);
      this.adjustment = defaultAdjustment;
   }

   public ClockAdjustment getAdjustment() {
      return this.adjustment;
   }

   public void setAdjustment(ClockAdjustment adjustment) {
      this.adjustment = adjustment;
   }
}
