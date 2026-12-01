package net.neoforged.neoforge.common.util;

import java.util.Objects;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.clock.ClockTimeMarker;
import net.minecraft.world.clock.ServerClockManager;
import net.minecraft.world.clock.WorldClock;

public sealed interface ClockAdjustment permits ClockAdjustment.Absolute, ClockAdjustment.Relative, ClockAdjustment.Marker {
   void apply(ServerClockManager var1, Holder<WorldClock> var2);

   public record Absolute(long ticks) implements ClockAdjustment {
      @Override
      public void apply(ServerClockManager clockManager, Holder<WorldClock> clock) {
         clockManager.setTotalTicks(clock, this.ticks);
      }
   }

   public record Marker(ResourceKey<ClockTimeMarker> marker) implements ClockAdjustment {
      public Marker(ResourceKey<ClockTimeMarker> marker) {
         Objects.requireNonNull(marker);
         this.marker = marker;
      }

      @Override
      public void apply(ServerClockManager clockManager, Holder<WorldClock> clock) {
         clockManager.moveToTimeMarker(clock, this.marker);
      }
   }

   public record Relative(long ticks) implements ClockAdjustment {
      @Override
      public void apply(ServerClockManager clockManager, Holder<WorldClock> clock) {
         long currentTicks = clockManager.getInstance(clock).totalTicks();
         long newTicks = currentTicks + this.ticks;
         clockManager.setTotalTicks(clock, newTicks);
      }
   }
}
