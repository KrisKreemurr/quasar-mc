package net.neoforged.neoforge.client.gui.modlist;

import java.net.URI;
import net.minecraft.network.chat.Component;
import net.neoforged.fml.IExtensionPoint;
import org.jspecify.annotations.Nullable;

public interface ModDisplayInfo extends IExtensionPoint {
   String id();

   Component displayName();

   String version();

   Component authors();

   Component credits();

   Component description();

   Component license();

   @Nullable
   ImageResource banner();

   @Nullable
   ImageResource icon();

   default boolean iconBlur() {
      return false;
   }

   @Nullable
   URI displayUrl();

   @Nullable
   URI issuesUrl();
}
