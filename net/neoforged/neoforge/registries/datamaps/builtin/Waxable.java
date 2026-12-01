package net.neoforged.neoforge.registries.datamaps.builtin;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;

public record Waxable(Block waxed, boolean generateBlockTransform) {
   public static final Codec<Waxable> CODEC = RecordCodecBuilder.create(
      in -> in.group(
            BuiltInRegistries.BLOCK.byNameCodec().fieldOf("waxed").forGetter(Waxable::waxed),
            Codec.BOOL.optionalFieldOf("generate_block_transform", true).forGetter(Waxable::generateBlockTransform)
         )
         .apply(in, Waxable::new)
   );

   public Waxable(Block waxed) {
      this(waxed, true);
   }
}
