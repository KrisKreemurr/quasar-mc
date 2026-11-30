package io.github.kriskreemurr.quasarmc.unbound.twohand;

import io.github.kriskreemurr.quasarmc.core.hands.HeldItems;
import io.github.kriskreemurr.quasarmc.unbound.QuasarUnbound;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.event.entity.living.LivingSwapItemsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Two-handed blocks (brother's idea, 2026-11-29): "blocks are 1 meter", so a full-size block takes both hands. While
 * you hold one in your main hand the offhand is disabled: no shield blocking, no offhand use, and the offhand item is
 * put away (not drawn, no torch light). The shield is the exception for looks only: it stays drawn on your arm.
 * Pillaring is still allowed on purpose.
 *
 * <p>Which items: anything that places a full-cube block, plus the {@code quasarmc_unbound:two_handed} item tag, minus
 * {@code quasarmc_unbound:one_handed}. Creative and spectator are exempt. A two-handed block in the offhand can't be
 * be put in the offhand at all (swap key, inventory slot, shift-click); one that gets there anyway (creative ->
 * survival, commands, pickups stacking onto it) is moved back into the inventory, or dropped if it's full.
 * Runs on both sides so client and server agree.
 */
public final class TwoHanded {
    private TwoHanded() {}

    public static final TagKey<Item> TWO_HANDED = tag("two_handed");
    public static final TagKey<Item> ONE_HANDED = tag("one_handed");

    private static TagKey<Item> tag(String path) {
        return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(QuasarUnbound.MODID, path));
    }

    /** per item; cleared when tags reload */
    private static final Map<Item, Boolean> CACHE = new ConcurrentHashMap<>();

    public static void register(IEventBus modBus) {
        HeldItems.setOffhandHiddenRule(e -> e instanceof Player p && blocksOffhand(p));
        NeoForge.EVENT_BUS.addListener(TagsUpdatedEvent.class, e -> CACHE.clear());
        NeoForge.EVENT_BUS.addListener(PlayerInteractEvent.RightClickItem.class, e -> deny(e, e.getEntity(), e.getHand()));
        NeoForge.EVENT_BUS.addListener(PlayerInteractEvent.RightClickBlock.class, e -> deny(e, e.getEntity(), e.getHand()));
        NeoForge.EVENT_BUS.addListener(PlayerInteractEvent.EntityInteract.class, e -> deny(e, e.getEntity(), e.getHand()));
        NeoForge.EVENT_BUS.addListener(PlayerTickEvent.Post.class, e -> tick(e.getEntity()));
        NeoForge.EVENT_BUS.addListener(LivingSwapItemsEvent.Hands.class, e -> {
            if (e.getEntity() instanceof Player p && appliesTo(p) && twoHanded(e.getItemSwappedToOffHand())) e.setCanceled(true);
        });
    }

    /** this item takes both hands (ignores who holds it) */
    public static boolean twoHanded(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof BlockItem)) return false;
        return CACHE.computeIfAbsent(stack.getItem(), item -> compute(stack));
    }

    private static boolean compute(ItemStack stack) {
        if (stack.is(ONE_HANDED)) return false;
        if (stack.is(TWO_HANDED)) return true;
        try {
            var state = ((BlockItem) stack.getItem()).getBlock().defaultBlockState();
            return Block.isShapeFullBlock(state.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO));
        } catch (RuntimeException ex) {
            // some modded blocks need a real world for their shape: treat them as one-handed
            return false;
        }
    }

    /** the rule applies to this player at all (not in creative or spectator) */
    public static boolean appliesTo(Player player) {
        return !player.isCreative() && !player.isSpectator();
    }

    /** this player's offhand is disabled because of what is in the main hand */
    public static boolean blocksOffhand(Player player) {
        return blocksOffhand(player, player.getMainHandItem());
    }

    /** same, with the main hand item given (first person uses the item it is drawing, which lags on a swap) */
    public static boolean blocksOffhand(Player player, ItemStack mainHand) {
        return appliesTo(player) && twoHanded(mainHand);
    }

    /** a shield-like item (it can block attacks): stays drawn on the arm while the offhand is disabled */
    public static boolean shield(ItemStack stack) {
        return stack.has(DataComponents.BLOCKS_ATTACKS);
    }

    private static void deny(ICancellableEvent e, Player player, InteractionHand hand) {
        if (hand != InteractionHand.OFF_HAND || !appliesTo(player)) return;
        if (blocksOffhand(player) || twoHanded(player.getOffhandItem())) e.setCanceled(true);
    }

    /** picking up a block while blocking with the shield (or using anything in the offhand) stops it */
    private static void tick(Player player) {
        if (player.isUsingItem() && player.getUsedItemHand() == InteractionHand.OFF_HAND && blocksOffhand(player)) {
            player.stopUsingItem();
        }
        // safety net (server): a two-handed block in the offhand goes back into the inventory, or on the ground
        if (!player.level().isClientSide() && appliesTo(player) && twoHanded(player.getOffhandItem())) {
            ItemStack stack = player.getOffhandItem().copy();
            player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            if (!player.getInventory().add(stack) && !stack.isEmpty()) player.drop(stack, false, Prediction.SERVER_ONLY);
        }
    }
}
