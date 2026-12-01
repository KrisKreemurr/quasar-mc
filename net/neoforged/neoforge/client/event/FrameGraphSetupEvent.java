package net.neoforged.neoforge.client.event;

import com.mojang.blaze3d.framegraph.FrameGraphBuilder;
import net.minecraft.client.renderer.LevelTargetBundle;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.bus.api.Event;
import org.jetbrains.annotations.ApiStatus.Internal;
import org.joml.Matrix4fc;

public final class FrameGraphSetupEvent extends Event {
   private final FrameGraphBuilder builder;
   private final LevelTargetBundle targets;
   private final Frustum frustum;
   private final CameraRenderState cameraState;
   private final Matrix4fc modelViewMatrix;
   private final ProfilerFiller profiler;

   @Internal
   public FrameGraphSetupEvent(
      FrameGraphBuilder builder, LevelTargetBundle targets, CameraRenderState cameraState, Matrix4fc modelViewMatrix, ProfilerFiller profiler
   ) {
      this.builder = builder;
      this.targets = targets;
      this.frustum = cameraState.cullFrustum;
      this.cameraState = cameraState;
      this.modelViewMatrix = modelViewMatrix;
      this.profiler = profiler;
   }

   public FrameGraphBuilder getFrameGrapBuilder() {
      return this.builder;
   }

   public LevelTargetBundle getTargetBundle() {
      return this.targets;
   }

   public Frustum getFrustum() {
      return this.frustum;
   }

   public CameraRenderState getCameraState() {
      return this.cameraState;
   }

   public Matrix4fc getModelViewMatrix() {
      return this.modelViewMatrix;
   }

   public ProfilerFiller getProfiler() {
      return this.profiler;
   }
}
