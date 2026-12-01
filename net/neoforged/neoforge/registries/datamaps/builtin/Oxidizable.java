package net.neoforged.neoforge.registries.datamaps.builtin;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;

public record Oxidizable(Block nextOxidationStage, boolean generateBlockTransform) {
   public static final Codec<Oxidizable> CODEC = RecordCodecBuilder.create(
      in -> in.group(
            BuiltInRegistries.BLOCK.byNameCodec().fieldOf("next_oxidation_stage").forGetter(Oxidizable::nextOxidationStage),
            Codec.BOOL.optionalFieldOf("generate_block_transform", true).forGetter(Oxidizable::generateBlockTransform)
         )
         .apply(in, Oxidizable::new)
   );

   public Oxidizable(Block nextOxidationStage) {
      this(nextOxidationStage, true);
   }
}
