package net.neoforged.neoforge.client.event;

import com.google.common.collect.ImmutableList.Builder;
import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs.LateBoundIdMapper;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;
import org.jetbrains.annotations.ApiStatus.Internal;

public abstract class RegisterColorHandlersEvent extends Event implements IModBusEvent {
   @Internal
   protected RegisterColorHandlersEvent() {
   }

   public static class BlockTintSources extends RegisterColorHandlersEvent {
      private final BlockColors blockColors;

      @Internal
      public BlockTintSources(BlockColors blockColors) {
         this.blockColors = blockColors;
      }

      public BlockColors getBlockColors() {
         return this.blockColors;
      }

      public void register(List<BlockTintSource> tintSources, Block... blocks) {
         this.blockColors.register(tintSources, blocks);
      }
   }

   public static class ColorResolvers extends RegisterColorHandlersEvent {
      private final Builder<ColorResolver> builder;

      @Internal
      public ColorResolvers(Builder<ColorResolver> builder) {
         this.builder = builder;
      }

      public void register(ColorResolver resolver) {
         this.builder.add(resolver);
      }
   }

   public static class ItemTintSources extends RegisterColorHandlersEvent {
      private final LateBoundIdMapper<Identifier, MapCodec<? extends ItemTintSource>> idMapper;

      @Internal
      public ItemTintSources(LateBoundIdMapper<Identifier, MapCodec<? extends ItemTintSource>> idMapper) {
         this.idMapper = idMapper;
      }

      public void register(Identifier location, MapCodec<? extends ItemTintSource> source) {
         this.idMapper.put(location, source);
      }
   }
}
