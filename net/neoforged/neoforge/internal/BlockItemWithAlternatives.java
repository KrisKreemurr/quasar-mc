package net.neoforged.neoforge.internal;

import java.util.Map;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.block.Block;

public final class BlockItemWithAlternatives extends BlockItem {
   private final Block[] alternatives;

   public BlockItemWithAlternatives(Block block, Block[] alternatives, Properties properties) {
      super(block, properties);
      this.alternatives = alternatives;
   }

   public void registerBlocks(Map<Block, Item> map, Item item) {
      super.registerBlocks(map, item);

      for (Block block : this.alternatives) {
         map.put(block, item);
      }
   }
}
