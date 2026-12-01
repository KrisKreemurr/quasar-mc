package net.neoforged.neoforge.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.RenderPipeline.Snippet;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.oit.OitPipelineSet;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;

@EventBusSubscriber(
   value = {Dist.CLIENT},
   modid = "neoforge"
)
public final class NeoForgeRenderPipelines {
   private static final Snippet ITEM_UNLIT_SNIPPET = RenderPipeline.builder(new Snippet[]{RenderPipelines.ITEM_SNIPPET})
      .withVertexShader(Identifier.parse("neoforge:core/item_unlit"))
      .withShaderDefine("ALPHA_CUTOUT", 0.1F)
      .buildSnippet();
   private static final Snippet OIT_ITEM_UNLIT_SNIPPET = RenderPipeline.builder(new Snippet[]{RenderPipelines.OIT_ITEM_SNIPPET})
      .withVertexShader(Identifier.parse("neoforge:core/item_unlit"))
      .buildSnippet();
   public static final RenderPipeline ITEM_CUTOUT_UNLIT = RenderPipeline.builder(new Snippet[]{ITEM_UNLIT_SNIPPET})
      .withLocation(Identifier.parse("neoforge:pipeline/item_cutout_unlit"))
      .withColorTargetState(ColorTargetState.DEFAULT)
      .build();
   public static final RenderPipeline ITEM_CUTOUT_UNLIT_GLINT = RenderPipeline.builder(new Snippet[]{ITEM_UNLIT_SNIPPET, RenderPipelines.GLINT_SNIPPET})
      .withLocation(Identifier.parse("neoforge:pipeline/item_cutout_unlit_glint"))
      .withColorTargetState(ColorTargetState.DEFAULT)
      .build();
   public static final RenderPipeline ITEM_CUTOUT_UNLIT_GLINT_SPECIAL = RenderPipeline.builder(
         new Snippet[]{ITEM_UNLIT_SNIPPET, RenderPipelines.GLINT_SPECIAL_SNIPPET}
      )
      .withLocation(Identifier.parse("neoforge:pipeline/item_cutout_unlit_glint_special"))
      .withVertexBinding(0, DefaultVertexFormat.ENTITY_GLINT_SPECIAL)
      .withColorTargetState(ColorTargetState.DEFAULT)
      .build();
   public static final RenderPipeline ITEM_TRANSLUCENT_UNLIT = RenderPipeline.builder(new Snippet[]{ITEM_UNLIT_SNIPPET})
      .withLocation(Identifier.parse("neoforge:pipeline/item_translucent_unlit"))
      .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
      .build();
   public static final OitPipelineSet OIT_ITEM_UNLIT = OitPipelineSet.builder(
         Identifier.parse("neoforge:item_unlit"), RenderPipeline.builder(new Snippet[]{OIT_ITEM_UNLIT_SNIPPET})
      )
      .withAccumulateModifier(accumulate -> accumulate.withBindGroupLayout(BindGroupLayouts.SAMPLER1).withBindGroupLayout(BindGroupLayouts.SAMPLER2))
      .build();
   public static final RenderPipeline ITEM_TRANSLUCENT_UNLIT_GLINT = RenderPipeline.builder(new Snippet[]{ITEM_UNLIT_SNIPPET, RenderPipelines.GLINT_SNIPPET})
      .withLocation(Identifier.parse("neoforge:pipeline/item_translucent_unlit_glint"))
      .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
      .build();
   public static final OitPipelineSet OIT_ITEM_UNLIT_GLINT = OitPipelineSet.builder(
         Identifier.parse("neoforge:item_unlit_glint"), RenderPipeline.builder(new Snippet[]{OIT_ITEM_UNLIT_SNIPPET})
      )
      .withAccumulateModifier(
         accumulate -> accumulate.withSnippet(RenderPipelines.GLINT_SNIPPET)
            .withBindGroupLayout(BindGroupLayouts.GLOBALS)
            .withBindGroupLayout(BindGroupLayouts.SAMPLER1)
            .withBindGroupLayout(BindGroupLayouts.SAMPLER2)
      )
      .build();
   public static final RenderPipeline ITEM_TRANSLUCENT_UNLIT_GLINT_SPECIAL = RenderPipeline.builder(
         new Snippet[]{ITEM_UNLIT_SNIPPET, RenderPipelines.GLINT_SPECIAL_SNIPPET}
      )
      .withLocation(Identifier.parse("neoforge:pipeline/item_translucent_unlit_glint_special"))
      .withVertexBinding(0, DefaultVertexFormat.ENTITY_GLINT_SPECIAL)
      .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
      .build();
   public static final OitPipelineSet OIT_ITEM_UNLIT_GLINT_SPECIAL = OitPipelineSet.builder(
         Identifier.parse("neoforge:item_unlit_glint_special"),
         RenderPipeline.builder(new Snippet[]{OIT_ITEM_UNLIT_SNIPPET}).withVertexBinding(0, DefaultVertexFormat.ENTITY_GLINT_SPECIAL)
      )
      .withAccumulateModifier(
         accumulate -> accumulate.withSnippet(RenderPipelines.GLINT_SPECIAL_SNIPPET)
            .withBindGroupLayout(BindGroupLayouts.GLOBALS)
            .withBindGroupLayout(BindGroupLayouts.SAMPLER1)
            .withBindGroupLayout(BindGroupLayouts.SAMPLER2)
      )
      .build();
   public static final RenderPipeline ENTITY_UNLIT_TRANSLUCENT = RenderPipeline.builder(new Snippet[]{RenderPipelines.ENTITY_SNIPPET})
      .withLocation(Identifier.parse("neoforge:pipeline/entity_unlit_translucent"))
      .withShaderDefine("ALPHA_CUTOUT", 0.1F)
      .withShaderDefine("NO_CARDINAL_LIGHTING")
      .withBindGroupLayout(BindGroupLayouts.SAMPLER1)
      .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
      .withCull(false)
      .build();
   public static final OitPipelineSet OIT_ENTITY_UNLIT = OitPipelineSet.builder(
         Identifier.parse("neoforge:entity_unlit"), RenderPipeline.builder(new Snippet[]{RenderPipelines.OIT_ENTITY_SNIPPET}).withCull(false)
      )
      .withAccumulateModifier(
         accumulate -> accumulate.withShaderDefine("NO_CARDINAL_LIGHTING")
            .withBindGroupLayout(BindGroupLayouts.SAMPLER1)
            .withBindGroupLayout(BindGroupLayouts.SAMPLER2)
      )
      .build();

   @SubscribeEvent
   static void registerPipelines(RegisterRenderPipelinesEvent event) {
      event.registerPipeline(ITEM_CUTOUT_UNLIT);
      event.registerPipeline(ITEM_CUTOUT_UNLIT_GLINT);
      event.registerPipeline(ITEM_CUTOUT_UNLIT_GLINT_SPECIAL);
      event.registerPipeline(ITEM_TRANSLUCENT_UNLIT);
      event.registerOitPipelineSet(OIT_ITEM_UNLIT);
      event.registerPipeline(ITEM_TRANSLUCENT_UNLIT_GLINT);
      event.registerOitPipelineSet(OIT_ITEM_UNLIT_GLINT);
      event.registerPipeline(ITEM_TRANSLUCENT_UNLIT_GLINT_SPECIAL);
      event.registerOitPipelineSet(OIT_ITEM_UNLIT_GLINT_SPECIAL);
      event.registerPipeline(ENTITY_UNLIT_TRANSLUCENT);
      event.registerOitPipelineSet(OIT_ENTITY_UNLIT);
   }

   private NeoForgeRenderPipelines() {
   }
}
