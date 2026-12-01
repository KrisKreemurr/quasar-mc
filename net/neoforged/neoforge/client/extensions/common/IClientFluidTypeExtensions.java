package net.neoforged.neoforge.client.extensions.common;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.environment.FogEnvironment;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState.WaterOverlay;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.fluids.FluidType;
import org.joml.Vector4f;
import org.jspecify.annotations.Nullable;

public interface IClientFluidTypeExtensions {
   IClientFluidTypeExtensions DEFAULT = new IClientFluidTypeExtensions() {};

   static IClientFluidTypeExtensions of(FluidState state) {
      return of(state.getFluidType());
   }

   static IClientFluidTypeExtensions of(Fluid fluid) {
      return of(fluid.getFluidType());
   }

   static IClientFluidTypeExtensions of(FluidType type) {
      return ClientExtensionsManager.FLUID_TYPE_EXTENSIONS.getOrDefault(type, DEFAULT);
   }

   @Nullable
   default Identifier getRenderOverlayTexture(Minecraft mc) {
      return null;
   }

   default void extractOverlay(Minecraft minecraft, LocalPlayer player, PlayerRenderState playerRenderState, BlockPos eyePos, float brightness) {
      Identifier texture = this.getRenderOverlayTexture(minecraft);
      if (texture != null) {
         int color = ARGB.colorFromFloat(0.1F, brightness, brightness, brightness);
         WaterOverlay overlay = new WaterOverlay(color, -player.getYRot() / 64.0F, player.getXRot() / 64.0F);
         playerRenderState.customFluidOverlayRenderer = (var2x, var3x, submitNodeCollector, poseStack, var6x, var7x, var8x) -> {
            ScreenEffectRenderer.submitFluid(overlay, poseStack, submitNodeCollector, texture);
            return true;
         };
      }
   }

   default void modifyFogColor(Camera camera, float partialTick, ClientLevel level, int renderDistance, float darkenWorldAmount, Vector4f fluidFogColor) {
   }

   default void modifyFogRender(Camera camera, @Nullable FogEnvironment environment, float renderDistance, float partialTick, FogData fogData) {
   }
}
