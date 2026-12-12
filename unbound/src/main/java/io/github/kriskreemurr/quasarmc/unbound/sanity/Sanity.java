package io.github.kriskreemurr.quasarmc.unbound.sanity;

import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Supplier;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.serialization.Codec;

import io.github.kriskreemurr.quasarmc.unbound.QuasarUnbound;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LightLayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Sanity, v1: light only. Server-side, once a second per player:
 * <ul>
 * <li>Daylight (dimension with a sky, daytime, sky visible from the eyes): +1/min (tiny arrow)</li>
 * <li>Pure darkness (light level 0, same as mob spawning): -4/min (small arrow; full to empty in 25 min)</li>
 * <li>Holding a light-giving block in either hand: 0 (a carried torch cancels darkness and night)</li>
 * <li>Lit by a light source (block light 1+): 0 (safe, not healing)</li>
 * <li>Otherwise lit only by the sky: daytime 0 (indoors/shade), not daytime -1/min (tiny arrow)</li>
 * </ul>
 * "Daytime" is day ticks 0..11999 of 24000, so sunset and sunrise count as night: a full day
 * outside with no light is exactly even (+10 / -10). Nights outside and days indoors lose 10 a day:
 * about 10 days from full to empty (DST's "safe Wilson lasts 8+ days"). Saved with the player;
 * resets on death.
 */
public final class Sanity {
    public static final float MAX = 100f;
    static final float DAY_PER_MIN = 1f, NIGHT_PER_MIN = -1f, DARK_PER_MIN = -4f;

    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, QuasarUnbound.MODID);
    public static final Supplier<AttachmentType<Float>> SANITY = ATTACHMENTS.register("sanity",
            () -> AttachmentType.builder(() -> MAX).serialize(Codec.FLOAT.fieldOf("value")).build());

    /** Last value sent to each player, in dial pixels (5% each); forces a resend when it changes. */
    private static final Map<ServerPlayer, Integer> SENT = new WeakHashMap<>();
    /** Last rate sent to each player; a change of arrow tier is sent at once. */
    private static final Map<ServerPlayer, Float> SENT_RATE = new WeakHashMap<>();
    /** Current rate per player (per minute), worked out once a second. */
    private static final Map<ServerPlayer, Float> RATE = new WeakHashMap<>();
    private static final int RESEND_TICKS = 100;

    private Sanity() {}

    public static void register(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
        modBus.addListener(RegisterPayloadHandlersEvent.class, e -> e.registrar("1")
                .playToClient(SanitySyncPayload.TYPE, SanitySyncPayload.STREAM_CODEC,
                        (payload, ctx) -> {
                            SanityClientState.value = payload.value();
                            SanityClientState.ratePerMinute = payload.ratePerMinute();
                        }));
        NeoForge.EVENT_BUS.addListener(PlayerTickEvent.Post.class, e -> {
            if (e.getEntity() instanceof ServerPlayer p) tick(p);
        });
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerLoggedInEvent.class, e -> resync(e.getEntity()));
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerRespawnEvent.class, e -> resync(e.getEntity()));
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerChangedDimensionEvent.class, e -> resync(e.getEntity()));
        NeoForge.EVENT_BUS.addListener(RegisterCommandsEvent.class, Sanity::registerCommands);
    }

    public static float get(ServerPlayer p) {
        return p.getData(SANITY);
    }

    public static void set(ServerPlayer p, float value) {
        p.setData(SANITY, Math.max(0f, Math.min(MAX, value)));
        send(p);
    }

    /** Changes sanity without sending at once; the once-a-second tick sends it when the dial moves. */
    public static void add(ServerPlayer p, float amount) {
        if (amount == 0f) return;
        float v = get(p);
        float nv = Math.max(0f, Math.min(MAX, v + amount));
        if (nv != v) p.setData(SANITY, nv);
    }

    private static void tick(ServerPlayer p) {
        if (p.isSpectator() || p.tickCount % 20 != 0) return;
        float v = get(p);
        // pinned at full or empty: nothing changes, so report no rate (the dial's arrow stops)
        float perMin = ratePerMinute(p);
        if (pinned(v, perMin)) perMin = 0f;
        if (perMin != 0f) {
            float nv = Math.max(0f, Math.min(MAX, v + perMin / 60f));
            if (nv != v) p.setData(SANITY, nv);
            v = nv;
        }
        RATE.put(p, perMin);
        Integer last = SENT.get(p);
        Float lastRate = SENT_RATE.get(p);
        if (last == null || last != pixel(v) || lastRate == null || arrowTier(lastRate) != arrowTier(perMin)
                || p.tickCount % RESEND_TICKS == 0) send(p);
    }

    /** True when sanity can't move in the rate's direction (rising at 100%, draining at 0%). */
    public static boolean pinned(float value, float perMin) {
        return (perMin > 0f && value >= MAX) || (perMin < 0f && value <= 0f);
    }

    /** The light rule for where the player's eyes are right now. */
    static float ratePerMinute(ServerPlayer p) {
        ServerLevel level = p.level();
        BlockPos eyes = BlockPos.containing(p.getEyePosition());
        boolean hasSky = level.dimensionType().hasSkyLight();
        boolean day = hasSky && Math.floorMod(level.getDefaultClockTime(), 24000L) < 12000L;
        if (day && level.canSeeSky(eyes)) return DAY_PER_MIN;
        if (holdsLight(p)) return 0f; // a carried light counts as a lit area (cancels darkness and night)
        if (level.getMaxLocalRawBrightness(eyes) == 0) return DARK_PER_MIN;
        if (level.getBrightness(LightLayer.BLOCK, eyes) > 0) return 0f;
        return day ? 0f : NIGHT_PER_MIN;
    }

    /**
     * Arrow tier for a rate: 0 none, 1 tiny (up to 2/min), 2 small (up to 6/min), 3 medium (up to 15/min),
     * 4 big. Negative for draining. Day/night are tiny, darkness is small; medium and big are kept for
     * things like monsters and the horror realm.
     */
    public static int arrowTier(float perMin) {
        float a = Math.abs(perMin);
        int t = a == 0f ? 0 : a <= 2f ? 1 : a <= 6f ? 2 : a <= 15f ? 3 : 4;
        return perMin < 0 ? -t : t;
    }

    /**
     * True if the player gives off light: a light block in either hand (torch, lantern, glowstone, modded lights...),
     * the same rule as the dynamic lights - so a torch underwater doesn't count, a glowing block does
     */
    static boolean holdsLight(ServerPlayer p) {
        return io.github.kriskreemurr.quasarmc.core.light.DynamicLightSources.luminance(p) > 0;
    }

    private static int pixel(float v) {
        return Math.round(v / 5f);
    }

    private static void resync(Object player) {
        if (player instanceof ServerPlayer p) send(p);
    }

    private static void send(ServerPlayer p) {
        float v = get(p);
        float rate = p.isSpectator() ? 0f : RATE.getOrDefault(p, 0f);
        SENT.put(p, pixel(v));
        SENT_RATE.put(p, rate);
        PacketDistributor.sendToPlayer(p, new SanitySyncPayload(v, rate));
    }

    private static void registerCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("quasarsanity")
                .requires(net.minecraft.commands.Commands.hasPermission(net.minecraft.commands.CommandPermissionLevels.LEVEL_GAMEMASTERS))
                .then(Commands.argument("percent", net.minecraft.commands.arguments.IntegerArgument.integer(0, 100))
                        .executes(ctx -> {
                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                            int pct = net.minecraft.commands.arguments.IntegerArgument.getInteger(ctx, "percent");
                            set(p, pct);
                            ctx.getSource().sendSuccess(() -> Component.literal("Sanity set to " + pct + "%"), true);
                            return 1;
                        })
                        .then(Commands.argument("targets", EntityArgument.players()).executes(ctx -> {
                            int pct = net.minecraft.commands.arguments.IntegerArgument.getInteger(ctx, "percent");
                            var targets = EntityArgument.getPlayers(ctx, "targets");
                            for (ServerPlayer p : targets) set(p, pct);
                            ctx.getSource().sendSuccess(() -> Component.literal(
                                    "Sanity set to " + pct + "% for " + targets.size() + " player(s)"), true);
                            return targets.size();
                        }))));
    }
}
