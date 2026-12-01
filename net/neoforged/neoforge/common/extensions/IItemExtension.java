package net.neoforged.neoforge.common.extensions;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.HolderLookup.RegistryLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BrushItem;
import net.minecraft.world.item.FireChargeItem;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.SpyglassItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;
import org.jetbrains.annotations.ApiStatus.OverrideOnly;
import org.jspecify.annotations.Nullable;

public interface IItemExtension {
   private Item self() {
      return (Item)this;
   }

   default ItemAttributeModifiers getDefaultAttributeModifiers(ItemStack stack) {
      return ItemAttributeModifiers.EMPTY;
   }

   default boolean onDroppedByPlayer(ItemStack item, Player player) {
      return true;
   }

   default Component getHighlightTip(ItemStack item, Component displayName) {
      return displayName;
   }

   default InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
      return InteractionResult.PASS;
   }

   default boolean isPiglinCurrency(ItemStack stack) {
      return stack.getItem() == PiglinAi.BARTERING_ITEM;
   }

   default boolean makesPiglinsNeutral(ItemStack stack, LivingEntity wearer) {
      return stack.is(ItemTags.PIGLIN_SAFE_ARMOR);
   }

   boolean isCombineRepairable(ItemStack var1);

   default float getXpRepairRatio(ItemStack stack) {
      return 1.0F;
   }

   default void onStopUsing(ItemStack stack, LivingEntity entity, int count) {
   }

   default boolean onLeftClickEntity(ItemStack stack, Player player, Entity entity) {
      return false;
   }

   default void clientInventoryTick(ItemStack stack, Level level, Entity owner, @Nullable EquipmentSlot slot) {
   }

   @Nullable
   default ItemStackTemplate getCraftingRemainder(ItemInstance instance) {
      return this.self().getCraftingRemainder();
   }

   default int getEntityLifespan(ItemStack itemStack, Level level) {
      return 6000;
   }

   default boolean hasCustomEntity(ItemStack stack) {
      return false;
   }

   @Nullable
   default Entity createEntity(Level level, Entity location, ItemStack stack) {
      return null;
   }

   default boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
      return false;
   }

   default boolean doesSneakBypassUse(ItemStack stack, LevelReader level, BlockPos pos, Player player) {
      return false;
   }

   default boolean canEquip(ItemStack stack, EquipmentSlot armorType, LivingEntity entity) {
      return entity.isEquippableInSlot(stack, armorType);
   }

   @Deprecated(
      forRemoval = true,
      since = "26.3"
   )
   @Nullable
   default EquipmentSlot getEquipmentSlot(ItemStack stack) {
      return null;
   }

   default boolean onEntitySwing(ItemStack stack, LivingEntity entity, InteractionHand hand) {
      return false;
   }

   default int getDamage(ItemStack stack) {
      return Mth.clamp((Integer)stack.getOrDefault(DataComponents.DAMAGE, 0), 0, stack.getMaxDamage());
   }

   default int getMaxDamage(ItemStack stack) {
      return (Integer)stack.getOrDefault(DataComponents.MAX_DAMAGE, 0);
   }

   default boolean isDamaged(ItemStack stack) {
      return stack.getDamageValue() > 0;
   }

   default void setDamage(ItemStack stack, int damage) {
      stack.set(DataComponents.DAMAGE, Mth.clamp(damage, 0, stack.getMaxDamage()));
   }

   default boolean canPerformAction(ItemInstance stack, ItemAbility itemAbility) {
      if (itemAbility == ItemAbilities.SWORD_SWEEP) {
         return stack.is(ItemTags.SWORDS);
      } else if (itemAbility == ItemAbilities.SHOVEL_DOUSE) {
         return stack.is(ItemTags.DOUSES_CAMPFIRES);
      } else {
         return switch ((Item)stack.typeHolder().value()) {
            case BrushItem var6 -> ItemAbilities.DEFAULT_BRUSH_ACTIONS.contains(itemAbility);
            case FireChargeItem var7 -> ItemAbilities.DEFAULT_FIRECHARGE_ACTIONS.contains(itemAbility);
            case FishingRodItem var8 -> ItemAbilities.DEFAULT_FISHING_ROD_ACTIONS.contains(itemAbility);
            case FlintAndSteelItem var9 -> ItemAbilities.DEFAULT_FLINT_ACTIONS.contains(itemAbility);
            case ShearsItem var10 -> ItemAbilities.DEFAULT_SHEARS_ACTIONS.contains(itemAbility);
            case SpyglassItem var11 -> ItemAbilities.DEFAULT_SPYGLASS_ACTIONS.contains(itemAbility);
            case TridentItem var12 -> ItemAbilities.DEFAULT_TRIDENT_ACTIONS.contains(itemAbility);
            default -> false;
         };
      }
   }

   default int getMaxStackSize(ItemStack stack) {
      return (Integer)stack.getOrDefault(DataComponents.MAX_STACK_SIZE, 1);
   }

   @OverrideOnly
   default boolean isPrimaryItemFor(ItemStack stack, Holder<Enchantment> enchantment) {
      if (stack.getItem() == Items.BOOK) {
         return true;
      } else {
         Optional<HolderSet<Item>> primaryItems = ((Enchantment)enchantment.value()).definition().primaryItems();
         return this.supportsEnchantment(stack, enchantment) && (primaryItems.isEmpty() || stack.is(primaryItems.get()));
      }
   }

   @OverrideOnly
   default boolean supportsEnchantment(ItemStack stack, Holder<Enchantment> enchantment) {
      return stack.is(Items.ENCHANTED_BOOK) || ((Enchantment)enchantment.value()).isSupportedItem(stack);
   }

   @OverrideOnly
   default int getEnchantmentLevel(ItemInstance stack, Holder<Enchantment> enchantment) {
      ItemEnchantments itemenchantments = stack.getTagEnchantments();
      return itemenchantments.getLevel(enchantment);
   }

   @OverrideOnly
   default ItemEnchantments getAllEnchantments(ItemStack stack, RegistryLookup<Enchantment> lookup) {
      return stack.getTagEnchantments();
   }

   default boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
      return oldStack != newStack;
   }

   default boolean shouldCauseBlockBreakReset(ItemStack oldStack, ItemStack newStack) {
      if (!newStack.is(oldStack.getItem())) {
         return true;
      } else if (newStack.isDamageableItem() && oldStack.isDamageableItem()) {
         DataComponentMap newComponents = newStack.getComponents();
         DataComponentMap oldComponents = oldStack.getComponents();
         if (!newComponents.isEmpty() && !oldComponents.isEmpty()) {
            Set<DataComponentType<?>> newKeys = new HashSet<>(newComponents.keySet());
            Set<DataComponentType<?>> oldKeys = new HashSet<>(oldComponents.keySet());
            newKeys.remove(DataComponents.DAMAGE);
            oldKeys.remove(DataComponents.DAMAGE);
            return !newKeys.equals(oldKeys) ? true : !newKeys.stream().allMatch(key -> Objects.equals(newComponents.get(key), oldComponents.get(key)));
         } else {
            return !newComponents.isEmpty() || !oldComponents.isEmpty();
         }
      } else {
         return !ItemStack.isSameItemSameComponents(newStack, oldStack);
      }
   }

   default boolean canContinueUsing(ItemStack oldStack, ItemStack newStack) {
      return oldStack == newStack ? true : !oldStack.isEmpty() && !newStack.isEmpty() && ItemStack.isSameItem(newStack, oldStack);
   }

   @Nullable
   default String getCreatorModId(Provider registries, ItemStack itemStack) {
      return CommonHooks.getDefaultCreatorModId(registries, itemStack);
   }

   @OverrideOnly
   default void onAnimalArmorTick(ItemStack stack, Level level, Mob horse) {
   }

   default <T extends LivingEntity> int damageItem(ItemStack stack, int amount, @Nullable T entity, Consumer<ItemStack> onBroken) {
      return amount;
   }

   default void onDestroyed(ItemEntity itemEntity, DamageSource damageSource) {
      this.self().onDestroyed(itemEntity);
   }

   default boolean isGazeDisguise(ItemStack stack, Player player, @Nullable LivingEntity entity) {
      return stack.is(ItemTags.GAZE_DISGUISE_EQUIPMENT);
   }

   default boolean canWalkOnPowderedSnow(ItemStack stack, LivingEntity wearer) {
      return stack.is(Items.LEATHER_BOOTS);
   }

   default boolean isDamageable(ItemStack stack) {
      return stack.has(DataComponents.MAX_DAMAGE);
   }

   default AABB getSweepHitBox(ItemStack stack, Player player, Entity target) {
      return target.getBoundingBox().inflate(1.0, 0.25, 1.0);
   }

   default boolean isNotReplaceableByPickAction(ItemStack stack, Player player, int inventorySlot) {
      return stack.isEnchanted();
   }

   default boolean canGrindstoneRepair(ItemStack stack) {
      return false;
   }

   default boolean canBeHurtBy(ItemStack stack, DamageSource source) {
      return true;
   }

   default ItemStack applyEnchantments(ItemStack stack, List<EnchantmentInstance> enchantments) {
      if (stack.is(Items.BOOK)) {
         stack = stack.transmuteCopy(Items.ENCHANTED_BOOK);
      }

      for (EnchantmentInstance inst : enchantments) {
         stack.enchant(inst.enchantment(), inst.level());
      }

      return stack;
   }

   default boolean canFitInsideContainerItems(ItemStack stack) {
      return this.self().canFitInsideContainerItems();
   }

   default void onGlideDamage(ItemStack stack, LivingEntity wearer, EquipmentSlot slot) {
      stack.hurtAndBreak(1, wearer, slot);
   }
}
