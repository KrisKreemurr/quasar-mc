package net.neoforged.neoforge.event;

import com.google.common.graph.MutableGraph;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;
import net.neoforged.neoforge.common.tooltip.TooltipAppender;
import net.neoforged.neoforge.common.tooltip.TooltipLocation;
import org.jetbrains.annotations.ApiStatus.Internal;

public final class RegisterTooltipAppendersEvent extends Event implements IModBusEvent {
   private final Map<TooltipLocation, List<TooltipAppender>> appenders;
   private final Map<DataComponentType<?>, TooltipAppender> componentAppenders;
   private final MutableGraph<DataComponentType<?>> componentGraph;
   private final DataComponentType<?> firstVanillaType;
   private final DataComponentType<?> lastVanillaType;

   @Internal
   public RegisterTooltipAppendersEvent(
      Map<TooltipLocation, List<TooltipAppender>> appenders,
      Map<DataComponentType<?>, TooltipAppender> componentAppenders,
      MutableGraph<DataComponentType<?>> componentGraph,
      DataComponentType<?> firstVanillaType,
      DataComponentType<?> lastVanillaType
   ) {
      this.appenders = appenders;
      this.componentAppenders = componentAppenders;
      this.componentGraph = componentGraph;
      this.firstVanillaType = firstVanillaType;
      this.lastVanillaType = lastVanillaType;
   }

   public void registerAppender(TooltipLocation location, TooltipAppender appender) {
      this.appenders.computeIfAbsent(location, var0 -> new ArrayList<>()).add(appender);
   }

   public void registerComponentAppenderBeforeAll(Supplier<? extends DataComponentType<?>> type, TooltipAppender appender) {
      this.registerComponentAppenderBeforeAll((DataComponentType<?>)type.get(), appender);
   }

   public void registerComponentAppenderBeforeAll(DataComponentType<?> type, TooltipAppender appender) {
      this.registerComponentAppenderBefore(type, this.firstVanillaType, appender);
   }

   public void registerComponentAppenderBefore(Supplier<? extends DataComponentType<?>> type, DataComponentType<?> otherType, TooltipAppender appender) {
      this.registerComponentAppenderBefore((DataComponentType<?>)type.get(), otherType, appender);
   }

   public void registerComponentAppenderBefore(DataComponentType<?> type, DataComponentType<?> otherType, TooltipAppender appender) {
      this.registerComponentAppender(type, appender);
      this.componentGraph.putEdge(type, otherType);
   }

   public void registerComponentAppenderAfter(Supplier<? extends DataComponentType<?>> type, DataComponentType<?> otherType, TooltipAppender appender) {
      this.registerComponentAppenderAfter((DataComponentType<?>)type.get(), otherType, appender);
   }

   public void registerComponentAppenderAfter(DataComponentType<?> type, DataComponentType<?> otherType, TooltipAppender appender) {
      this.registerComponentAppender(type, appender);
      this.componentGraph.putEdge(otherType, type);
   }

   public void registerComponentAppenderAfterAll(Supplier<? extends DataComponentType<?>> type, TooltipAppender appender) {
      this.registerComponentAppenderAfterAll((DataComponentType<?>)type.get(), appender);
   }

   public void registerComponentAppenderAfterAll(DataComponentType<?> type, TooltipAppender appender) {
      this.registerComponentAppenderAfter(type, this.lastVanillaType, appender);
   }

   private void registerComponentAppender(DataComponentType<?> type, TooltipAppender appender) {
      if (this.componentAppenders.putIfAbsent(type, appender) != null) {
         throw new IllegalStateException("Duplicate appender registration for type: " + type);
      }
   }
}
