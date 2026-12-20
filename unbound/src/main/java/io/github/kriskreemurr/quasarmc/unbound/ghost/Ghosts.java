package io.github.kriskreemurr.quasarmc.unbound.ghost;

import com.mojang.serialization.Codec;
import io.github.kriskreemurr.quasarmc.unbound.QuasarUnbound;
import io.github.kriskreemurr.quasarmc.unbound.mixin.LivingEntityDeathLootInvoker;
import io.github.kriskreemurr.quasarmc.unbound.vigil.VigilGates;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.player.PlayerXpEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * Ghosts, slice 1 (user, 2026-12-20; design in claude/spawn-gates-and-death.md and survival-and-player-ideas.md).
 *
 * <p>Dying no longer shows the death screen: the death still happens (death message, items and XP scatter the
 * vanilla way, death stats, last death location), but the player stays where they fell as a ghost. Ghosts can't
 * be hurt, can't pick up, use, place, break or attack anything, mobs ignore them and they don't push or get
 * pushed. They float fast and low (flight held close to the ground on the client). Floating into an awake Vigil
 * Gate's opening brings them back: they step out onto its ring, weakened.</p>
 *
 * <p>Not yet: skeletons, Telltale Heart, effigies, sanity effects, ghost light, Figura ghost children.</p>
 */
public final class Ghosts {
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, QuasarUnbound.MODID);
    public static final Supplier<AttachmentType<Boolean>> GHOST = ATTACHMENTS.register("ghost",
            () -> AttachmentType.builder(() -> false).serialize(Codec.BOOL.fieldOf("value")).sync(ByteBufCodecs.BOOL).build());

    public static final float GHOST_FLY_SPEED = 0.075f;
    public static final float REVIVE_HEALTH = 8f;

    private Ghosts() {}

    public static boolean isGhost(Entity e) {
        return e instanceof Player p && p.getData(GHOST);
    }

    public static void register(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
        var bus = NeoForge.EVENT_BUS;

        bus.addListener(LivingDeathEvent.class, e -> {
            if (e.getEntity() instanceof ServerPlayer p && !p.isSpectator()) {
                e.setCanceled(true);
                if (isGhost(p)) { p.setHealth(p.getMaxHealth()); return; }
                becomeGhost(p, e.getSource());
            }
        });
        bus.addListener(LivingIncomingDamageEvent.class, e -> {
            if (!isGhost(e.getEntity())) return;
            DamageSource s = e.getSource();
            if (s.is(DamageTypes.FELL_OUT_OF_WORLD) && e.getEntity() instanceof ServerPlayer p) rescueFromVoid(p);
            e.setCanceled(true);
        });
        bus.addListener(LivingChangeTargetEvent.class, e -> {
            if (isGhost(e.getNewAboutToBeSetTarget())) e.setCanceled(true);
        });
        bus.addListener(ItemEntityPickupEvent.Pre.class, e -> {
            if (isGhost(e.getPlayer())) e.setCanPickup(net.minecraft.util.TriState.FALSE);
        });
        bus.addListener(PlayerXpEvent.PickupXp.class, e -> { if (isGhost(e.getEntity())) e.setCanceled(true); });
        bus.addListener(PlayerInteractEvent.RightClickBlock.class, e -> { if (isGhost(e.getEntity())) e.setCanceled(true); });
        bus.addListener(PlayerInteractEvent.RightClickItem.class, e -> { if (isGhost(e.getEntity())) e.setCanceled(true); });
        bus.addListener(PlayerInteractEvent.LeftClickBlock.class, e -> { if (isGhost(e.getEntity())) e.setCanceled(true); });
        bus.addListener(PlayerInteractEvent.EntityInteract.class, e -> { if (isGhost(e.getEntity())) e.setCanceled(true); });
        bus.addListener(AttackEntityEvent.class, e -> { if (isGhost(e.getEntity())) e.setCanceled(true); });
        bus.addListener(BreakBlockEvent.class, e -> { if (isGhost(e.getPlayer())) e.setCanceled(true); });
        bus.addListener(BlockEvent.EntityPlaceEvent.class, e -> { if (isGhost(e.getEntity())) e.setCanceled(true); });
        bus.addListener(PlayerTickEvent.Post.class, e -> {
            if (e.getEntity() instanceof ServerPlayer p && isGhost(p)) ghostTick(p);
        });
        bus.addListener(PlayerEvent.PlayerLoggedInEvent.class, e -> {
            if (e.getEntity() instanceof ServerPlayer p && isGhost(p)) setFlight(p, true);
        });
        bus.addListener(PlayerEvent.PlayerChangeGameModeEvent.class, e -> {
            // creative/spectator end being a ghost (admin escape hatch)
            if (e.getEntity() instanceof ServerPlayer p && isGhost(p) && !e.getNewGameMode().isSurvival()) {
                p.setData(GHOST, false);
            }
        });
    }

    // ------------------------------------------------------------------ dying

    private static void becomeGhost(ServerPlayer p, DamageSource source) {
        ServerLevel level = p.level();
        if (level.getGameRules().get(GameRules.SHOW_DEATH_MESSAGES)) {
            Component msg = p.getCombatTracker().getDeathMessage();
            p.level().getServer().getPlayerList().broadcastSystemMessage(msg, false);
        }
        boolean keep = level.getGameRules().get(GameRules.KEEP_INVENTORY);
        ((LivingEntityDeathLootInvoker) p).quasar$dropAllDeathLoot(level, source);
        if (!keep) {
            p.setExperienceLevels(0);
            p.setExperiencePoints(0);
        }
        p.awardStat(Stats.DEATHS);
        p.resetStat(Stats.CUSTOM.get(Stats.TIME_SINCE_DEATH));
        p.resetStat(Stats.CUSTOM.get(Stats.TIME_SINCE_REST));
        p.setLastDeathLocation(Optional.of(GlobalPos.of(level.dimension(), p.blockPosition())));
        p.getCombatTracker().recheckStatus();

        p.setHealth(p.getMaxHealth());
        p.removeAllEffects();
        p.clearFire();
        p.setTicksFrozen(0);
        p.setAirSupply(p.getMaxAirSupply());
        p.fallDistance = 0;
        p.setData(GHOST, true);
        setFlight(p, true);
        p.setDeltaMovement(0, 0.25, 0);
        p.needsSync = true;
        for (Mob m : level.getEntitiesOfClass(Mob.class, new AABB(p.blockPosition()).inflate(48), m -> m.getTarget() == p)) {
            m.setTarget(null);
        }
        level.playSound(null, p.blockPosition(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.5f, 0.8f);
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.SOUL, p.getX(), p.getY() + 1, p.getZ(), 16, 0.4, 0.6, 0.4, 0.03);
    }

    private static void ghostTick(ServerPlayer p) {
        if (!p.getAbilities().mayfly || !p.getAbilities().flying) setFlight(p, true);
        if (p.tickCount % 60 == 0) {
            p.sendOverlayMessage(Component.translatable("quasarmc_unbound.ghost.hint"));
        }
        VigilGates.tryRevive(p);
    }

    private static void rescueFromVoid(ServerPlayer p) {
        ServerLevel level = p.level();
        var spawn = level.getRespawnData().globalPos().pos();
        p.teleportTo(spawn.getX() + 0.5, spawn.getY() + 1, spawn.getZ() + 0.5);
        p.fallDistance = 0;
    }

    // ------------------------------------------------------------------ coming back

    /** Called by a Vigil Gate; the gate places the player. */
    public static void revive(ServerPlayer p) {
        p.setData(GHOST, false);
        setFlight(p, false);
        p.setHealth(Math.min(p.getMaxHealth(), REVIVE_HEALTH));
        p.fallDistance = 0;
        p.level().getServer().getPlayerList().broadcastSystemMessage(
                Component.translatable("quasarmc_unbound.ghost.revived_gate", p.getDisplayName()), false);
    }

    private static void setFlight(ServerPlayer p, boolean ghost) {
        Abilities a = p.getAbilities();
        if (ghost) {
            a.mayfly = true;
            a.flying = true;
            a.setFlyingSpeed(GHOST_FLY_SPEED);
        } else {
            p.gameMode().updatePlayerAbilities(a);
            a.setFlyingSpeed(0.05f);
        }
        p.onUpdateAbilities();
    }
}
