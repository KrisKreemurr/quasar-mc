package net.neoforged.neoforge.client.event;

import net.minecraft.client.Camera;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.neoforge.client.CustomBlockScreenEffectRenderer;
import org.jetbrains.annotations.ApiStatus.Internal;

public class ExtractBlockScreenEffectEvent extends Event implements ICancellableEvent {
   private final LocalPlayer player;
   private final PlayerRenderState playerRenderState;
   private final BlockPos pos;
   private final BlockState state;
   private final Camera camera;
   private final float worldPartialTick;
   private final float playerPartialTick;
   private final ExtractBlockScreenEffectEvent.OverlayType overlayType;

   @Internal
   public ExtractBlockScreenEffectEvent(
      LocalPlayer player,
      PlayerRenderState playerRenderState,
      BlockPos pos,
      BlockState state,
      Camera camera,
      float worldPartialTick,
      float playerPartialTick,
      ExtractBlockScreenEffectEvent.OverlayType type
   ) {
      this.player = player;
      this.playerRenderState = playerRenderState;
      this.pos = pos;
      this.state = state;
      this.camera = camera;
      this.worldPartialTick = worldPartialTick;
      this.playerPartialTick = playerPartialTick;
      this.overlayType = type;
   }

   public LocalPlayer getPlayer() {
      return this.player;
   }

   public PlayerRenderState getPlayerRenderState() {
      return this.playerRenderState;
   }

   public BlockPos getPos() {
      return this.pos;
   }

   public BlockState getState() {
      return this.state;
   }

   public Camera getCamera() {
      return this.camera;
   }

   public float getWorldPartialTick() {
      return this.worldPartialTick;
   }

   public float getPlayerPartialTick() {
      return this.playerPartialTick;
   }

   public ExtractBlockScreenEffectEvent.OverlayType getOverlayType() {
      return this.overlayType;
   }

   public void setCustomRenderer(CustomBlockScreenEffectRenderer renderer) {
      switch (this.overlayType) {
         case FIRE:
            this.playerRenderState.customFireOverlayRenderer = renderer;
            break;
         case BLOCK:
            this.playerRenderState.customBlockOverlayRenderer = renderer;
            break;
         case WATER:
            this.playerRenderState.customFluidOverlayRenderer = renderer;
      }
   }

   public void setCanceled(boolean canceled) {
      super.setCanceled(canceled);
      if (this.overlayType == ExtractBlockScreenEffectEvent.OverlayType.FIRE && this.playerRenderState.customFireOverlayRenderer == null) {
         this.playerRenderState.customFireOverlayRenderer = CustomBlockScreenEffectRenderer.NO_OP;
      }
   }

   public static enum OverlayType {
      FIRE,
      BLOCK,
      WATER;
   }
}
