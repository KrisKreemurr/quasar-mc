package net.neoforged.neoforge.client;

import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.renderer.oit.OitStage;
import net.minecraft.client.renderer.oit.OitRenderPassProvider.Parameters;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4fc;

public interface CustomCloudsRenderer {
   default void prepare(
      LevelRenderState levelRenderState, Vec3 camPos, CloudStatus cloudStatus, int cloudColor, float cloudHeight, int cloudRange, Matrix4fc modelViewMatrix
   ) {
   }

   default boolean renderClouds(LevelRenderState levelRenderState, CloudStatus cloudStatus, Matrix4fc modelViewMatrix, RenderPass renderPass) {
      return false;
   }

   default boolean renderCloudsOit(
      LevelRenderState levelRenderState,
      CloudStatus cloudStatus,
      Matrix4fc modelViewMatrix,
      OitStage stage,
      GpuTextureView mainDepthTextureView,
      Parameters params
   ) {
      return false;
   }
}
