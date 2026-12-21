package io.github.kriskreemurr.quasarmc.unbound.voice;

import com.mojang.serialization.Codec;
import io.github.kriskreemurr.quasarmc.unbound.QuasarUnbound;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

/**
 * Player voices (user, 2026-12-21): a Voice option on the Skin Customization screen (Auto / Steve / Alex /
 * Vanilla). The client resolves Auto from its own skin's arm type and sends the voice; the server keeps it in a
 * saved, synced attachment, so every client plays each player's own voice for their hurt sounds. Only plain hits
 * (and berry-bush pokes) use the voice; drowning, burning and freezing keep vanilla's special sounds.
 */
public final class Voices {
    public static final int VANILLA = 0, STEVE = 1, ALEX = 2;

    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, QuasarUnbound.MODID);
    public static final Supplier<AttachmentType<Integer>> VOICE = ATTACHMENTS.register("voice",
            () -> AttachmentType.builder(() -> VANILLA).serialize(Codec.INT.fieldOf("value")).sync(ByteBufCodecs.VAR_INT).build());

    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, QuasarUnbound.MODID);
    public static final Supplier<SoundEvent> STEVE_HURT = SOUNDS.register("voice.steve.hurt", SoundEvent::createVariableRangeEvent);
    public static final Supplier<SoundEvent> ALEX_HURT = SOUNDS.register("voice.alex.hurt", SoundEvent::createVariableRangeEvent);

    /** client → server: "my voice is ..." (already resolved from Auto) */
    public record SetVoice(int voice) implements CustomPacketPayload {
        public static final Type<SetVoice> TYPE = new Type<>(Identifier.fromNamespaceAndPath(QuasarUnbound.MODID, "set_voice"));
        public static final StreamCodec<RegistryFriendlyByteBuf, SetVoice> STREAM_CODEC =
                ByteBufCodecs.VAR_INT.<RegistryFriendlyByteBuf>cast().map(SetVoice::new, SetVoice::voice);

        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    private Voices() {}

    public static void register(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
        SOUNDS.register(modBus);
        modBus.addListener(RegisterPayloadHandlersEvent.class, e -> e.registrar("1")
                .playToServer(SetVoice.TYPE, SetVoice.STREAM_CODEC, (payload, ctx) -> {
                    int v = payload.voice();
                    if (v < VANILLA || v > ALEX) v = VANILLA;
                    ((ServerPlayer) ctx.player()).setData(VOICE, v);
                }));
    }

    /** this player's hurt sound for a plain hit, or null to keep vanilla */
    public static SoundEvent hurtSound(Player p) {
        return switch (p.getData(VOICE)) {
            case STEVE -> STEVE_HURT.get();
            case ALEX -> ALEX_HURT.get();
            default -> null;
        };
    }
}
