package net.neoforged.neoforge.common.world;

import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributeMap;
import net.minecraft.world.attribute.EnvironmentAttributeMap.Builder;
import net.minecraft.world.attribute.EnvironmentAttributeMap.Entry;
import org.jspecify.annotations.Nullable;

public final class EnvironmentAttributeMapBuilder extends Builder {
   public static EnvironmentAttributeMapBuilder copyOf(EnvironmentAttributeMap map) {
      EnvironmentAttributeMapBuilder builder = new EnvironmentAttributeMapBuilder();
      builder.putAll(map);
      return builder;
   }

   private EnvironmentAttributeMapBuilder() {
   }

   @Nullable
   public <V> Entry<V, ?> get(EnvironmentAttribute<V> attribute) {
      return (Entry<V, ?>)this.entries.get(attribute);
   }
}
