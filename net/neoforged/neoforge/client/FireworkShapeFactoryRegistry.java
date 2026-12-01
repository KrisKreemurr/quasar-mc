package net.neoforged.neoforge.client;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.particle.FireworkParticles.Starter;
import net.minecraft.world.item.component.FireworkExplosion.Shape;
import org.jspecify.annotations.Nullable;

public class FireworkShapeFactoryRegistry {
   private static final Map<Shape, FireworkShapeFactoryRegistry.Factory> factories = new HashMap<>();

   public static void register(Shape shape, FireworkShapeFactoryRegistry.Factory factory) {
      factories.put(shape, factory);
   }

   @Nullable
   public static FireworkShapeFactoryRegistry.Factory get(Shape shape) {
      return factories.get(shape);
   }

   public interface Factory {
      void build(Starter var1, boolean var2, boolean var3, int[] var4, int[] var5);
   }
}
