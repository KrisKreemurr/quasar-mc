package net.neoforged.neoforge.common.extensions;

import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.Advancement.Builder;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.common.conditions.ICondition;

public interface IAdvancementBuilderExtension {
   private Builder self() {
      return (Builder)this;
   }

   default AdvancementHolder save(BootstrapContext<Advancement> output, Identifier id) {
      return this.save(output, id);
   }

   default AdvancementHolder save(BootstrapContext<Advancement> output, Identifier id, ICondition... conditions) {
      AdvancementHolder advancementholder = this.self().build(id);
      advancementholder.register(output, conditions);
      return advancementholder;
   }
}
