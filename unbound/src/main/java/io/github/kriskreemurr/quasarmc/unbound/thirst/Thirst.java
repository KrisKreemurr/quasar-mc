package io.github.kriskreemurr.quasarmc.unbound.thirst;

import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Supplier;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.serialization.Codec;

import io.github.kriskreemurr.quasarmc.unbound.QuasarUnbound;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Thirst, v1. 0..20 points like hunger (10 droplets, half droplets = 1 point), drawn above the food row.
 * <ul>
 * <li>Drains over time: 1 point a minute standing still (a full bar ≈ one in-game day), faster while
 * sprinting (x3), on fire (x3), and in hot places - biome temperature 1.5+ (desert, badlands, savanna,
 * the Nether) - (x1.5). No drain in creative, spectator or Peaceful.</li>
 * <li>At 0: 1 damage every 4 seconds with the same difficulty limits as starving (Easy stops at 5 hearts,
 * Normal at half a heart, Hard kills). Death message: "died of thirst".</li>
 * <li>Drinks: water bottle +6, other potions +4, milk +8, honey +3, soups/stews +4, melon slice +2.</li>
 * <li>Sipping water with an empty hand (right-click water): +2, once a second.</li>
 * </ul>
 * Saved with the player; resets to full on death (like food).
 */
public final class Thirst {
    public static final int MAX = 20;
    /** Seconds per point while standing still in a normal place. */
    static final float BASE_SECONDS_PER_POINT = 60f;
    static final float SPRINT = 3f, BURNING = 3f, HOT = 1.5f;
    static final float HOT_BIOME_TEMPERATURE = 1.5f;
    static final int DAMAGE_EVERY_TICKS = 80;
    static final int SIP_POINTS = 2, SIP_COOLDOWN_TICKS = 20;

    public static final ResourceKey<DamageType> DEHYDRATION = ResourceKey.create(Registries.DAMAGE_TYPE,
            Identifier.fromNamespaceAndPath(QuasarUnbound.MODID, "dehydration"));

    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, QuasarUnbound.MODID);
    public static final Supplier<AttachmentType<Integer>> THIRST = ATTACHMENTS.register("thirst",
            () -> AttachmentType.builder(() -> MAX).serialize(Codec.INT.fieldOf("value")).build());
    /** Progress toward losing the next point (0..1). */
    public static final Supplier<AttachmentType<Float>> DRAIN = ATTACHMENTS.register("thirst_drain",
            () -> AttachmentType.builder(() -> 0f).serialize(Codec.FLOAT.fieldOf("value")).build());

    private static final Map<ServerPlayer, Integer> SENT = new WeakHashMap<>();
    private static final Map<ServerPlayer, Boolean> SENT_HALF = new WeakHashMap<>();
    private static final Map<ServerPlayer, Long> LAST_SIP = new WeakHashMap<>();
    private static final Map<ServerPlayer, Integer> DRY_TICKS = new WeakHashMap<>();

    private Thirst() {}

    public static void register(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
        modBus.addListener(RegisterPayloadHandlersEvent.class, e -> e.registrar("1")
                .playToClient(ThirstSyncPayload.TYPE, ThirstSyncPayload.STREAM_CODEC,
                        (payload, ctx) -> { ThirstClientState.value = payload.value(); ThirstClientState.half = payload.half(); })
                .playToServer(ThirstSipPayload.TYPE, ThirstSipPayload.STREAM_CODEC,
                        (payload, ctx) -> sip((ServerPlayer) ctx.player())));
        NeoForge.EVENT_BUS.addListener(PlayerTickEvent.Post.class, e -> {
            if (e.getEntity() instanceof ServerPlayer p) tick(p);
        });
        NeoForge.EVENT_BUS.addListener(LivingEntityUseItemEvent.Finish.class, e -> {
            if (e.getEntity() instanceof ServerPlayer p) drank(p, e.getItem());
        });
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerLoggedInEvent.class, e -> resync(e.getEntity()));
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerRespawnEvent.class, e -> resync(e.getEntity()));
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerChangedDimensionEvent.class, e -> resync(e.getEntity()));
        NeoForge.EVENT_BUS.addListener(RegisterCommandsEvent.class, Thirst::registerCommands);
    }

    public static int get(ServerPlayer p) {
        return p.getData(THIRST);
    }

    public static void set(ServerPlayer p, int value) {
        p.setData(THIRST, Math.max(0, Math.min(MAX, value)));
        send(p);
    }

    public static void add(ServerPlayer p, int points) {
        if (points != 0) set(p, get(p) + points);
    }

    private static boolean drains(ServerPlayer p) {
        return !p.isSpectator() && !p.isCreative() && p.level().getDifficulty() != Difficulty.PEACEFUL;
    }

    private static void tick(ServerPlayer p) {
        if (!drains(p)) return;
        int v = get(p);

        // at 0: hurt like starving, every 4 seconds
        if (v <= 0) {
            int t = DRY_TICKS.merge(p, 1, Integer::sum);
            if (t >= DAMAGE_EVERY_TICKS) {
                DRY_TICKS.put(p, 0);
                Difficulty d = p.level().getDifficulty();
                if (p.getHealth() > 10f || d == Difficulty.HARD || (p.getHealth() > 1f && d == Difficulty.NORMAL))
                    p.hurtServer(p.level(), p.damageSources().source(DEHYDRATION), 1f);
            }
        } else {
            DRY_TICKS.remove(p);
        }

        if (p.tickCount % 20 != 0) return;
        if (v > 0) {
            float drain = p.getData(DRAIN) + rate(p) / BASE_SECONDS_PER_POINT;
            if (drain >= 1f) {
                drain -= 1f;
                p.setData(THIRST, v - 1);
            }
            p.setData(DRAIN, drain);
        }
        Integer last = SENT.get(p);
        if (last == null || last != get(p) || !Boolean.valueOf(half(p)).equals(SENT_HALF.get(p)) || p.tickCount % 100 == 0) send(p);
    }

    /** How much faster than normal thirst drains right now (1 = standing still in a normal place). */
    static float rate(ServerPlayer p) {
        float r = 1f;
        if (p.isSprinting()) r *= SPRINT;
        if (p.isOnFire()) r *= BURNING;
        BlockPos pos = p.blockPosition();
        if (p.level().getBiome(pos).value().getBaseTemperature() >= HOT_BIOME_TEMPERATURE) r *= HOT;
        return r;
    }

    /** Points a finished food/drink gives back. */
    static int pointsFor(ItemStack stack) {
        if (stack.is(Items.POTION)) {
            PotionContents c = stack.get(DataComponents.POTION_CONTENTS);
            return c != null && c.is(Potions.WATER) ? 6 : 4;
        }
        if (stack.is(Items.MILK_BUCKET)) return 8;
        if (stack.is(Items.HONEY_BOTTLE)) return 3;
        if (stack.is(Items.MUSHROOM_STEW) || stack.is(Items.RABBIT_STEW) || stack.is(Items.BEETROOT_SOUP)
                || stack.is(Items.SUSPICIOUS_STEW)) return 4;
        if (stack.is(Items.MELON_SLICE)) return 2;
        return 0;
    }

    private static void drank(ServerPlayer p, ItemStack stack) {
        add(p, pointsFor(stack));
    }

    /** Empty-handed sip from water the player is looking at (checked again here, the client only asks). */
    private static void sip(ServerPlayer p) {
        if (p.isSpectator() || !p.getMainHandItem().isEmpty()) return;
        long now = p.level().getGameTime();
        Long last = LAST_SIP.get(p);
        if (last != null && now - last < SIP_COOLDOWN_TICKS) return;
        if (!looksAtWater(p.level(), p.getEyePosition(), p.getViewVector(1f), p.blockInteractionRange(), p)) return;
        LAST_SIP.put(p, now);
        add(p, SIP_POINTS);
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.GENERIC_DRINK.value(), SoundSource.PLAYERS,
                0.5f, 0.9f + p.getRandom().nextFloat() * 0.2f);
    }

    /**
     * True if the first thing along the look ray (within reach) is water, not a block in front of it.
     * Shared with the client so both sides agree.
     */
    public static boolean looksAtWater(Level level, Vec3 eyes, Vec3 look, double reach, net.minecraft.world.entity.Entity who) {
        Vec3 end = eyes.add(look.scale(reach));
        BlockHitResult hit = level.clip(new ClipContext(eyes, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.WATER, who));
        return hit.getType() == HitResult.Type.BLOCK && level.getFluidState(hit.getBlockPos()).is(FluidTags.WATER);
    }

    private static void resync(Object player) {
        if (player instanceof ServerPlayer p) send(p);
    }

    private static void send(ServerPlayer p) {
        int v = get(p);
        boolean half = half(p);
        SENT.put(p, v);
        SENT_HALF.put(p, half);
        PacketDistributor.sendToPlayer(p, new ThirstSyncPayload(v, half));
    }

    /** The point being drained right now is at least half gone (only matters above 0). */
    private static boolean half(ServerPlayer p) {
        return get(p) > 0 && drains(p) && p.getData(DRAIN) >= 0.5f;
    }

    private static void registerCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("quasarthirst")
                .requires(net.minecraft.commands.Commands.hasPermission(net.minecraft.commands.CommandPermissionLevels.LEVEL_GAMEMASTERS))
                .then(Commands.argument("points", net.minecraft.commands.arguments.IntegerArgument.integer(0, MAX))
                        .executes(ctx -> {
                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                            int v = net.minecraft.commands.arguments.IntegerArgument.getInteger(ctx, "points");
                            set(p, v);
                            ctx.getSource().sendSuccess(() -> Component.literal("Thirst set to " + v + "/" + MAX), true);
                            return 1;
                        })
                        .then(Commands.argument("targets", EntityArgument.players()).executes(ctx -> {
                            int v = net.minecraft.commands.arguments.IntegerArgument.getInteger(ctx, "points");
                            var targets = EntityArgument.getPlayers(ctx, "targets");
                            for (ServerPlayer p : targets) set(p, v);
                            ctx.getSource().sendSuccess(() -> Component.literal(
                                    "Thirst set to " + v + "/" + MAX + " for " + targets.size() + " player(s)"), true);
                            return targets.size();
                        }))));
    }
}
