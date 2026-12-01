package net.neoforged.neoforge.client.event;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.commands.RenderPass;
import java.util.Objects;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.oit.OitStage;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.neoforged.bus.api.Event;
import net.neoforged.neoforge.client.IRenderableSection;
import org.joml.Matrix4fc;
import org.jspecify.annotations.Nullable;

public abstract class RenderLevelStageEvent extends Event {
   private final LevelRenderer levelRenderer;
   private final LevelRenderState levelRenderState;
   private final PoseStack poseStack;
   private final Matrix4fc modelViewMatrix;
   private final Iterable<? extends IRenderableSection> renderableSections;
   @Nullable
   private final RenderPass renderPass;

   public RenderLevelStageEvent(
      LevelRenderer levelRenderer,
      LevelRenderState levelRenderState,
      @Nullable PoseStack poseStack,
      Matrix4fc modelViewMatrix,
      Iterable<? extends IRenderableSection> renderableSections,
      @Nullable RenderPass renderPass
   ) {
      this.levelRenderer = levelRenderer;
      this.levelRenderState = levelRenderState;
      this.poseStack = poseStack != null ? poseStack : new PoseStack();
      this.modelViewMatrix = modelViewMatrix;
      this.renderableSections = renderableSections;
      this.renderPass = renderPass;
   }

   public LevelRenderer getLevelRenderer() {
      return this.levelRenderer;
   }

   public LevelRenderState getLevelRenderState() {
      return this.levelRenderState;
   }

   public PoseStack getPoseStack() {
      return this.poseStack;
   }

   public Matrix4fc getModelViewMatrix() {
      return this.modelViewMatrix;
   }

   public Iterable<? extends IRenderableSection> getRenderableSections() {
      return this.renderableSections;
   }

   protected RenderPass getRenderPass() {
      return Objects.requireNonNull(this.renderPass, "This render stage does not provide an active render pass");
   }

   public static class AfterLevel extends RenderLevelStageEvent {
      public AfterLevel(
         LevelRenderer levelRenderer,
         LevelRenderState levelRenderState,
         @Nullable PoseStack poseStack,
         Matrix4fc modelViewMatrix,
         Iterable<? extends IRenderableSection> renderableSections
      ) {
         super(levelRenderer, levelRenderState, poseStack, modelViewMatrix, renderableSections, null);
      }
   }

   public static class AfterOpaqueBlocks extends RenderLevelStageEvent {
      public AfterOpaqueBlocks(
         LevelRenderer levelRenderer,
         LevelRenderState levelRenderState,
         @Nullable PoseStack poseStack,
         Matrix4fc modelViewMatrix,
         Iterable<? extends IRenderableSection> renderableSections,
         RenderPass renderPass
      ) {
         super(levelRenderer, levelRenderState, poseStack, modelViewMatrix, renderableSections, renderPass);
      }

      @Override
      public RenderPass getRenderPass() {
         return super.getRenderPass();
      }
   }

   public static class AfterOpaqueFeatures extends RenderLevelStageEvent {
      public AfterOpaqueFeatures(
         LevelRenderer levelRenderer,
         LevelRenderState levelRenderState,
         @Nullable PoseStack poseStack,
         Matrix4fc modelViewMatrix,
         Iterable<? extends IRenderableSection> renderableSections,
         RenderPass renderPass
      ) {
         super(levelRenderer, levelRenderState, poseStack, modelViewMatrix, renderableSections, renderPass);
      }

      @Override
      public RenderPass getRenderPass() {
         return super.getRenderPass();
      }
   }

   public static class AfterSky extends RenderLevelStageEvent {
      public AfterSky(
         LevelRenderer levelRenderer,
         LevelRenderState levelRenderState,
         @Nullable PoseStack poseStack,
         Matrix4fc modelViewMatrix,
         Iterable<? extends IRenderableSection> renderableSections
      ) {
         super(levelRenderer, levelRenderState, poseStack, modelViewMatrix, renderableSections, null);
      }
   }

   public static class AfterTranslucentBlocks extends RenderLevelStageEvent {
      public AfterTranslucentBlocks(
         LevelRenderer levelRenderer,
         LevelRenderState levelRenderState,
         @Nullable PoseStack poseStack,
         Matrix4fc modelViewMatrix,
         Iterable<? extends IRenderableSection> renderableSections,
         RenderPass renderPass
      ) {
         super(levelRenderer, levelRenderState, poseStack, modelViewMatrix, renderableSections, renderPass);
      }

      @Override
      public RenderPass getRenderPass() {
         return super.getRenderPass();
      }
   }

   public static class AfterTranslucentFeatures extends RenderLevelStageEvent {
      public AfterTranslucentFeatures(
         LevelRenderer levelRenderer,
         LevelRenderState levelRenderState,
         @Nullable PoseStack poseStack,
         Matrix4fc modelViewMatrix,
         Iterable<? extends IRenderableSection> renderableSections,
         RenderPass renderPass
      ) {
         super(levelRenderer, levelRenderState, poseStack, modelViewMatrix, renderableSections, renderPass);
      }

      @Override
      public RenderPass getRenderPass() {
         return super.getRenderPass();
      }
   }

   public static class AfterTranslucentParticles extends RenderLevelStageEvent {
      public AfterTranslucentParticles(
         LevelRenderer levelRenderer,
         LevelRenderState levelRenderState,
         @Nullable PoseStack poseStack,
         Matrix4fc modelViewMatrix,
         Iterable<? extends IRenderableSection> renderableSections,
         RenderPass renderPass
      ) {
         super(levelRenderer, levelRenderState, poseStack, modelViewMatrix, renderableSections, renderPass);
      }

      @Override
      public RenderPass getRenderPass() {
         return super.getRenderPass();
      }
   }

   public static class AfterWeather extends RenderLevelStageEvent {
      public AfterWeather(
         LevelRenderer levelRenderer,
         LevelRenderState levelRenderState,
         @Nullable PoseStack poseStack,
         Matrix4fc modelViewMatrix,
         Iterable<? extends IRenderableSection> renderableSections,
         RenderPass renderPass
      ) {
         super(levelRenderer, levelRenderState, poseStack, modelViewMatrix, renderableSections, renderPass);
      }

      @Override
      public RenderPass getRenderPass() {
         return super.getRenderPass();
      }
   }

   public static class OitTranslucent extends RenderLevelStageEvent {
      private final OitStage oitStage;

      public OitTranslucent(
         LevelRenderer levelRenderer,
         LevelRenderState levelRenderState,
         OitStage oitStage,
         @Nullable PoseStack poseStack,
         Matrix4fc modelViewMatrix,
         Iterable<? extends IRenderableSection> renderableSections,
         RenderPass renderPass
      ) {
         super(levelRenderer, levelRenderState, poseStack, modelViewMatrix, renderableSections, renderPass);
         this.oitStage = oitStage;
      }

      public OitStage getOitStage() {
         return this.oitStage;
      }

      @Override
      public RenderPass getRenderPass() {
         return super.getRenderPass();
      }
   }
}
