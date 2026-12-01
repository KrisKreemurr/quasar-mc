package net.neoforged.neoforge.registries.datamaps.builtin;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public record Flammable(int igniteOdds, int burnOdds) {
   public static final Codec<Flammable> CODEC = RecordCodecBuilder.create(
      instance -> instance.group(
            Codec.INT.fieldOf("ignite_odds").forGetter(Flammable::igniteOdds), Codec.INT.fieldOf("burn_odds").forGetter(Flammable::burnOdds)
         )
         .apply(instance, Flammable::new)
   );
}
