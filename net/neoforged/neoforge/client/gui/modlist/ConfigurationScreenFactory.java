package net.neoforged.neoforge.client.gui.modlist;

import java.util.function.UnaryOperator;
import net.minecraft.client.gui.screens.Screen;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import org.jetbrains.annotations.ApiStatus.Internal;
import org.jspecify.annotations.Nullable;

@FunctionalInterface
@Internal
interface ConfigurationScreenFactory {
   ConfigurationScreenFactory DEFAULT = displayInfo -> {
      ModContainer container = (ModContainer)ModList.get().getModContainerById(displayInfo.id()).orElse(null);
      if (container == null) {
         return null;
      } else {
         IConfigScreenFactory factory = (IConfigScreenFactory)container.getCustomExtension(IConfigScreenFactory.class).orElse(null);
         return factory == null ? null : parentScreen -> factory.createScreen(container, parentScreen);
      }
   };

   @Nullable
   UnaryOperator<Screen> create(ModDisplayInfo var1);
}
