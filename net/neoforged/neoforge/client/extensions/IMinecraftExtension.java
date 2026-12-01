package net.neoforged.neoforge.client.extensions;

import java.util.Locale;
import net.minecraft.client.Minecraft;

public interface IMinecraftExtension {
   private Minecraft self() {
      return (Minecraft)this;
   }

   default Locale getLocale() {
      return this.self().getLanguageManager().getJavaLocale();
   }
}
