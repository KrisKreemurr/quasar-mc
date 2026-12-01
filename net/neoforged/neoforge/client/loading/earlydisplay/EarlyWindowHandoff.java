package net.neoforged.neoforge.client.loading.earlydisplay;

import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.platform.Window.FramebufferSize;
import java.nio.IntBuffer;
import net.neoforged.fml.loading.EarlyLoadingScreenController;
import net.neoforged.fml.loading.EarlyLoadingScreenController.WindowState;
import org.lwjgl.sdl.SDLVideo;
import org.lwjgl.system.MemoryStack;

public final class EarlyWindowHandoff {
   public static void startWindowHandoff() {
      EarlyLoadingScreenController earlyLoadingScreen = EarlyLoadingScreenController.current();
      if (earlyLoadingScreen != null) {
         earlyLoadingScreen.stopEventPolling();
      }
   }

   public static void completeWindowHandoff(Window window) {
      EarlyLoadingScreenController earlyLoadingScreen = EarlyLoadingScreenController.current();
      if (earlyLoadingScreen == null) {
         SDLVideo.SDL_ShowWindow(window.handle());
      } else {
         WindowState state = earlyLoadingScreen.handOverToMinecraft(() -> new RenderPearlRenderBackend(window));
         long windowHandle = window.handle();
         if (!window.isWindowFullscreen()) {
            if (state.posValid() && !state.minimized()) {
               SDLVideo.SDL_SetWindowPosition(windowHandle, state.x(), state.y());
               window.onMove(state.x(), state.y());
            }

            if (state.maximized()) {
               SDLVideo.SDL_MaximizeWindow(windowHandle);
            } else {
               SDLVideo.SDL_SetWindowSize(windowHandle, state.width(), state.height());
            }

            if (state.minimized()) {
               SDLVideo.SDL_MinimizeWindow(windowHandle);
               window.onIconified(true);
            }

            window.syncWindow();
            MemoryStack stack = MemoryStack.stackPush();

            try {
               IntBuffer width = stack.callocInt(1);
               IntBuffer height = stack.callocInt(1);
               if (SDLVideo.SDL_GetWindowSize(windowHandle, width, height)) {
                  window.onResize(width.get(), height.get());
               }
            } catch (Throwable var9) {
               if (stack != null) {
                  try {
                     stack.close();
                  } catch (Throwable var8) {
                     var9.addSuppressed(var8);
                  }
               }

               throw var9;
            }

            if (stack != null) {
               stack.close();
            }

            FramebufferSize framebufferSize = window.queryFramebufferSize();
            window.onFramebufferResize(framebufferSize.width(), framebufferSize.height());
         }

         SDLVideo.SDL_ShowWindow(windowHandle);
         earlyLoadingScreen.periodicTick();
      }
   }

   private EarlyWindowHandoff() {
   }
}
