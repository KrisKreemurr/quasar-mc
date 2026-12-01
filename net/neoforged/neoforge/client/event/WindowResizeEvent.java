package net.neoforged.neoforge.client.event;

import com.mojang.blaze3d.platform.Window;
import net.neoforged.bus.api.Event;
import org.jetbrains.annotations.ApiStatus.Internal;

public class WindowResizeEvent extends Event {
   private final Window window;

   @Internal
   public WindowResizeEvent(Window window) {
      this.window = window;
   }

   public Window getWindow() {
      return this.window;
   }
}
