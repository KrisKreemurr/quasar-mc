package io.github.kriskreemurr.quasarmc.unbound.mixin;

import io.github.kriskreemurr.quasarmc.unbound.voice.Voices;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageEffects;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Plain hits (and berry-bush pokes) use the player's chosen voice; drowning, fire and freezing keep vanilla's. */
@Mixin(Player.class)
public abstract class VoiceHurtSoundMixin {
    @Inject(method = "getHurtSound", at = @At("HEAD"), cancellable = true)
    private void quasar$voice(DamageSource source, CallbackInfoReturnable<SoundEvent> cir) {
        DamageEffects fx = source.type().effects();
        if (fx != DamageEffects.HURT && fx != DamageEffects.POKING && fx != DamageEffects.THORNS) return;
        SoundEvent s = Voices.hurtSound((Player) (Object) this);
        if (s != null) cir.setReturnValue(s);
    }
}
