package net.neoforged.neoforge.client.gui.modlist;

import java.net.URI;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

final class BlankModDisplayInfo implements ModDisplayInfo {
   public static final BlankModDisplayInfo INSTANCE = new BlankModDisplayInfo();

   private BlankModDisplayInfo() {
   }

   @Override
   public String id() {
      return "";
   }

   @Override
   public Component displayName() {
      return Component.empty();
   }

   @Override
   public String version() {
      return "";
   }

   @Override
   public Component authors() {
      return Component.empty();
   }

   @Override
   public Component credits() {
      return Component.empty();
   }

   @Override
   public Component description() {
      return Component.empty();
   }

   @Override
   public Component license() {
      return Component.empty();
   }

   @Nullable
   @Override
   public ImageResource banner() {
      return null;
   }

   @Nullable
   @Override
   public ImageResource icon() {
      return null;
   }

   @Nullable
   @Override
   public URI displayUrl() {
      return null;
   }

   @Nullable
   @Override
   public URI issuesUrl() {
      return null;
   }
}
