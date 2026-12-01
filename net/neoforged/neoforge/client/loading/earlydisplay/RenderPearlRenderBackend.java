package net.neoforged.neoforge.client.loading.earlydisplay;

import com.mojang.blaze3d.pipeline.PipelineCache;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.platform.Window.FramebufferSize;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.logging.LogUtils;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.device.GpuSurface;
import com.mojang.renderpearl.api.device.SurfaceException;
import com.mojang.renderpearl.api.device.GpuSurface.Configuration;
import com.mojang.renderpearl.api.device.GpuSurface.PresentMode;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.BlendFactor;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.ShaderSource;
import com.mojang.renderpearl.api.pipeline.ShaderType;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout.Builder;
import com.mojang.renderpearl.api.pipeline.RenderPipeline.Snippet;
import com.mojang.renderpearl.api.pipeline.ShaderSource.CachedIncludeSource;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.renderpearl.api.vertex.VertexFormat;
import com.mojang.renderpearl.util.UncheckedAutoCloseable;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.neoforged.fml.earlydisplay.render.ElementShader;
import net.neoforged.fml.earlydisplay.render.backend.ELSBuffer;
import net.neoforged.fml.earlydisplay.render.backend.ELSBufferSlice;
import net.neoforged.fml.earlydisplay.render.backend.ELSRenderBackend;
import net.neoforged.fml.earlydisplay.render.backend.ELSRenderPass;
import net.neoforged.fml.earlydisplay.render.backend.ELSRenderPipeline;
import net.neoforged.fml.earlydisplay.render.backend.ELSTexture;
import net.neoforged.fml.earlydisplay.render.backend.TextureFormat;
import net.neoforged.fml.earlydisplay.render.backend.ELSBuffer.Usage;
import net.neoforged.fml.earlydisplay.render.backend.ELSRenderBackend.FramebufferSizeListener;
import net.neoforged.fml.earlydisplay.theme.NativeBuffer;
import net.neoforged.fml.earlydisplay.theme.ThemeColor;
import org.joml.Vector4f;
import org.joml.Vector4fc;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

public final class RenderPearlRenderBackend extends ELSRenderBackend {
   private static final Logger LOGGER = LogUtils.getLogger();
   @com.mojang.renderpearl.api.textures.GpuTexture.Usage
   private static final int TEX_USAGE = 15;
   private static final ColorTargetState COLOR_STATE = new ColorTargetState(
      new BlendFunction(BlendFactor.SRC_ALPHA, BlendFactor.ONE_MINUS_SRC_ALPHA, BlendFactor.ZERO, BlendFactor.ONE)
   );
   private static final VertexFormat FORMAT_POS_TEX_COLOR = VertexFormat.builder(0)
      .addAttribute("position", GpuFormat.RG32_FLOAT)
      .addAttribute("uv", GpuFormat.RG32_FLOAT)
      .addAttribute("color", GpuFormat.RGBA8_UNORM)
      .build();
   private final GpuDevice device;
   private final Window window;
   private final Map<ELSRenderPipeline, CompiledRenderPipeline> pipelines;

   public RenderPearlRenderBackend(Window window) {
      this.device = RenderSystem.getDevice();
      this.window = window;
      super();
      this.pipelines = new IdentityHashMap<>();
   }

   public void preloadPipelines(Collection<ELSRenderPipeline> pipelines) {
      for (ELSRenderPipeline elsPipeline : pipelines) {
         ElementShader shader = elsPipeline.shader();
         Builder layoutBuilder = BindGroupLayout.builder();
         if (elsPipeline.texture() != null) {
            layoutBuilder.withUniform(elsPipeline.texture(), UniformType.COMBINED_IMAGE_SAMPLER);
         }

         for (String uniform : elsPipeline.uniforms()) {
            layoutBuilder.withUniform(uniform, UniformType.UNIFORM_BUFFER);
         }
         com.mojang.renderpearl.api.pipeline.RenderPipeline.Builder var11 = RenderPipeline.builder(new Snippet[0])
            .withLocation(makeId(shader.getName()))
            .withVertexShader(makeId(shader.getVertexShaderPath()))
            .withFragmentShader(makeId(shader.getFragmentShaderPath()))
            .withPrimitiveTopology(switch (elsPipeline.vertexMode()) {
               case TRIANGLES -> PrimitiveTopology.TRIANGLES;
               case QUADS -> PrimitiveTopology.QUADS;
               default -> throw new MatchException(null, null);
            })
            .withColorTargetState(COLOR_STATE);
         switch (elsPipeline.vertexFormat()) {
            case POS_TEX_COLOR:
               RenderPipeline pipeline = var11.withVertexBinding(0, FORMAT_POS_TEX_COLOR).withBindGroupLayout(layoutBuilder.build()).build();
               PipelineCache cache = new PipelineCache(this.device, makeShaderSource(shader));
               CompiledRenderPipeline compiledPipeline = cache.get(pipeline);
               if (compiledPipeline != null) {
                  this.pipelines.put(elsPipeline, compiledPipeline);
               } else {
                  LOGGER.error("Failed to compile pipeline '{}'", pipeline);
               }
               break;
            default:
               throw new MatchException(null, null);
         }
      }
   }

   public ELSTexture createTexture(String debugName, int width, int height, TextureFormat format, boolean linearFilter) {
      GpuFormat b3dFormat = switch (format) {
         case RGBA8_UNORM -> GpuFormat.RGBA8_UNORM;
         case RED8_UNORM -> GpuFormat.R8_UNORM;
         case RG32_FLOAT -> GpuFormat.RG32_FLOAT;
         default -> throw new MatchException(null, null);
      };
      GpuTexture texture = this.device.createTexture(debugName, 15, b3dFormat, width, height, 1, 1);
      GpuSampler sampler = RenderSystem.getSamplerCache().getClampToEdge(linearFilter ? FilterMode.LINEAR : FilterMode.NEAREST);
      return new RenderPearlTexture(format, texture, this.device.createTextureView(texture), sampler);
   }

   public void writeToTexture(ELSTexture texture, ByteBuffer pixels) {
      this.device.createCommandEncoder().writeToTexture(((RenderPearlTexture)texture).unwrap(), pixels, 0, 0, 0, 0, texture.width(), texture.height());
   }

   public ELSBuffer createBuffer(String label, Set<Usage> usage, long size) {
      int usageMask = RenderPearlConst.elsUsageToB3D(usage);
      return new RenderPearlBuffer(this.device.createBuffer(() -> label, usageMask, size), usage, usageMask);
   }

   public ELSBuffer createBuffer(String label, Set<Usage> usage, ByteBuffer data) {
      int usageMask = RenderPearlConst.elsUsageToB3D(usage);
      return new RenderPearlBuffer(this.device.createBuffer(() -> label, usageMask, data), usage, usageMask);
   }

   public void writeToBuffer(ELSBufferSlice buffer, ByteBuffer data) {
      this.device.createCommandEncoder().writeToBuffer(((RenderPearlBufferSlice)buffer).unwrap(), data);
   }

   public void copyBufferToBuffer(ELSBufferSlice source, ELSBufferSlice destination) {
      this.device.createCommandEncoder().copyToBuffer(((RenderPearlBufferSlice)source).unwrap(), ((RenderPearlBufferSlice)destination).unwrap());
   }

   public ELSBuffer getQuadAutoIndexBuffer(int indexCount) {
      return new RenderPearlBuffer(RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS).getBuffer(indexCount), Set.of(Usage.INDEX), 64);
   }

   public ELSRenderPass createRenderPass(String label, ELSTexture target, ThemeColor clearColor) {
      GpuTextureView texture = ((RenderPearlTexture)target).view();
      Optional<Vector4fc> clearColorVec = Optional.of(new Vector4f(clearColor.r(), clearColor.g(), clearColor.b(), clearColor.a()));
      return new RenderPearlRenderPass(this, this.device.createCommandEncoder().createRenderPass(() -> label, texture, clearColorVec));
   }

   public boolean startFrame(FramebufferSizeListener listener) {
      GpuSurface gpuSurface = Minecraft.getInstance().windowSurface();
      if (gpuSurface.isAcquired()) {
         return false;
      } else {
         this.window.updateFullscreenIfChanged();
         if ((Minecraft.getInstance().windowSurfaceNeedsReconfiguring || gpuSurface.isSuboptimal() && !Minecraft.getInstance().surfaceIsInvalid)
            && !this.window.isIconified()) {
            FramebufferSize framebufferSize = this.window.queryFramebufferSize();
            listener.accept(framebufferSize.width(), framebufferSize.height());
            PresentMode presentMode = PresentMode.getSupportedVsyncMode(
               gpuSurface.supportedPresentModes(), (Boolean)Minecraft.getInstance().options.enableVsync().get()
            );
            Configuration config = new Configuration(framebufferSize.width(), framebufferSize.height(), presentMode);

            try {
               gpuSurface.configure(config);
               Minecraft.getInstance().surfaceIsInvalid = false;
               Minecraft.getInstance().windowSurfaceNeedsReconfiguring = false;
            } catch (SurfaceException var8) {
               LOGGER.warn("Couldn't configure surface to {}: {}", config, var8);
               Minecraft.getInstance().surfaceIsInvalid = true;
            }
         }

         if (!Minecraft.getInstance().surfaceIsInvalid) {
            try {
               gpuSurface.acquireNextTexture();
            } catch (SurfaceException var7) {
               LOGGER.warn("Couldn't acquire next surface texture with config {}: {}", gpuSurface.currentConfiguration(), var7);
               Minecraft.getInstance().surfaceIsInvalid = true;
               Minecraft.getInstance().windowSurfaceNeedsReconfiguring = true;
            }
         }

         return true;
      }
   }

   public void presentTexture(ELSTexture texture, ThemeColor backgroundColor, int windowFBWidth, int windowFBHeight) {
      GpuSurface gpuSurface = Minecraft.getInstance().windowSurface();
      if (gpuSurface.isAcquired()) {
         gpuSurface.blitFromTexture(this.device.createCommandEncoder(), ((RenderPearlTexture)texture).view());
      }

      this.device.createCommandEncoder().submit();
      if (gpuSurface.isAcquired()) {
         gpuSurface.present();
      }
   }

   public int getMaxTextureSize() {
      return this.device.getDeviceInfo().limits().maxTextureSize();
   }

   public long getWindowHandle() {
      return this.window.handle();
   }

   public void acquireContextOwnership(boolean createContext) {
   }

   public void releaseContextOwnership() {
   }

   public void guardResourceCleanup(Runnable cleanupTask) {
      cleanupTask.run();
   }

   public void close() {
      this.pipelines.values().forEach(UncheckedAutoCloseable::close);
   }

   public String name() {
      return "Blaze3D";
   }

   CompiledRenderPipeline getPipeline(ELSRenderPipeline elsPipeline) {
      CompiledRenderPipeline pipeline = this.pipelines.get(elsPipeline);
      if (pipeline == null) {
         throw new IllegalArgumentException("Unrecognized pipeline: " + elsPipeline);
      } else {
         return pipeline;
      }
   }

   private static Identifier makeId(String path) {
      return Identifier.fromNamespaceAndPath("neoforge", "fml_els/" + path);
   }

   private static ShaderSource makeShaderSource(final ElementShader shader) {
      return new ShaderSource() {
         @Nullable
         public String getShader(Identifier id, ShaderType type) {
            try {
               NativeBuffer buffer = switch (type) {
                  case VERTEX -> shader.loadVertexShader();
                  case FRAGMENT -> shader.loadFragmentShader();
                  default -> throw new MatchException(null, null);
               };
               String content = new String(buffer.toByteArray());
               buffer.close();
               return content;
            } catch (IOException var5) {
               return null;
            }
         }

         @Nullable
         public CachedIncludeSource getInclude(Identifier id) {
            return null;
         }

         public void close() {
         }
      };
   }
}
