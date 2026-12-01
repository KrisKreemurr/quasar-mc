package net.neoforged.neoforge.fluids.crafting.display;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.stream.Stream;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.tags.TagKey;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.item.crafting.display.DisplayContentsFactory;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import net.minecraft.world.item.crafting.display.SlotDisplay.Type;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.common.NeoForgeMod;

public record FluidTagSlotDisplay(TagKey<Fluid> tag) implements SlotDisplay {
   public static final MapCodec<FluidTagSlotDisplay> MAP_CODEC = RecordCodecBuilder.mapCodec(
      i -> i.group(TagKey.codec(Registries.FLUID).fieldOf("tag").forGetter(FluidTagSlotDisplay::tag)).apply(i, FluidTagSlotDisplay::new)
   );
   public static final StreamCodec<RegistryFriendlyByteBuf, FluidTagSlotDisplay> STREAM_CODEC = StreamCodec.composite(
      TagKey.streamCodec(Registries.FLUID), FluidTagSlotDisplay::tag, FluidTagSlotDisplay::new
   );

   public Type<FluidTagSlotDisplay> type() {
      return NeoForgeMod.FLUID_TAG_SLOT_DISPLAY.get();
   }

   public <T> Stream<T> resolve(ContextMap context, DisplayContentsFactory<T> factory) {
      if (factory instanceof ForFluidStacks<T> fluids) {
         Provider registries = (Provider)context.get(SlotDisplayContext.REGISTRIES);
         if (registries != null) {
            return registries.lookupOrThrow(Registries.FLUID).get(this.tag).map(t -> t.stream().map(fluids::forStack)).stream().flatMap(s -> s);
         }
      }

      return Stream.empty();
   }
}
