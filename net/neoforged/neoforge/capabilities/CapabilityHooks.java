package net.neoforged.neoforge.capabilities;

import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EquipmentSlot.Type;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoubleBlockCombiner.Combiner;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.fml.ModLoader;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.transfer.CombinedResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.BucketResourceHandler;
import net.neoforged.neoforge.transfer.item.BundleItemHandler;
import net.neoforged.neoforge.transfer.item.ComposterWrapper;
import net.neoforged.neoforge.transfer.item.ItemAccessItemHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.LivingEntityEquipmentWrapper;
import net.neoforged.neoforge.transfer.item.PlayerInventoryWrapper;
import net.neoforged.neoforge.transfer.item.VanillaContainerWrapper;
import net.neoforged.neoforge.transfer.item.WorldlyContainerWrapper;
import org.jetbrains.annotations.ApiStatus.Internal;

@Internal
public class CapabilityHooks {
   private static boolean initialized = false;
   static boolean initFinished = false;
   private static final Combiner<ChestBlockEntity, ResourceHandler<ItemResource>> CHEST_COMBINER_HANDLER = new Combiner<ChestBlockEntity, ResourceHandler<ItemResource>>() {
      public ResourceHandler<ItemResource> acceptDouble(ChestBlockEntity chest1, ChestBlockEntity chest2) {
         return new CombinedResourceHandler<>(VanillaContainerWrapper.of(chest1), VanillaContainerWrapper.of(chest2));
      }

      public ResourceHandler<ItemResource> acceptSingle(ChestBlockEntity chest) {
         return VanillaContainerWrapper.of(chest);
      }

      public ResourceHandler<ItemResource> acceptNone() {
         return null;
      }
   };

   public static void init() {
      if (initialized) {
         throw new IllegalArgumentException("CapabilityHooks.init() called twice");
      } else {
         initialized = true;
         RegisterCapabilitiesEvent event = new RegisterCapabilitiesEvent();
         ModLoader.postEventWrapContainerInModOrder(event);
         initFinished = true;
      }
   }

   public static void markProxyableCapabilities(RegisterCapabilitiesEvent event) {
      event.setProxyable(Capabilities.Energy.BLOCK);
      event.setProxyable(Capabilities.Fluid.BLOCK);
      event.setProxyable(Capabilities.Item.BLOCK);
   }

   public static void registerVanillaProviders(RegisterCapabilitiesEvent event) {
      event.registerBlock(Capabilities.Item.BLOCK, (level, pos, var2, var3x, side) -> ComposterWrapper.get(level, pos, side), Blocks.COMPOSTER);
      event.registerBlock(
         Capabilities.Item.BLOCK,
         (level, pos, state, var3x, var4x) -> (ResourceHandler<ItemResource>)((ChestBlock)state.getBlock())
            .combine(state, level, pos, true)
            .apply(CHEST_COMBINER_HANDLER),
         Blocks.CHEST,
         Blocks.TRAPPED_CHEST
      );
      event.registerBlock(
         Capabilities.Item.BLOCK,
         (level, pos, state, var3x, var4x) -> (ResourceHandler<ItemResource>)((ChestBlock)state.getBlock())
            .combine(state, level, pos, true)
            .apply(CHEST_COMBINER_HANDLER),
         Blocks.COPPER_CHEST.asList().toArray(Block[]::new)
      );

      for (BlockEntityType type : List.of(
         BlockEntityTypes.BLAST_FURNACE, BlockEntityTypes.BREWING_STAND, BlockEntityTypes.FURNACE, BlockEntityTypes.SMOKER, BlockEntityTypes.SHULKER_BOX
      )) {
         event.registerBlockEntity(Capabilities.Item.BLOCK, type, (x$0, x$1) -> new WorldlyContainerWrapper((WorldlyContainer)x$0, x$1));
      }

      for (BlockEntityType type : List.of(
         BlockEntityTypes.BARREL,
         BlockEntityTypes.CHISELED_BOOKSHELF,
         BlockEntityTypes.DISPENSER,
         BlockEntityTypes.DROPPER,
         BlockEntityTypes.HOPPER,
         BlockEntityTypes.JUKEBOX,
         BlockEntityTypes.CRAFTER,
         BlockEntityTypes.DECORATED_POT,
         BlockEntityTypes.SHELF
      )) {
         event.registerBlockEntity(Capabilities.Item.BLOCK, type, (container, var1) -> VanillaContainerWrapper.of((Container)container));
      }

      for (EntityType entityType : List.of(
         EntityTypes.ACACIA_CHEST_BOAT,
         EntityTypes.BIRCH_CHEST_BOAT,
         EntityTypes.CHERRY_CHEST_BOAT,
         EntityTypes.DARK_OAK_CHEST_BOAT,
         EntityTypes.JUNGLE_CHEST_BOAT,
         EntityTypes.MANGROVE_CHEST_BOAT,
         EntityTypes.OAK_CHEST_BOAT,
         EntityTypes.SPRUCE_CHEST_BOAT,
         EntityTypes.BAMBOO_CHEST_RAFT,
         EntityTypes.PALE_OAK_CHEST_BOAT,
         EntityTypes.POPLAR_CHEST_BOAT,
         EntityTypes.CHEST_MINECART,
         EntityTypes.HOPPER_MINECART
      )) {
         event.registerEntity(Capabilities.Item.ENTITY, entityType, (entity, var1) -> VanillaContainerWrapper.of((Container)entity));
         event.registerEntity(Capabilities.Item.ENTITY_AUTOMATION, entityType, (entity, var1) -> VanillaContainerWrapper.of((Container)entity));
      }

      event.registerEntity(Capabilities.Item.ENTITY, EntityTypes.PLAYER, (player, var1) -> PlayerInventoryWrapper.of(player.getInventory()));
      event.registerItem(Capabilities.Item.ITEM, (var0x, access) -> new ItemAccessItemHandler(access, DataComponents.CONTAINER, 27), Items.SHULKER_BOX);
      event.registerItem(
         Capabilities.Item.ITEM,
         (var0x, access) -> new ItemAccessItemHandler(access, DataComponents.CONTAINER, 27),
         Items.DYED_SHULKER_BOX.asList().toArray(ItemLike[]::new)
      );
      event.registerItem(Capabilities.Item.ITEM, (var0x, access) -> new BundleItemHandler(access, DataComponents.BUNDLE_CONTENTS), Items.BUNDLE);
      event.registerItem(
         Capabilities.Item.ITEM,
         (var0x, access) -> new BundleItemHandler(access, DataComponents.BUNDLE_CONTENTS),
         Items.DYED_BUNDLE.asList().toArray(ItemLike[]::new)
      );
   }

   public static void registerFallbackVanillaProviders(RegisterCapabilitiesEvent event) {
      for (EntityType<?> entityType : BuiltInRegistries.ENTITY_TYPE) {
         event.registerEntity(Capabilities.Item.ENTITY, (EntityType<Entity>)entityType, (entity, var1) -> {
            if (entity instanceof AbstractHorse horse) {
               return VanillaContainerWrapper.of(horse.getInventory());
            } else if (entity instanceof LivingEntity livingEntity) {
               ResourceHandler<ItemResource> handsWrapper = LivingEntityEquipmentWrapper.of(livingEntity, Type.HAND);
               ResourceHandler<ItemResource> armorWrapper = LivingEntityEquipmentWrapper.of(livingEntity, Type.HUMANOID_ARMOR);
               return new CombinedResourceHandler<>(handsWrapper, armorWrapper);
            } else {
               return null;
            }
         });
      }

      for (Item item : BuiltInRegistries.ITEM) {
         if (item.getClass() == BucketItem.class) {
            event.registerItem(Capabilities.Fluid.ITEM, (var0x, access) -> new BucketResourceHandler(access), item);
         }
      }

      if (NeoForgeMod.MILK.isBound()) {
         event.registerItem(Capabilities.Fluid.ITEM, (var0x, access) -> new BucketResourceHandler(access), Items.MILK_BUCKET);
      }
   }

   public static void invalidateCapsOnChunkLoad(ChunkEvent.Load event) {
      if (event.getLevel() instanceof ServerLevel sl) {
         sl.invalidateCapabilities(((LevelChunk)event.getChunk()).getPos());
      }
   }

   public static void invalidateCapsOnChunkUnload(ChunkEvent.Unload event) {
      if (event.getLevel() instanceof ServerLevel sl) {
         sl.invalidateCapabilities(((LevelChunk)event.getChunk()).getPos());
      }
   }

   public static void cleanCapabilityListenerReferencesOnTick(LevelTickEvent.Post event) {
      if (event.getLevel() instanceof ServerLevel sl) {
         sl.cleanCapabilityListenerReferences();
      }
   }
}
