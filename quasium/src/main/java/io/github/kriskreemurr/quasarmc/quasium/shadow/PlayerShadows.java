package io.github.kriskreemurr.quasarmc.quasium.shadow;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.ShaderType;
import com.mojang.renderpearl.api.pipeline.PolygonMode;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.renderpearl.api.textures.AddressMode;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.kriskreemurr.quasarmc.quasium.Quasium;
import io.github.kriskreemurr.quasarmc.quasium.QuasiumConfig;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderBuffers;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.neoforged.neoforge.client.pipeline.PipelineModifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryStack;

import java.lang.reflect.Field;
import java.nio.ByteBuffer;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;

/**
 * Quasium player shadows: pixel-perfect sun shadows cast by players (you included, in first person too).
 *
 * <ol>
 * <li><b>Shadow map.</b> Every frame the players near the camera are drawn from the sun's point of view (orthographic,
 *     reverse-Z) into a small depth image, with their normal entity pipelines: transparent texture pixels are cut out,
 *     so holes in a skin or Figura avatar cast holes. Terrain is never drawn into it.</li>
 * <li><b>Player data.</b> The players near the camera are drawn again from the main camera through a NeoForge pipeline
 *     modifier ({@link #DATA}) that swaps the vanilla entity shader for {@code core/entity_gbuffer}: each pixel stores the
 *     camera-relative position of the centre of the skin pixel it shows plus the model's true normal. Player surfaces
 *     are then shadowed by their own skin pixels, with an exact facing test, instead of from a guess off the depth image.</li>
 * <li><b>Apply.</b> After the world pass (before the hand and HUD), a full-screen pass rebuilds each pixel's world
 *     position from the main depth image, snaps it to the centre of the block-texture pixel it lies on (the
 *     {@link QuasiumConfig#playerShadows} grid, 16 or 32 per block, on axis-aligned faces), and looks it up in the
 *     shadow map. Shadowed pixels are darkened. Players shadow themselves and each other the same way.</li>
 * </ol>
 * Not yet: terrain shadows (a player standing in shade still casts a shadow; for now a player whose head cannot see
 * the sun casts none), shadows from mobs.
 */
public final class PlayerShadows {
    /** blocks across the shadow map (centred on the camera) */
    private static final float COVERAGE = 32f;          // player map: blocks across
    private static final float TERRAIN_COVERAGE = 128f; // cached terrain map: blocks across (32 px per block)
    private static final int TERRAIN_SIZE = 4096;
    private static final double TERRAIN_STEP = Math.toRadians(0.4); // terrain map redraw per sun step (the two maps crossfade between steps)
    private static final double TERRAIN_MOVE = 12.0;     // ...or after the camera moved this far (blocks)
    private static final long TERRAIN_MAX_AGE = 8_000_000_000L; // ...or at least every 8 s (non-full block edits)
    /** players farther than this from the camera cast no shadow */
    private static final double CASTER_RADIUS = 14.0;
    /** blocks in front of / behind the shadow map centre along the sun direction */
    private static final float DEPTH_RANGE = 96f;
    /** the sun camera sits this far towards the sun from the map centre (terrain culling looks from a point) */
    private static final double SUN_DISTANCE = 128.0;
    /**
     * Edge style (shader): 0 pixel, 1 smooth pixel, 2 hard, 3 soft. Hard was picked after comparing all four in game
     * (the pixel styles popped pixel by pixel in motion); the others stay in the shader for experiments.
     */
    private static final int STYLE = 2;
    /** Soft style: how far the edge blurs (blocks) */
    private static final float SOFT_RADIUS = 0.12f;
    /** how dark a full shadow is (0 = none, 1 = black) */
    private static final float STRENGTH = 0.42f;
    /** moonlight shadows at full moon (scaled by the moon phase's brightness) */
    private static final float MOON_STRENGTH = 0.5f; // nights are dark: the shadow only darkens what is already there
    /** the light casting shadows this frame is the moon (F3) */
    private static volatile boolean lightIsMoon;
    /** how much of each colour channel survives in full shadow on top of the shadow's strength: 0 = plain darkening
     *  (high sun); a little extra blue at golden hour and a hint under the moon (shade is lit by the sky) */
    private static float tintR, tintG, tintB;

    /** block shadows: the 1-bit block map around the camera */
    private static final BlockShadowMap blocks = new BlockShadowMap();
    private static boolean appliedThisFrame;

    private static FeatureRenderDispatcher dispatcher;
    private static RenderBuffers buffers;
    private static RenderPipeline pipeline;
    private static GpuSampler sampler;
    /** NeoForge pipeline modifier: entity pipelines -> the player shadow data variant (registered in QuasiumClient) */
    public static final ResourceKey<PipelineModifier> DATA = ResourceKey.create(net.neoforged.neoforge.client.registries.NeoForgeClientRegistries.Keys.RENDER_PIPELINE_MODIFIER,
            Identifier.fromNamespaceAndPath(Quasium.MODID, "player_shadow_data"));
    private static final Identifier ENTITY_VSH = Identifier.withDefaultNamespace("core/entity");
    /// Figura's GPU avatar pipelines (quasar-figura GpuAvatars): their vertex shader already outputs the data pass's
    /// position and normal, so only the fragment side is swapped
    private static final Identifier FIGURA_GPU_VSH = Identifier.fromNamespaceAndPath("figura", "core/gpu_avatar");
    private static final Identifier DATA_SHADER = Identifier.fromNamespaceAndPath(Quasium.MODID, "core/entity_gbuffer");
    private static GpuTexture dataColor, dataDepth;
    private static GpuTextureView dataColorView, dataDepthView;
    private static int dataW, dataH;
    private static boolean dataCleared;
    private static GpuTexture color, depth;
    private static GpuTextureView colorView, depthView;
    private static int mapSize;
    private static boolean failed;

    /** players that cast a shadow last frame: vanilla's round blob under them is hidden */
    private static java.util.Set<Integer> casting = java.util.Set.of();
    // player map reuse (every other frame above ~120 FPS)
    private static long lastRenderNs;
    private static boolean mapFresh;
    private static Matrix4f mapView, mapProj;
    private static Vec3 mapSunPos;
    private static int mapCasters, mapReuses;
    private static java.util.Set<Integer> mapCasting = java.util.Set.of();
    private static final java.util.Set<Integer> castingNext = new java.util.HashSet<>();

    // F3 stats, averaged over ~half a second
    private static long sumNs, frames, sumCasters;
    private static long windowStart = System.nanoTime();
    private static String line = "Player shadows: off";

    private PlayerShadows() {}

    /** whether {@code e} cast a real shadow last frame (its vanilla blob shadow is then hidden) */
    public static boolean casts(Entity e) {
        return casting.contains(e.getId());
    }

    public static String f3Line() {
        return line;
    }

    // --- where in the frame ---------------------------------------------------------------------------------------
    // Without self-shadows the shadows are applied right after the opaque terrain (Quasar Meshelium's after-opaque
    // hook), before entities, water and weather: players are then drawn over them and never shadow themselves, and
    // no player data pass is needed. With self-shadows (or without Quasar Meshelium) they are applied at the end of
    // the world pass instead, with the player data pass.
    private static CameraRenderState frameCamera;
    private static boolean doneThisFrame;
    private static java.lang.reflect.Field afterOpaqueField;
    private static boolean hookLooked;

    private static final class AfterOpaque implements Runnable {
        final Runnable previous;
        AfterOpaque(Runnable previous) { this.previous = previous; }
        @Override public void run() {
            // shadows first: portal pictures pasted afterwards must not be darkened by the main view's depth
            if (!QuasiumConfig.selfShadows && frameCamera != null && !doneThisFrame) {
                doneThisFrame = true;
                render(frameCamera, false);
            }
            if (previous != null) previous.run();
        }
    }

    /** LevelRenderer.render HEAD: remember the camera and keep our after-opaque hook installed (chained in front of
     *  whatever else uses it, e.g. Quasar Portals, which may set it after us). */
    public static void beginFrame(CameraRenderState camera) {
        frameCamera = camera;
        doneThisFrame = false;
        insetCount = 0;
        if (!hookLooked) {
            hookLooked = true;
            try {
                afterOpaqueField = Class.forName("com.deds.meshelium.quasar.QuasarPortalHook", true,
                        PlayerShadows.class.getClassLoader()).getField("afterOpaque");
            } catch (Throwable ignored) {
                afterOpaqueField = null; // no Quasar Meshelium: shadows run at the end of the world pass
            }
        }
        litBeginFrame();
        if (afterOpaqueField == null) return;
        try {
            Object current = afterOpaqueField.get(null);
            if (!(current instanceof AfterOpaque)) afterOpaqueField.set(null, new AfterOpaque((Runnable) current));
        } catch (Throwable t) {
            afterOpaqueField = null;
        }
    }

    /** 0 world, 1 players only (terrain shade on players), 2 everything (self-shadows): see player_shadow.fsh uMap2.w */
    private static float applyMode;

    // ---- lit-shadows-1: Meshelium's terrain shades itself from our maps (QuasiumConfig.litShadows) --------------------
    private static java.lang.reflect.Field litProviderField, litDrewField;
    /// lit-shadows-2: Quasar Figura's GPU avatars shade their own bodies from the terrain maps (main view)
    private static java.lang.reflect.Field figuraLitDrewField;
    private static boolean litLooked;
    /** the main view's terrain was drawn lit this frame (its pixels carry the marker alpha) */
    private static boolean litDrawnThisFrame;
    private static GpuTexture litCopy;
    private static GpuTextureView litCopyView;
    private static int litCopyW, litCopyH;
    /** the picture can't be copied (no copy usage on this target): Lit would shade the terrain twice, so it stays off */
    private static boolean litCopyFailed;

    /** Frame start (before terrain): hand Meshelium our provider once, and clear last frame's "drew lit". */
    private static void litBeginFrame() {
        if (!litLooked) {
            litLooked = true;
            try {
                Class<?> c = Class.forName("com.deds.meshelium.quasar.QuasarSunShadow", true, PlayerShadows.class.getClassLoader());
                litProviderField = c.getField("provider");
                litDrewField = c.getField("drewLit");
                java.util.function.Function<Object, Object[]> provider = PlayerShadows::litFrame;
                litProviderField.set(null, provider);
            } catch (Throwable t) {
                litProviderField = null; // older Meshelium (or none): Classic only
                litDrewField = null;
            }
            try {
                Class<?> g = Class.forName("org.figuramc.figura.quasar.GpuAvatars", true, PlayerShadows.class.getClassLoader());
                java.util.function.Function<Object, Object[]> avatars = ignored -> litFrame(frameCamera);
                g.getField("shadowProvider").set(null, avatars);
                figuraLitDrewField = g.getField("drewLit");
                try {
                    java.util.function.Function<Object, Object[]> insets = PlayerShadows::litInsets;
                    g.getField("insetProvider").set(null, insets);
                } catch (Throwable ignored) {
                    // a Quasar Figura without character maps on lit avatars: terrain shade only
                }
            } catch (Throwable t) {
                figuraLitDrewField = null; // stock Figura or an older Quasar Figura: bodies keep the Classic pass
            }
        }
        if (litDrewField != null) {
            try { litDrewField.setBoolean(null, false); } catch (Throwable ignored) {}
        }
        if (figuraLitDrewField != null) {
            try {
                litAvatarsLastFrame = figuraLitDrewField.getBoolean(null);
                figuraLitDrewField.setBoolean(null, false);
            } catch (Throwable ignored) {}
        }
    }

    /// Quasar Figura drew lit avatars last frame (so it will this frame too): their character maps are needed early
    private static boolean litAvatarsLastFrame;

    private static boolean litAvatarsExpected() {
        return QuasiumConfig.litShadows && figuraLitDrewField != null && litAvatarsLastFrame;
    }

    /** Quasar Figura asks this while drawing lit avatars: the uniforms with this frame's character maps, and the maps. */
    private static Object[] litInsets(Object ignored) {
        if (!QuasiumConfig.litShadows || insetCount <= 0 || frameCamera == null || frameCamera.pos == null
                || sampler == null || depthView == null || mapProj == null) return null;
        Minecraft mc = Minecraft.getInstance();
        RenderTarget target = mc.gameRenderer.mainRenderTarget();
        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        Matrix4f inv = new Matrix4f(frameCamera.projectionMatrix).mul(frameCamera.viewRotationMatrix).invert();
        GpuBufferSlice uniforms;
        try (MemoryStack stack = MemoryStack.stackPush()) {
            ByteBuffer ub = stack.calloc(1024);
            writeUniforms(ub, frameCamera.pos, inv, target.width, target.height, 1f);
            uniforms = encoder.transientMemory().uploadGpu(ub, 256, GpuBuffer.USAGE_UNIFORM);
        }
        Object[] out = new Object[6];
        out[0] = uniforms;
        for (int i = 0; i < INSET_MAX && i < 4; i++)
            out[1 + i] = i < insetCount && insetDepthView[i] != null ? insetDepthView[i] : depthView;
        out[5] = sampler;
        return out;
    }

    private static boolean figuraDrewLit() {
        if (!QuasiumConfig.litShadows || figuraLitDrewField == null) return false;
        try { return figuraLitDrewField.getBoolean(null); } catch (Throwable t) { return false; }
    }

    private static boolean litDrew() {
        if (litDrewField == null) return false;
        try { return litDrewField.getBoolean(null); } catch (Throwable t) { return false; }
    }

    /**
     * Meshelium asks this before drawing the main view's opaque terrain: the shadow inputs from the last shadow render
     * (maps, matrices for this camera, block maps), or null for unlit terrain this frame.
     */
    private static Object[] litFrame(Object camera) {
        if (!QuasiumConfig.litShadows || litCopyFailed || failed || !QuasiumConfig.playerShadows || !aFrameValid || !appliedThisFrame
                || sampler == null || depthView == null || mapProj == null || mapView == null || mapSunPos == null) return null;
        if (!(camera instanceof CameraRenderState main) || main.pos == null || !main.initialized) return null;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.level != aLevel) return null;
        RenderTarget target = mc.gameRenderer.mainRenderTarget();
        int w = target.width, h = target.height;
        if (w <= 0 || h <= 0) return null;
        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        Matrix4f inv = new Matrix4f(main.projectionMatrix).mul(main.viewRotationMatrix).invert();
        GpuBufferSlice uniforms;
        try (MemoryStack stack = MemoryStack.stackPush()) {
            ByteBuffer ub = stack.calloc(1024);
            writeUniforms(ub, main.pos, inv, w, h, 0f);
            uniforms = encoder.transientMemory().uploadGpu(ub, 256, GpuBuffer.USAGE_UNIFORM);
        }
        boolean blockOn = aBlockOn;
        GpuBufferSlice solid = encoder.transientMemory().uploadGpu(blocks.blockingBytes(), 256, GpuBuffer.USAGE_UNIFORM);
        GpuBufferSlice leaves = encoder.transientMemory().uploadGpu(blocks.roofBytes(), 256, GpuBuffer.USAGE_UNIFORM);
        GpuBufferSlice skyHi = encoder.transientMemory().uploadGpu(blocks.skyHiBytes(), 256, GpuBuffer.USAGE_UNIFORM);
        GpuTextureView terrainTex = blockOn && terrainValid ? tLoMap().depthView : depthView;
        GpuTextureView terrainTex2 = blockOn && terrainValid && terrainBlend > 0f ? tHiMap().depthView : terrainTex;
        GpuTextureView farTex = blockOn && farValid && farOn ? far.depthView : terrainTex;
        GpuTextureView entTex = entFarValid && entFarDepthView != null ? entFarDepthView : depthView;
        return new Object[]{uniforms, solid, leaves, skyHi, depthView, terrainTex, terrainTex2, farTex, entTex, sampler};
    }

    /** A copy of the picture (for its marker alpha), the size of the main target. False = couldn't: no skipping. */
    private static boolean copyForLitMask(GpuDevice device, CommandEncoder encoder, GpuTextureView mainColor, int w, int h) {
        try {
            GpuTexture src = mainColor.texture();
            if (litCopy == null || litCopyW != w || litCopyH != h || litCopy.getFormat() != src.getFormat()) {
                if (litCopyView != null) litCopyView.close();
                if (litCopy != null) litCopy.close();
                litCopy = device.createTexture("quasium_lit_mask_copy", GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_COPY_DST,
                        src.getFormat(), w, h, 1, 1);
                litCopyView = device.createTextureView(litCopy);
                litCopyW = w;
                litCopyH = h;
            }
            encoder.copyTextureToTexture(src, litCopy, 0, 0, 0, 0, 0, w, h);
            return true;
        } catch (Throwable t) {
            Quasium.LOGGER.warn("[Quasium] lit shadows: could not copy the picture; Lit turned off until restart", t);
            litCopyFailed = true;
            return false;
        }
    }

    /** LevelRenderer.render TAIL: the whole world is drawn, the hand and HUD are not. */
    public static void endOfWorld(CameraRenderState camera) {
        if (doneThisFrame) {
            // players-in-shade: the world got its shadows before entities; players get the terrain's shade now
            // (lit-shadows-2: not when the GPU-drawn avatars already shaded themselves this frame)
            if (!QuasiumConfig.selfShadows && (QuasiumConfig.playersInShade || QuasiumConfig.characterShadows)
                    && !figuraDrewLit())
                playersInShade(camera);
            return;
        }
        doneThisFrame = true;
        // self-shadows need the players in the depth image, so they always run here; so does the no-Meshelium case
        render(camera, QuasiumConfig.selfShadows);
    }

    private static void render(CameraRenderState main, boolean withPlayerData) {
        long t0 = System.nanoTime();
        litDrawnThisFrame = litDrew();
        castingNext.clear();
        int casters = 0;
        boolean drew = false;
        io.github.kriskreemurr.quasarmc.quasium.debug.GpuTimers.begin(io.github.kriskreemurr.quasarmc.quasium.debug.GpuTimers.SHADOWS);
        try {
            setFiguraExtraPass(true);
            appliedThisFrame = false;
            casters = renderInner(main, withPlayerData);
            drew = casters > 0;
            AvatarImpostors.update(main);
        } catch (Throwable t) {
            failed = true;
            Quasium.LOGGER.error("[Quasium] player shadows failed; turned off until restart", t);
        } finally {
            setFiguraExtraPass(false);
            io.github.kriskreemurr.quasarmc.quasium.debug.GpuTimers.end(io.github.kriskreemurr.quasarmc.quasium.debug.GpuTimers.SHADOWS);
        }
        // night, rain, Nether, under a roof: vanilla's blob comes back
        casting = drew ? java.util.Set.copyOf(castingNext) : java.util.Set.of();
        stats(appliedThisFrame ? System.nanoTime() - t0 : 0, casters);
    }

    /** @return casters drawn; 0 = nothing to draw */
    private static int renderInner(CameraRenderState main, boolean withPlayerData) {
        // shadow-map density: 2 map pixels per 1/32 block (sharp edges at 1440p+)
        int texelsPerBlock = 32;
        if (failed || !QuasiumConfig.playerShadows) return 0;
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || main == null || !main.initialized || main.pos == null) return 0;
        if (!level.dimensionType().hasSkyLight()) return 0;

        float partialTick = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        // day tick 0 = sunrise in the east (+X), 6000 = noon overhead, 12000 = sunset in the west
        double time = Math.floorMod(level.getDefaultClockTime(), 24000L) + partialTick;
        // the sun's angle moves in 0.1-degree steps (~3 a second): a sun that turns a little every frame re-rasterizes
        // the casters slightly differently each frame, and their edge pixels flicker
        double step = Math.toRadians(0.1);
        // Daylight: full-strength shadows until the sun is ~4.5 degrees up, gone at the horizon (long sunset shadows).
        // Night: the moon (opposite the sun) casts faint blue-ish shadows, scaled by its phase (full 1 ... new 0).
        // In between (twilight) nothing. The moon reuses the sun's maps: only the light direction changes.
        double sunElev = Math.sin(time / 24000.0 * Math.PI * 2.0);
        float weather = 1f - 0.8f * level.getRainLevel(partialTick);
        float strength = STRENGTH * smoothstep(0.01f, 0.08f, (float) sunElev);
        boolean moon = false;
        if (strength < 0.01f) {
            net.minecraft.world.level.MoonPhase phase = level.environmentAttributes().getValue(
                    net.minecraft.world.attribute.EnvironmentAttributes.MOON_PHASE, BlockPos.containing(main.pos));
            float bright = net.minecraft.world.level.dimension.DimensionType.MOON_BRIGHTNESS_PER_PHASE[phase.index()];
            strength = MOON_STRENGTH * bright * smoothstep(0.02f, 0.12f, (float) -sunElev);
            moon = true;
        }
        strength *= weather;
        lightIsMoon = moon;
        if (strength < 0.01f) return 0;
        if (moon) {
            tintR = 0f; tintG = 0.02f; tintB = 0.06f;
            time = (time + 12000.0) % 24000.0; // the moon is where the sun is half a day later
        } else {
            float golden = 1f - smoothstep(0.08f, 0.35f, (float) sunElev);
            tintR = 0f; tintG = 0.05f * golden; tintB = 0.2f * golden;
        }
        double angle = Math.floor(time / 24000.0 * Math.PI * 2.0 / step) * step;
        double sunX = Math.cos(angle), sunY = Math.sin(angle);
        aSunX = sunX; aSunY = sunY; // (the character maps are drawn before the apply below)

        RenderTarget mainTarget = mc.gameRenderer.mainRenderTarget();
        GpuTextureView mainColor = mainTarget.getColorTextureView(), mainDepth = mainTarget.getDepthTextureView();
        int w = mainTarget.width, h = mainTarget.height;
        if (mainColor == null || mainDepth == null || w <= 0 || h <= 0) return 0;

        // --- the sun's camera -------------------------------------------------------------------------------------
        // looking from the sun towards the ground; the sun moves in the X/Y plane, so +Z is never parallel
        Matrix4f view = new Matrix4f().lookAlong((float) -sunX, (float) -sunY, 0f, 0f, 0f, 1f);
        Vector4f right = view.getRow(0, new Vector4f());
        Vector4f up = view.getRow(1, new Vector4f());
        Vector4f back = view.getRow(2, new Vector4f());
        int size = Math.round(COVERAGE * texelsPerBlock * 2); // shadow-map pixels at twice the receiver grid
        double texel = COVERAGE / size;
        Vec3 cam = main.pos;
        // centre on the camera, snapped to whole shadow-map pixels in the sun's view, so walking does not make the
        // shadow edges crawl
        double cr = Math.floor(dot(cam, right) / texel) * texel;
        double cu = Math.floor(dot(cam, up) / texel) * texel;
        double cb = dot(cam, back);
        Vec3 center = new Vec3(
                right.x * cr + up.x * cu + back.x * cb,
                right.y * cr + up.y * cu + back.y * cb,
                right.z * cr + up.z * cu + back.z * cb);
        float half = COVERAGE * 0.5f;
        // reverse-Z orthographic: nearest to the sun = 1, farthest = 0 (near/far swapped on purpose)
        Matrix4f proj = new Matrix4f().setOrtho(-half, half, -half, half,
                (float) SUN_DISTANCE + DEPTH_RANGE, (float) SUN_DISTANCE - DEPTH_RANGE, true);
        // the camera itself sits far towards the sun: Meshelium culls terrain faces by the camera's position, and a
        // camera at the map centre would drop sun-facing faces of terrain on the far side (light leaks)
        Vec3 sunPos = center.add(sunX * SUN_DISTANCE, sunY * SUN_DISTANCE, 0.0);

        CameraRenderState sunCam = new CameraRenderState();
        sunCam.pos = sunPos;
        sunCam.blockPos = BlockPos.containing(sunPos);
        sunCam.initialized = true;
        sunCam.xRot = main.xRot;
        sunCam.yRot = main.yRot;
        sunCam.orientation = main.orientation;
        sunCam.fogType = main.fogType;
        sunCam.fogData = main.fogData;
        sunCam.depthFar = main.depthFar;
        sunCam.hudFov = main.hudFov;
        sunCam.isFirstPerson = false;
        sunCam.viewRotationMatrix = view;
        sunCam.projectionMatrix = proj;
        Frustum frustum = new Frustum(view, proj);
        frustum.prepare(sunPos.x, sunPos.y, sunPos.z);
        sunCam.cullFrustum = frustum;

        // --- casters ----------------------------------------------------------------------------------------------
        if (dispatcher == null) {
            buffers = new RenderBuffers(1);
            dispatcher = new FeatureRenderDispatcher(buffers, mc.getModelManager(), mc.getAtlasManager(),
                    mc.font, mc.gameRenderer.gameRenderState());
        }
        EntityRenderDispatcher erd = mc.getEntityRenderDispatcher();
        SubmitNodeStorage storage = new SubmitNodeStorage();
        PoseStack pose = new PoseStack();
        double r2 = CASTER_RADIUS * CASTER_RADIUS;
        int casters = 0;
        boolean blockOn = QuasiumConfig.blockShadows;
        if (blockOn) blocks.update(level, cam);
        // Above ~120 FPS the player map (and the avatars it re-extracts, e.g. Figura models) is redrawn every other
        // frame; the frame in between reuses it with the sun camera it was drawn with, so it stays world-anchored.
        long nowNs = System.nanoTime();
        boolean fast = lastRenderNs != 0L && nowNs - lastRenderNs < 8_333_333L;
        lastRenderNs = nowNs;
        boolean reuse = fast && mapFresh && !withPlayerData && mapView != null && mapSize == size;
        GpuDevice device = RenderSystem.getDevice();
        CommandEncoder encoder = device.createCommandEncoder();
        if (reuse) {
            castingNext.addAll(mapCasting);
            casters = mapCasters;
            mapFresh = false;
            mapReuses++;
            if (casters == 0 && !blockOn && !QuasiumConfig.entityShadows) return 0;
        } else {
            mapFresh = false;
            boolean others = QuasiumConfig.entityShadows;
            Iterable<? extends Entity> candidates = others ? level.entitiesForRendering() : level.players();
            casterFrame++;
            for (Entity p : candidates) {
                boolean player = p instanceof net.minecraft.world.entity.player.Player;
                if (!player && !castsEntityShadow(p)) continue;
                if (p.isRemoved() || p.isSpectator() || p.isInvisible() || fakeCamera(p)) continue;
                // big casters (trains, contraptions) by their nearest point, not their centre
                if ((player ? p.distanceToSqr(cam) : p.getBoundingBox().distanceToSqr(cam)) > r2) continue;
                // without block shadows a player in shade would cast onto shaded ground; with them, the shadows merge
                if (!blockOn && !seesSun(level, p.getEyePosition(partialTick), sunX, sunY)) continue;
                // town-1: hidden from the camera (EntityCulling) AND under a roof = its shadow falls where you can't see
                // it either; skip the build. Hidden but in the sun (behind a hill) still casts: that shadow may show.
                if (blockOn && p != mc.getCameraEntity()
                        && io.github.kriskreemurr.quasarmc.quasium.client.EntityCullingBridge.hidden(p)
                        && !seesSun(level, p.getEyePosition(partialTick), sunX, sunY)) continue;
                // impostor-shadows-1: a player shown as a card casts its card's silhouette, not a full avatar build
                if (player && AvatarImpostors.submitShadowCard(p, partialTick, sunPos, sunX, sunY, pose, storage)) {
                    castingNext.add(p.getId());
                    casters++;
                    continue;
                }
                EntityRenderState state = player ? extract(mc, erd, p, partialTick) : tickState(erd, p, partialTick, level);
                if (state == null) continue;
                stripForShadowMap(state);
                // move the caster (in the shadow map only) to the nearest receiver pixel on the ground grid: the shadow then
                // slides as one rigid shape in whole pixels instead of re-rasterizing at a fresh sub-pixel offset every
                // frame, which made its outline "boil" while moving. At most half a pixel (1/64 block at 32x).
                // (pixel styles only; the hard style in use follows the player smoothly)
                boolean grid = STYLE <= 1;
                double gx = grid ? Math.round(state.x * texelsPerBlock) / (double) texelsPerBlock : state.x;
                double gz = grid ? Math.round(state.z * texelsPerBlock) / (double) texelsPerBlock : state.z;
                erd.submit(state, sunCam, gx - sunPos.x, state.y - sunPos.y, gz - sunPos.z, pose, storage);
                castingNext.add(p.getId());
                casters++;
            }
            if (casters == 0 && !blockOn && !QuasiumConfig.entityShadows) return 0;

            // --- draw the shadow map ----------------------------------------------------------------------------------
            ensureTarget(device, size);
            encoder.clearColorAndDepthTextures(color, new Vector4f(0f, 0f, 0f, 0f), depth, 0.0);
            if (casters > 0) {
            GpuBufferSlice projSlice;
            try (MemoryStack stack = MemoryStack.stackPush()) {
                ByteBuffer pb = stack.calloc(64);
                proj.get(pb);
                projSlice = encoder.transientMemory().uploadGpu(pb, 256, GpuBuffer.USAGE_UNIFORM);
            }
            RenderSystem.backupProjectionMatrix();
            Matrix4fStack modelView = RenderSystem.getModelViewStack();
            modelView.pushMatrix();
            try {
                RenderSystem.setProjectionMatrix(projSlice, com.mojang.blaze3d.ProjectionType.ORTHOGRAPHIC);
                modelView.set(view);
                if (casters > 0) {
                FeatureRenderDispatcher.PreparedFrame frame = dispatcher.prepareFrame(storage);
                try (RenderPass pass = encoder.createRenderPass(() -> "Quasium player shadow map", io.github.kriskreemurr.quasarmc.core.render.PassLayouts.of(colorView, depthView), colorView,
                        Optional.empty(), depthView, OptionalDouble.empty())) {
                    RenderSystem.bindDefaultUniforms(pass);
                    frame.executeSolid(pass);
                    // player skins (and many Figura parts) use the translucent entity pipeline; its alpha cut-out still
                    // drops fully transparent pixels
                    frame.executeTranslucent(pass);
                } finally {
                    frame.close();
                }
                }
            } finally {
                modelView.popMatrix();
                RenderSystem.restoreProjectionMatrix();
            }
            } // casters > 0
        mapView = view;
        mapProj = proj;
        mapSunPos = sunPos;
        mapCasters = casters;
        mapCasting = java.util.Set.copyOf(castingNext);
        mapFresh = true;
        }

        // --- far entity map: mobs, vehicles and trains past the player map's reach ---------------------------------
        updateEntityFar(mc, erd, level, main, cam, partialTick, sunX, sunY, view, device, encoder);
        castingNext.addAll(entFarCasting);

        // --- cached terrain map ------------------------------------------------------------------------------------
        nearDrewThisFrame = false;
        if (blockOn) {
            updateTerrain(main, level, cam, time, device, encoder);
            updateFar(main, level, cam, time, device, encoder);
        } else {
            farValid = false;
        }

        // --- player data (skin-pixel positions and true normals) from the main camera -----------------------------
        try {
            if (withPlayerData) {
                setFiguraMainPose(true);
                try {
                    drawPlayerData(mc, erd, level, main, cam, partialTick, w, h, device, encoder);
                    drawInsets(mc, erd, level, main, cam, partialTick, device, encoder);
                } finally {
                    setFiguraMainPose(false);
                    setFiguraExtraPass(true); // the rest of render() runs as the shadow pass
                }
                dataCleared = false;
            } else {
                // lit-shadows-2c: GPU-drawn avatars shade their own bodies, and need the character maps (players'
                // shadows on bodies, their own included) before they are drawn: from the main view's own build, now
                if (litAvatarsExpected()) {
                    setFiguraMainPose(true);
                    try {
                        drawInsets(mc, erd, level, main, cam, partialTick, device, encoder);
                    } finally {
                        setFiguraMainPose(false);
                        setFiguraExtraPass(true);
                    }
                }
                // the apply pass still binds the data images: keep them empty (cleared once, not every frame)
                ensureData(device, w, h);
                if (!dataCleared) {
                    encoder.clearColorAndDepthTextures(dataColor, new Vector4f(0f, 0f, 0f, 0f), dataDepth, 0.0);
                    dataCleared = true;
                }
            }
        } finally {
            buffers.endFrame();
        }

        // --- apply to the screen ----------------------------------------------------------------------------------
        aStrength = strength; aSunX = sunX; aSunY = sunY; aSize = size; aTexel = texel;
        aTexelsPerBlock = texelsPerBlock; aBlockOn = blockOn; aLevel = level; aFrameValid = true;
        Matrix4f invViewProj = new Matrix4f(main.projectionMatrix).mul(main.viewRotationMatrix).invert();
        applyMode = withPlayerData ? 2f : 0f;
        try {
            apply(device, encoder, cam, invViewProj, mainColor, mainDepth, w, h, dataColorView, dataDepthView);
        } finally {
            applyMode = 0f;
        }
        appliedThisFrame = true;
        return casters;
    }

    /**
     * Quasium players-in-shade-1: trees, roofs and cliffs darken players standing in their shade. The world's shadow
     * pass runs before entities (so players never shadow themselves); this second, small pass draws the players'
     * skin-pixel data and shades only those pixels, from the terrain maps (never the player map).
     */
    private static void playersInShade(CameraRenderState main) {
        if (failed || !appliedThisFrame || main == null || main.pos == null) return;
        if (!aBlockOn && !QuasiumConfig.characterShadows) return;
        io.github.kriskreemurr.quasarmc.quasium.debug.GpuTimers.begin(io.github.kriskreemurr.quasarmc.quasium.debug.GpuTimers.BODY_SHADE);
        try {
            playersInShadeImpl(main);
        } finally {
            io.github.kriskreemurr.quasarmc.quasium.debug.GpuTimers.end(io.github.kriskreemurr.quasarmc.quasium.debug.GpuTimers.BODY_SHADE);
        }
    }

    private static void playersInShadeImpl(CameraRenderState main) {
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null || mc.level != aLevel) return;
            RenderTarget mainTarget = mc.gameRenderer.mainRenderTarget();
            GpuTextureView mainColor = mainTarget.getColorTextureView(), mainDepth = mainTarget.getDepthTextureView();
            int w = mainTarget.width, h = mainTarget.height;
            if (mainColor == null || mainDepth == null || w <= 0 || h <= 0) return;
            GpuDevice device = RenderSystem.getDevice();
            CommandEncoder encoder = device.createCommandEncoder();
            float partialTick = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
            // Figura: the main view's own build (the pose on screen; its shadow-pass build runs at the shadow rate and
            // lagged the body, which made the shade flicker), and no script events (jiggle physics step once a frame)
            setFiguraMainPose(true);
            try {
                // (the world pass ignores the player data, so it needn't be cleared again for it)
                drawPlayerData(mc, mc.getEntityRenderDispatcher(), mc.level, main, main.pos, partialTick, w, h, device, encoder);
                drawInsets(mc, mc.getEntityRenderDispatcher(), mc.level, main, main.pos, partialTick, device, encoder);
            } finally {
                setFiguraMainPose(false);
                buffers.endFrame();
            }
            Matrix4f inv = new Matrix4f(main.projectionMatrix).mul(main.viewRotationMatrix).invert();
            applyMode = 1f;
            try {
                apply(device, encoder, main.pos, inv, mainColor, mainDepth, w, h, dataColorView, dataDepthView);
            } finally {
                applyMode = 0f;
            }
        } catch (Throwable t) {
            failed = true;
            Quasium.LOGGER.error("[Quasium] players-in-shade pass failed; shadows turned off until restart", t);
        }
    }

    // values of this frame's shadow render, for applying it to other views of the same world (portals, mirrors)
    private static float aStrength;
    private static double aSunX, aSunY, aTexel;
    private static int aSize, aTexelsPerBlock;
    private static boolean aBlockOn, aFrameValid;
    private static ClientLevel aLevel;
    private static GpuTexture emptyColor, emptyDepth;
    private static GpuTextureView emptyColorView, emptyDepthView;
    private static int emptyW, emptyH;

    /** Applies this frame's shadows to the image {@code mainColor} whose depth is {@code mainDepth}, seen from a camera
     *  at {@code cam} with {@code invViewProj} (camera-relative world from clip space). */
    /** The ShadowUniforms block (layout: player_shadow.fsh, and Meshelium's lit terrain.frag) for camera {@code cam}. */
    private static void writeUniforms(ByteBuffer ub, Vec3 cam, Matrix4f invViewProj, int w, int h, float mode) {
        float strength = aStrength;
        double sunX = aSunX, sunY = aSunY, texel = aTexel;
        int size = aSize, texelsPerBlock = aTexelsPerBlock;
        boolean blockOn = aBlockOn;
        // camera-relative world position -> shadow-map clip space
        Matrix4f shadowViewProj = new Matrix4f(mapProj).mul(mapView)
                .translate((float) (cam.x - mapSunPos.x), (float) (cam.y - mapSunPos.y), (float) (cam.z - mapSunPos.z));
        float fx = (float) (cam.x - Math.floor(cam.x));
        float fy = (float) (cam.y - Math.floor(cam.y));
        float fz = (float) (cam.z - Math.floor(cam.z));
        float depthBias = 0.04f / (2f * DEPTH_RANGE); // ~0.04 blocks along the sun direction
        float normalOffset = (float) (1.5 * texel);   // 1.5 shadow-map pixels off the surface
        float applyMode = mode;
        invViewProj.get(0, ub);
        shadowViewProj.get(64, ub);
        ub.putFloat(128, fx).putFloat(132, fy).putFloat(136, fz).putFloat(140, texelsPerBlock);
        float softRadius = SOFT_RADIUS / COVERAGE; // in shadow-map uv (the map spans COVERAGE blocks)
        ub.putFloat(144, strength).putFloat(148, depthBias).putFloat(152, normalOffset).putFloat(156, softRadius);
        ub.putFloat(160, w).putFloat(164, h).putFloat(168, STYLE).putFloat(172, 1f / size);
        ub.putFloat(176, (float) sunX).putFloat(180, (float) sunY).putFloat(184, 0f).putFloat(188, 0f);
        // block map: camera block corner relative to the map origin; w = block shadows on
        ub.putFloat(192, (float) (Math.floor(cam.x) - blocks.originX()))
                .putFloat(196, (float) (Math.floor(cam.y) - blocks.originY()))
                .putFloat(200, (float) (Math.floor(cam.z) - blocks.originZ()))
                .putFloat(204, blockOn ? 1f : 0f);
        // y = where the near terrain map fades out, z = where the shadow distance ends (blocks)
        float reach = QuasiumConfig.shadowDistance * 16f;
        ub.putFloat(208, blocks.maxY()).putFloat(212, Math.min(52f, reach)).putFloat(216, reach)
                .putFloat(220, applyMode);
        boolean farUse = blockOn && farValid && farOn;
        if (farUse) {
            new Matrix4f(far.proj).mul(far.view).translate((float) (cam.x - far.sunPos.x),
                    (float) (cam.y - far.sunPos.y), (float) (cam.z - far.sunPos.z)).get(368, ub);
        }
        ub.putFloat(432, 1f / FAR_SIZE).putFloat(436, farUse ? 1f : 0f)
                .putFloat(440, farUse ? 1.5f * far.coverage / FAR_SIZE : 0f)
                .putFloat(444, farUse ? 0.15f / (2f * far.depthRange) : 0f);
        ub.putFloat(448, tintR).putFloat(452, tintG).putFloat(456, tintB).putFloat(460, 0f);
        // character maps (only for the body pass; the world pass and portal views use none)
        int insets = applyMode > 0.5f ? insetCount : 0;
        for (int i = 0; i < insets; i++) {
            Vec3 o = insetSun[i];
            new Matrix4f(insetProj).mul(insetView).translate((float) (cam.x - o.x), (float) (cam.y - o.y),
                    (float) (cam.z - o.z)).get(464 + 64 * i, ub);
        }
        ub.putFloat(720, insets).putFloat(724, 1f / insetBuiltSize).putFloat(728, 1f / (INSET_NEAR + INSET_FAR))
                .putFloat(732, 1.5f * INSET_SPAN / 512f); // push-off kept at 512's: bigger maps add sharpness, not self-shadowing
        ub.putFloat(736, QuasiumConfig.playersInShade ? 1f : 0f);
        ub.putFloat(744, QuasiumConfig.shadowDebug ? 1f : 0f); // uBody.z: Lit avatar shadow debug view
        // uBody.w: 1 = skip a body's own character map (self-shadow-toggle-1); bodies at 832 (vec4 x4), radii at 896
        ub.putFloat(748, QuasiumConfig.characterSelfShadows ? 0f : 1f);
        for (int i = 0; i < insets; i++) {
            Vec3 m = insetMid[i];
            if (m == null) continue;
            ub.putFloat(832 + 16 * i, (float) (m.x - cam.x)).putFloat(836 + 16 * i, (float) (m.y - cam.y))
                    .putFloat(840 + 16 * i, (float) (m.z - cam.z)).putFloat(844 + 16 * i, insetHalfH[i]);
            ub.putFloat(896 + 4 * i, insetRad[i]);
        }
        // quasar-fp-1: uFirstPerson (912): skip your avatar's head around the camera when our first person draws you
        if (io.github.kriskreemurr.quasarmc.quasium.firstperson.QuasarFirstPerson.active()) {
            float s = io.github.kriskreemurr.quasarmc.quasium.firstperson.QuasarFirstPerson.scale();
            // quasar-fp-2d: only the space above the eye (radius 0.30, 0.05 below): looking down moves the eye over the chest,
            // and the old 0.22-below cylinder cut a hole in the top of the chest. Avatar scripts hide the rest of the head.
            ub.putFloat(912, 1f).putFloat(916, 0.30f * s).putFloat(920, 0.05f * s).putFloat(924, 0.70f * s);
        }
        boolean entUse = entFarValid && entFarView != null && QuasiumConfig.entityShadows;
        if (entUse) {
            new Matrix4f(entFarProj).mul(entFarView).translate((float) (cam.x - entFarSun.x),
                    (float) (cam.y - entFarSun.y), (float) (cam.z - entFarSun.z)).get(752, ub);
        }
        ub.putFloat(816, 1f / ENT_FAR_SIZE).putFloat(820, entUse ? 1f : 0f)
                .putFloat(824, 1.5f * ENT_FAR_SPAN / ENT_FAR_SIZE).putFloat(828, 0.06f / (2f * DEPTH_RANGE));
        // cached terrain map: camera-relative world -> its clip space; x = 1 / size, y = valid
        boolean terrainOn = blockOn && terrainValid;
        float blend = terrainOn ? terrainBlend : 0f;
        if (terrainOn) {
            TerrainMap lo = tLoMap(), hi = tHiMap();
            new Matrix4f(lo.proj).mul(lo.view).translate((float) (cam.x - lo.sunPos.x),
                    (float) (cam.y - lo.sunPos.y), (float) (cam.z - lo.sunPos.z)).get(224, ub);
            if (blend > 0f) {
                new Matrix4f(hi.proj).mul(hi.view).translate((float) (cam.x - hi.sunPos.x),
                        (float) (cam.y - hi.sunPos.y), (float) (cam.z - hi.sunPos.z)).get(304, ub);
            }
        }
        // w = how far the sun is from the lo step towards the hi step (0 = lo map only)
        ub.putFloat(288, 1f / TERRAIN_SIZE).putFloat(292, terrainOn ? 1f : 0f)
                .putFloat(296, (float) (1.5 * TERRAIN_COVERAGE / TERRAIN_SIZE)) // terrain normal offset
                .putFloat(300, blend);
    }

    private static void apply(GpuDevice device, CommandEncoder encoder, Vec3 cam, Matrix4f invViewProj,
                              GpuTextureView mainColor, GpuTextureView mainDepth, int w, int h,
                              GpuTextureView dataC, GpuTextureView dataD) {
        boolean blockOn = aBlockOn;
        ensurePipeline(device);
        // lit-shadows-1: the main view's terrain already shaded itself (Meshelium, lit pipeline): its pixels carry
        // the marker alpha; a copy of the picture lets this pass skip them (and write their alpha back to 1)
        boolean skipLit = applyMode != 1f && litDrawnThisFrame && copyForLitMask(device, encoder, mainColor, w, h);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            ByteBuffer vb = stack.malloc(6 * 3 * 4);
            float[][] quad = {{-1, -1}, {1, -1}, {1, 1}, {-1, -1}, {1, 1}, {-1, 1}};
            for (float[] v : quad) vb.putFloat(v[0]).putFloat(v[1]).putFloat(0f);
            vb.flip();
            ByteBuffer ub = stack.calloc(1024);
            writeUniforms(ub, cam, invViewProj, w, h, applyMode);
            ub.putFloat(740, skipLit ? 1f : 0f);
            GpuBufferSlice blockSolid = encoder.transientMemory().uploadGpu(blocks.blockingBytes(), 256, GpuBuffer.USAGE_UNIFORM);
            GpuBufferSlice blockLeaves = encoder.transientMemory().uploadGpu(blocks.roofBytes(), 256, GpuBuffer.USAGE_UNIFORM);
            GpuBufferSlice blockSkyHi = encoder.transientMemory().uploadGpu(blocks.skyHiBytes(), 256, GpuBuffer.USAGE_UNIFORM);
            GpuBufferSlice vertices = encoder.transientMemory().uploadGpu(vb, 16, GpuBuffer.USAGE_VERTEX);
            GpuBufferSlice uniforms = encoder.transientMemory().uploadGpu(ub, 256, GpuBuffer.USAGE_UNIFORM);
            // (the terrain sampler needs an image even when block shadows are off: the player map stands in)
            GpuTextureView terrainTex = blockOn && terrainValid ? tLoMap().depthView : depthView;
            GpuTextureView terrainTex2 = blockOn && terrainValid && terrainBlend > 0f ? tHiMap().depthView : terrainTex;
            GpuTextureView farTex = blockOn && farValid && farOn ? far.depthView : terrainTex;
            // colour only: the main depth image is read as a texture, so it must not be attached
            try (RenderPass pass = encoder.createRenderPass(() -> "Quasium player shadows", io.github.kriskreemurr.quasarmc.core.render.PassLayouts.of(mainColor), mainColor, Optional.empty())) {
                pass.setPipeline(RenderSystem.getCompiledPipeline(pipeline, pass.activeSubpass()));
                pass.setUniform("MainDepth", mainDepth, sampler);
                pass.setUniform("ShadowDepth", depthView, sampler);
                pass.setUniform("TerrainDepth", terrainTex, sampler);
                pass.setUniform("TerrainDepth2", terrainTex2, sampler);
                pass.setUniform("FarDepth", farTex, sampler);
                pass.setUniform("PlayerData", dataC, sampler);
                pass.setUniform("PlayerDepth", dataD, sampler);
                pass.setUniform("BlockSolid", blockSolid);
                pass.setUniform("BlockLeaves", blockLeaves);
                pass.setUniform("BlockSkyHi", blockSkyHi);
                pass.setUniform("ShadowUniforms", uniforms);
                pass.setUniform("EntityFar", entFarValid && entFarDepthView != null ? entFarDepthView : depthView, sampler);
                for (int i = 0; i < INSET_MAX; i++) {
                    pass.setUniform("Inset" + i, i < insetCount && insetDepthView[i] != null ? insetDepthView[i] : depthView, sampler);
                }
                pass.setUniform("MainColorCopy", skipLit ? litCopyView : dataC, sampler);
                pass.setVertexBuffer(0, vertices);
                pass.draw(6, 1, 0, 0);
            }
        }
    }

    /**
     * Quasar Portals (reflection): this frame's sun and moon shadows on a portal or mirror view of the world you stand
     * in, with the shadow maps already drawn around you this frame (one full-screen pass at the view's size; nothing is
     * redrawn). Views of another world get none: its maps would have to be drawn too. Players in the view shadow the
     * ground, but don't shadow themselves (no player data pass for views).
     *
     * @return whether shadows were applied
     */
    public static boolean applyToView(CameraRenderState view, GpuTextureView color, GpuTextureView depth, int w, int h) {
        if (failed || !QuasiumConfig.playerShadows || !aFrameValid || !appliedThisFrame || view == null || view.pos == null
                || color == null || depth == null || w <= 0 || h <= 0) return false;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.level != aLevel || mapView == null) return false;
        try {
            GpuDevice device = RenderSystem.getDevice();
            CommandEncoder encoder = device.createCommandEncoder();
            if (emptyColor == null || emptyW < w || emptyH < h) {
                if (emptyColorView != null) emptyColorView.close();
                if (emptyDepthView != null) emptyDepthView.close();
                if (emptyColor != null) emptyColor.close();
                if (emptyDepth != null) emptyDepth.close();
                int usage = GpuTexture.USAGE_RENDER_ATTACHMENT | GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_COPY_DST;
                emptyW = Math.max(w, emptyW);
                emptyH = Math.max(h, emptyH);
                emptyColor = device.createTexture("quasium_view_shadow_no_data", usage, GpuFormat.RGBA32_FLOAT, emptyW, emptyH, 1, 1);
                emptyDepth = device.createTexture("quasium_view_shadow_no_data_depth", usage, GpuFormat.D32_FLOAT, emptyW, emptyH, 1, 1);
                emptyColorView = device.createTextureView(emptyColor);
                emptyDepthView = device.createTextureView(emptyDepth);
                encoder.clearColorAndDepthTextures(emptyColor, new Vector4f(0f, 0f, 0f, 0f), emptyDepth, 0.0);
            }
            Matrix4f inv = new Matrix4f(view.projectionMatrix).mul(view.viewRotationMatrix).invert();
            apply(device, encoder, view.pos, inv, color, depth, w, h, emptyColorView, emptyDepthView);
            return true;
        } catch (Throwable t) {
            failed = true;
            Quasium.LOGGER.error("[Quasium] shadows on portal views failed; shadows turned off until restart", t);
            return false;
        }
    }

    // --- far entity shadow map (entity-shadows-far-1) -----------------------------------------------------------------
    // The player map (32 blocks across, casters within 14 blocks) is sharp but small: mob and train shadows vanished
    // under a chunk away. Entities from there out to 64 blocks go into a second, coarser map (128 blocks across,
    // 8 pixels per block), redrawn once per game tick (20/s, the rate their poses change anyway), snapped to its own
    // pixels so it doesn't shimmer. Disjoint casters: nothing is drawn in both maps.
    private static final int ENT_FAR_SIZE = 1024;
    private static final float ENT_FAR_SPAN = 128f;
    private static final double ENT_FAR_RADIUS = 64.0;
    private static final int ENT_FAR_MAX = 96;
    private static GpuTexture entFarColor, entFarDepth;
    private static GpuTextureView entFarColorView, entFarDepthView;
    private static Matrix4f entFarView, entFarProj;
    private static Vec3 entFarSun;
    private static boolean entFarValid;
    private static long entFarTick = Long.MIN_VALUE, entFarNs;
    private static double entFarAngle = Double.NaN;
    private static int entFarCasters;
    private static java.util.Set<Integer> entFarCasting = java.util.Set.of();
    private static long entFarDraws;

    private static void updateEntityFar(Minecraft mc, EntityRenderDispatcher erd, ClientLevel level, CameraRenderState main,
                                        Vec3 cam, float partialTick, double sunX, double sunY, Matrix4f view,
                                        GpuDevice device, CommandEncoder encoder) {
        if (!QuasiumConfig.entityShadows) {
            entFarValid = false;
            entFarCasting = java.util.Set.of();
            entFarCasters = 0;
            return;
        }
        long tick = level.getGameTime();
        long now = System.nanoTime();
        double ang = Math.atan2(sunY, sunX);
        // once per game tick (or every 50 ms in a world that doesn't tick), and when the sun steps
        if (entFarValid && tick == entFarTick && ang == entFarAngle && now - entFarNs < 50_000_000L) return;
        entFarTick = tick;
        entFarNs = now;
        entFarAngle = ang;

        Vector4f right = view.getRow(0, new Vector4f());
        Vector4f up = view.getRow(1, new Vector4f());
        Vector4f back = view.getRow(2, new Vector4f());
        double texel = ENT_FAR_SPAN / ENT_FAR_SIZE;
        double cr = Math.floor(dot(cam, right) / texel) * texel;
        double cu = Math.floor(dot(cam, up) / texel) * texel;
        double cb = dot(cam, back);
        Vec3 center = new Vec3(right.x * cr + up.x * cu + back.x * cb, right.y * cr + up.y * cu + back.y * cb,
                right.z * cr + up.z * cu + back.z * cb);
        float half = ENT_FAR_SPAN * 0.5f;
        Matrix4f proj = new Matrix4f().setOrtho(-half, half, -half, half,
                (float) SUN_DISTANCE + DEPTH_RANGE, (float) SUN_DISTANCE - DEPTH_RANGE, true);
        Vec3 sunPos = center.add(sunX * SUN_DISTANCE, sunY * SUN_DISTANCE, 0.0);
        CameraRenderState sunCam = sunCamera(main, sunPos, view, proj);

        double nearR2 = CASTER_RADIUS * CASTER_RADIUS, farR2 = ENT_FAR_RADIUS * ENT_FAR_RADIUS;
        List<Entity> list = new java.util.ArrayList<>();
        for (Entity e : level.entitiesForRendering()) {
            if (e instanceof net.minecraft.world.entity.player.Player) continue;
            if (!castsEntityShadow(e) || e.isRemoved() || e.isSpectator() || e.isInvisible()) continue;
            double d2 = e.getBoundingBox().distanceToSqr(cam);
            if (d2 <= nearR2 || d2 > farR2) continue; // near ones are in the sharp player map
            list.add(e);
        }
        if (list.size() > ENT_FAR_MAX) {
            list.sort(java.util.Comparator.comparingDouble(e -> e.getBoundingBox().distanceToSqr(cam)));
            list = list.subList(0, ENT_FAR_MAX);
        }
        SubmitNodeStorage storage = new SubmitNodeStorage();
        PoseStack pose = new PoseStack();
        java.util.Set<Integer> castingFar = new java.util.HashSet<>();
        for (Entity e : list) {
            EntityRenderState state = tickState(erd, e, partialTick, level);
            if (state == null) continue;
            stripForShadowMap(state);
            erd.submit(state, sunCam, state.x - sunPos.x, state.y - sunPos.y, state.z - sunPos.z, pose, storage);
            castingFar.add(e.getId());
        }
        entFarCasting = java.util.Set.copyOf(castingFar);
        entFarCasters = castingFar.size();
        if (entFarCasters == 0) {
            entFarValid = false;
            return;
        }
        int usage = GpuTexture.USAGE_RENDER_ATTACHMENT | GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_COPY_DST;
        if (entFarColor == null) {
            entFarColor = device.createTexture("quasium_entity_far_shadow_color", usage, GpuFormat.RGBA8_UNORM,
                    ENT_FAR_SIZE, ENT_FAR_SIZE, 1, 1);
            entFarDepth = device.createTexture("quasium_entity_far_shadow_depth", usage, GpuFormat.D32_FLOAT,
                    ENT_FAR_SIZE, ENT_FAR_SIZE, 1, 1);
            entFarColorView = device.createTextureView(entFarColor);
            entFarDepthView = device.createTextureView(entFarDepth);
        }
        encoder.clearColorAndDepthTextures(entFarColor, new Vector4f(0f, 0f, 0f, 0f), entFarDepth, 0.0);
        GpuBufferSlice projSlice;
        try (MemoryStack stack = MemoryStack.stackPush()) {
            ByteBuffer pb = stack.calloc(64);
            proj.get(pb);
            projSlice = encoder.transientMemory().uploadGpu(pb, 256, GpuBuffer.USAGE_UNIFORM);
        }
        RenderSystem.backupProjectionMatrix();
        Matrix4fStack modelView = RenderSystem.getModelViewStack();
        modelView.pushMatrix();
        try {
            RenderSystem.setProjectionMatrix(projSlice, com.mojang.blaze3d.ProjectionType.ORTHOGRAPHIC);
            modelView.set(view);
            FeatureRenderDispatcher.PreparedFrame frame = dispatcher.prepareFrame(storage);
            try (RenderPass pass = encoder.createRenderPass(() -> "Quasium far entity shadow map", io.github.kriskreemurr.quasarmc.core.render.PassLayouts.of(entFarColorView, entFarDepthView), entFarColorView,
                    Optional.empty(), entFarDepthView, OptionalDouble.empty())) {
                RenderSystem.bindDefaultUniforms(pass);
                frame.executeSolid(pass);
                frame.executeTranslucent(pass);
            } finally {
                frame.close();
            }
        } finally {
            modelView.popMatrix();
            RenderSystem.restoreProjectionMatrix();
        }
        entFarView = view;
        entFarProj = proj;
        entFarSun = sunPos;
        entFarValid = true;
        entFarDraws++;
    }

    // --- character shadow maps (character-shadows-1) ------------------------------------------------------------------
    // How games shade characters ("inset" / per-object shadow maps): each nearby player gets a small, sharp shadow map
    // that FOLLOWS that player instead of the world grid. The body then reads the same map pixels while walking, so its
    // shadow on itself no longer crawls as the body slides across a world-fixed grid (that crawl is why self-shadows
    // were switched off). The map is a view from the sun, so it holds the player's whole shadow volume: a body any
    // distance down that shadow (another player standing in it) is shaded by it too. Only body pixels read these maps;
    // shadows on the ground stay on the world-snapped player map.
    private static final int INSET_MAX = 4;
    /** the size the character maps were made at (QuasiumConfig.characterShadowSize; remade when it changes) */
    private static int insetBuiltSize = 1024;
    private static final float INSET_SPAN = 4.5f;   // blocks across (a tall Figura avatar and its arms)
    private static final float INSET_NEAR = 4f;     // blocks of caster towards the sun from the player's middle
    private static final float INSET_FAR = 64f;     // how far behind the player its shadow can still land on a body
    /** inset-reuse-1: redraw a character map at most this often (the avatar update rate, 120/s) */
    private static final long INSET_REDRAW_NS = 8_333_333L;
    /**
     * freecam-1: camera stand-ins that aren't real entities — Freecam's flying camera is a client-only fake player
     * (negative entity id) and would cast a body shadow crawling through the air. Real entities never have id < 0.
     */
    static boolean fakeCamera(Entity e) {
        return e.getId() < 0 || io.github.kriskreemurr.quasarmc.core.render.HiddenEntities.isHidden(e.getId())
                || e.getClass().getName().toLowerCase(java.util.Locale.ROOT).contains("freecam");
    }

    private static final int[] insetPlayer = new int[4];
    private static final double[] insetSunX = new double[4], insetSunY = new double[4];
    private static final int[] insetSizeAt = new int[4];
    private static final long[] insetDrawnAt = new long[4];
    private static int insetReuses;
    private static final double INSET_SUN = 8.0;    // sun camera distance from the player's middle
    private static final double INSET_RADIUS = 16.0;
    private static final GpuTexture[] insetColor = new GpuTexture[INSET_MAX], insetDepth = new GpuTexture[INSET_MAX];
    private static final GpuTextureView[] insetColorView = new GpuTextureView[INSET_MAX];
    private static final GpuTextureView[] insetDepthView = new GpuTextureView[INSET_MAX];
    private static final Vec3[] insetSun = new Vec3[INSET_MAX];
    /** self-shadow-toggle-1: each map's body (centre, half height, radius) so lit avatars can skip their own map */
    private static final Vec3[] insetMid = new Vec3[INSET_MAX];
    private static final float[] insetHalfH = new float[INSET_MAX];
    private static final float[] insetRad = new float[INSET_MAX];
    private static Matrix4f insetView, insetProj;
    private static int insetCount;
    private static long insetDraws;

    private static void drawInsets(Minecraft mc, EntityRenderDispatcher erd, ClientLevel level, CameraRenderState main,
                                   Vec3 cam, float partialTick, GpuDevice device, CommandEncoder encoder) {
        insetCount = 0;
        if (!QuasiumConfig.characterShadows) return;
        io.github.kriskreemurr.quasarmc.quasium.debug.GpuTimers.begin(io.github.kriskreemurr.quasarmc.quasium.debug.GpuTimers.CHARACTER_MAPS);
        try {
            drawInsetsImpl(mc, erd, level, main, cam, partialTick, device, encoder);
        } finally {
            io.github.kriskreemurr.quasarmc.quasium.debug.GpuTimers.end(io.github.kriskreemurr.quasarmc.quasium.debug.GpuTimers.CHARACTER_MAPS);
        }
    }

    private static void drawInsetsImpl(Minecraft mc, EntityRenderDispatcher erd, ClientLevel level, CameraRenderState main,
                                       Vec3 cam, float partialTick, GpuDevice device, CommandEncoder encoder) {
        List<net.minecraft.world.entity.player.Player> near = new java.util.ArrayList<>();
        for (net.minecraft.world.entity.player.Player p : level.players()) {
            if (p.isRemoved() || p.isSpectator() || p.isInvisible() || fakeCamera(p)) continue;
            if (p.distanceToSqr(cam) > INSET_RADIUS * INSET_RADIUS) continue;
            near.add(p);
        }
        if (near.isEmpty()) return;
        near.sort(java.util.Comparator.comparingDouble(p -> p.distanceToSqr(cam)));
        double sunX = aSunX, sunY = aSunY;
        Matrix4f view = new Matrix4f().lookAlong((float) -sunX, (float) -sunY, 0f, 0f, 0f, 1f);
        float half = INSET_SPAN * 0.5f;
        Matrix4f proj = new Matrix4f().setOrtho(-half, half, -half, half,
                (float) INSET_SUN + INSET_FAR, (float) INSET_SUN - INSET_NEAR, true);
        GpuBufferSlice projSlice;
        try (MemoryStack stack = MemoryStack.stackPush()) {
            ByteBuffer pb = stack.calloc(64);
            proj.get(pb);
            projSlice = encoder.transientMemory().uploadGpu(pb, 256, GpuBuffer.USAGE_UNIFORM);
        }
        int usage = GpuTexture.USAGE_RENDER_ATTACHMENT | GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_COPY_DST;
        RenderSystem.backupProjectionMatrix();
        Matrix4fStack modelView = RenderSystem.getModelViewStack();
        modelView.pushMatrix();
        try {
            RenderSystem.setProjectionMatrix(projSlice, com.mojang.blaze3d.ProjectionType.ORTHOGRAPHIC);
            modelView.set(view);
            PoseStack pose = new PoseStack();
            long nowNs = System.nanoTime();
            for (net.minecraft.world.entity.player.Player p : near) {
                if (insetCount >= INSET_MAX) break;
                // inset-reuse-1: the map is locked to the body and poses only update at the avatar rate (120/s), so
                // between redraws the last map is reused, slid along with the body's drawn position (exact for
                // movement; pose and turning catch up at the next redraw). Same player in the slot, same sun step.
                {
                    int i = insetCount;
                    double mx = net.minecraft.util.Mth.lerp(partialTick, p.xo, p.getX());
                    double my = net.minecraft.util.Mth.lerp(partialTick, p.yo, p.getY()) + p.getBbHeight() * 0.5;
                    double mz = net.minecraft.util.Mth.lerp(partialTick, p.zo, p.getZ());
                    // the body's own space: hitbox plus room for hair, held items and arms out (Figura avatars and
                    // Pehkui-scaled players included through the hitbox size)
                    insetMid[i] = new Vec3(mx, my, mz);
                    insetHalfH[i] = p.getBbHeight() * 0.5f + 0.35f;
                    insetRad[i] = p.getBbWidth() * 0.5f + 0.55f;
                    if (insetSun[i] != null && insetDepthView[i] != null && insetPlayer[i] == p.getId()
                            && insetSunX[i] == sunX && insetSunY[i] == sunY && insetSizeAt[i] == insetBuiltSize
                            && insetBuiltSize == QuasiumConfig.characterShadowSize
                            && nowNs - insetDrawnAt[i] < INSET_REDRAW_NS) {
                        insetSun[i] = new Vec3(mx + sunX * INSET_SUN, my + sunY * INSET_SUN, mz);
                        insetCount++;
                        insetReuses++;
                        continue;
                    }
                }
                // extracted as the main view extracts it (the same parts the body pass sees)
                EntityRenderState state = erd.extractEntity(p, partialTick);
                if (state == null) continue;
                stripForShadowMap(state);
                // centred on the player's drawn position, never snapped: the map moves with the body
                Vec3 mid = new Vec3(state.x, state.y + p.getBbHeight() * 0.5, state.z);
                Vec3 sunPos = mid.add(sunX * INSET_SUN, sunY * INSET_SUN, 0.0);
                CameraRenderState sunCam = sunCamera(main, sunPos, view, proj);
                SubmitNodeStorage storage = new SubmitNodeStorage();
                erd.submit(state, sunCam, state.x - sunPos.x, state.y - sunPos.y, state.z - sunPos.z, pose, storage);
                int i = insetCount;
                if (i == 0 && insetBuiltSize != QuasiumConfig.characterShadowSize) {
                    // resolution changed in Video Settings: drop the old maps, they're remade below at the new size
                    for (int k = 0; k < INSET_MAX; k++) {
                        if (insetColorView[k] != null) insetColorView[k].close();
                        if (insetDepthView[k] != null) insetDepthView[k].close();
                        if (insetColor[k] != null) insetColor[k].close();
                        if (insetDepth[k] != null) insetDepth[k].close();
                        insetColorView[k] = null; insetDepthView[k] = null; insetColor[k] = null; insetDepth[k] = null;
                    }
                    insetBuiltSize = QuasiumConfig.characterShadowSize;
                }
                if (insetColor[i] == null) {
                    insetColor[i] = device.createTexture("quasium_character_shadow_color_" + i, usage, GpuFormat.RGBA8_UNORM,
                            insetBuiltSize, insetBuiltSize, 1, 1);
                    insetDepth[i] = device.createTexture("quasium_character_shadow_depth_" + i, usage, GpuFormat.D32_FLOAT,
                            insetBuiltSize, insetBuiltSize, 1, 1);
                    insetColorView[i] = device.createTextureView(insetColor[i]);
                    insetDepthView[i] = device.createTextureView(insetDepth[i]);
                }
                encoder.clearColorAndDepthTextures(insetColor[i], new Vector4f(0f, 0f, 0f, 0f), insetDepth[i], 0.0);
                FeatureRenderDispatcher.PreparedFrame frame = dispatcher.prepareFrame(storage);
                try (RenderPass pass = encoder.createRenderPass(() -> "Quasium character shadow map", io.github.kriskreemurr.quasarmc.core.render.PassLayouts.of(insetColorView[i], insetDepthView[i]), insetColorView[i],
                        Optional.empty(), insetDepthView[i], OptionalDouble.empty())) {
                    RenderSystem.bindDefaultUniforms(pass);
                    frame.executeSolid(pass);
                    frame.executeTranslucent(pass);
                } finally {
                    frame.close();
                }
                insetSun[i] = sunPos;
                insetPlayer[i] = p.getId();
                insetSunX[i] = sunX;
                insetSunY[i] = sunY;
                insetSizeAt[i] = insetBuiltSize;
                insetDrawnAt[i] = nowNs;
                insetCount++;
                insetDraws++;
            }
        } finally {
            modelView.popMatrix();
            RenderSystem.restoreProjectionMatrix();
        }
        insetView = view;
        insetProj = proj;
    }

    static CameraRenderState sunCamera(CameraRenderState main, Vec3 sunPos, Matrix4f view, Matrix4f proj) {
        CameraRenderState sunCam = new CameraRenderState();
        sunCam.pos = sunPos;
        sunCam.blockPos = BlockPos.containing(sunPos);
        sunCam.initialized = true;
        sunCam.xRot = main.xRot;
        sunCam.yRot = main.yRot;
        sunCam.orientation = main.orientation;
        sunCam.fogType = main.fogType;
        sunCam.fogData = main.fogData;
        sunCam.depthFar = main.depthFar;
        sunCam.hudFov = main.hudFov;
        sunCam.isFirstPerson = false;
        sunCam.viewRotationMatrix = view;
        sunCam.projectionMatrix = proj;
        Frustum frustum = new Frustum(view, proj);
        frustum.prepare(sunPos.x, sunPos.y, sunPos.z);
        sunCam.cullFrustum = frustum;
        return sunCam;
    }

    /**
     * Draws the players near the camera into the player data images with the main camera, through the {@link #DATA}
     * pipeline modifier. Extracted as the main view extracts them (first-person mods included), so the data lines up
     * with what the main view drew; the apply pass only trusts it where its depth matches the main depth.
     */
    private static void drawPlayerData(Minecraft mc, EntityRenderDispatcher erd, ClientLevel level, CameraRenderState main,
                                       Vec3 cam, float partialTick, int w, int h, GpuDevice device,
                                       CommandEncoder encoder) {
        ensureData(device, w, h);
        encoder.clearColorAndDepthTextures(dataColor, new Vector4f(0f, 0f, 0f, 0f), dataDepth, 0.0);
        SubmitNodeStorage storage = new SubmitNodeStorage();
        PoseStack pose = new PoseStack();
        double r = COVERAGE * 0.5 + 4.0;
        int n = 0;
        for (Entity p : level.players()) {
            if (p.isRemoved() || p.isSpectator() || p.isInvisible() || fakeCamera(p) || p.distanceToSqr(cam) > r * r) continue;
            // a card player's body isn't drawn: no data to write (and no full avatar build for it)
            if (AvatarImpostors.isImpostor(p)) continue;
            // only players actually on screen: the data is only read where they are visible
            if (!onScreen(erd, p, main, cam, partialTick)) continue;
            EntityRenderState state = erd.extractEntity(p, partialTick);
            stripForShadowMap(state);
            erd.submit(state, main, state.x - cam.x, state.y - cam.y, state.z - cam.z, pose, storage);
            n++;
        }
        if (n == 0) return;
        GpuBufferSlice projSlice;
        try (MemoryStack stack = MemoryStack.stackPush()) {
            ByteBuffer pb = stack.calloc(64);
            main.projectionMatrix.get(pb);
            projSlice = encoder.transientMemory().uploadGpu(pb, 256, GpuBuffer.USAGE_UNIFORM);
        }
        RenderSystem.backupProjectionMatrix();
        Matrix4fStack modelView = RenderSystem.getModelViewStack();
        modelView.pushMatrix();
        try {
            RenderSystem.setProjectionMatrix(projSlice, com.mojang.blaze3d.ProjectionType.PERSPECTIVE);
            modelView.set(main.viewRotationMatrix);
            RenderSystem.renderWithPipelineModifier(DATA, () -> {
                FeatureRenderDispatcher.PreparedFrame frame = dispatcher.prepareFrame(storage);
                try (RenderPass pass = encoder.createRenderPass(() -> "Quasium player shadow data", io.github.kriskreemurr.quasarmc.core.render.PassLayouts.of(dataColorView, dataDepthView), dataColorView,
                        Optional.empty(), dataDepthView, OptionalDouble.empty())) {
                    RenderSystem.bindDefaultUniforms(pass);
                    frame.executeSolid(pass);
                    frame.executeTranslucent(pass);
                } finally {
                    frame.close();
                }
            });
        } finally {
            modelView.popMatrix();
            RenderSystem.restoreProjectionMatrix();
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static boolean onScreen(EntityRenderDispatcher erd, Entity e, CameraRenderState main, Vec3 cam,
                                    float partialTick) {
        if (main.cullFrustum == null) return true;
        net.minecraft.client.renderer.entity.EntityRenderer renderer = erd.getRenderer(e);
        return renderer != null && renderer.shouldRender(e, main.cullFrustum, cam.x, cam.y, cam.z, partialTick);
    }

    /**
     * The {@link #DATA} modifier. Vanilla entity pipelines get the data shaders (same defines and bindings, so every
     * entity render type works unchanged) writing to an RGBA32F target with their own depth; anything else drawn in that
     * pass (name tags, glint, blob shadows) keeps its shaders but writes nothing.
     */
    public static RenderPipeline modify(RenderPipeline pipeline, Identifier name) {
        int targets = pipeline.getColorTargetStates().size();
        Identifier vsh = pipeline.getShaders().get(ShaderType.VERTEX);
        boolean figuraGpu = FIGURA_GPU_VSH.equals(vsh);
        boolean entity = (ENTITY_VSH.equals(vsh) || figuraGpu)
                && !pipeline.getLocation().getPath().contains("oit") && targets == 1;
        RenderPipeline.Builder b = pipeline.toBuilder().withLocation(name);
        if (entity) {
            if (!figuraGpu) b.withVertexShader(DATA_SHADER);
            b.withFragmentShader(DATA_SHADER)
                    .withColorTargetState(0, new ColorTargetState(Optional.empty(), ColorTargetState.WRITE_ALL))
                    .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, true));
        } else {
            b.withColorTargetState(0, new ColorTargetState(Optional.empty(), ColorTargetState.WRITE_NONE));
            for (int i = 1; i < targets; i++) b.withUnusedColorTargetState(i);
            b.withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, false));
        }
        return b.build();
    }

    private static void ensureData(GpuDevice device, int w, int h) {
        if (dataColor != null && dataW == w && dataH == h) return;
        if (dataColorView != null) dataColorView.close();
        if (dataDepthView != null) dataDepthView.close();
        if (dataColor != null) dataColor.close();
        if (dataDepth != null) dataDepth.close();
        int usage = GpuTexture.USAGE_RENDER_ATTACHMENT | GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_COPY_DST;
        dataColor = device.createTexture("quasium_player_shadow_data", usage, GpuFormat.RGBA32_FLOAT, w, h, 1, 1);
        dataDepth = device.createTexture("quasium_player_shadow_data_depth", usage, GpuFormat.D32_FLOAT, w, h, 1, 1);
        dataColorView = device.createTextureView(dataColor);
        dataDepthView = device.createTextureView(dataDepth);
        dataW = w;
        dataH = h;
        dataCleared = false;
    }

    // --- cached terrain shadow maps ---------------------------------------------------------------------------------
    // Two maps: the sun step just below the real sun angle (lo) and the one just above (hi). The apply pass blends them
    // by how far the sun is between the two steps, so terrain shadows glide instead of snapping each step. Crossing a
    // step only redraws one map (the old hi becomes lo); at most one map is redrawn per frame.
    private static final class TerrainMap {
        final int size;
        float coverage;          // blocks across
        float depthRange;        // ortho depth half-range (blocks)
        double sunDistance;      // sun camera distance from the map centre
        TerrainMap(int size, float coverage, float depthRange, double sunDistance) {
            this.size = size;
            this.coverage = coverage;
            this.depthRange = depthRange;
            this.sunDistance = sunDistance;
        }
        GpuTexture color, depth;
        GpuTextureView colorView, depthView;
        boolean valid, dirty = true;
        double angle = Double.NaN;      // the sun step this map should show
        double drawnAngle = Double.NaN; // the sun step it does show (stale-but-usable while a redraw is pending)
        Matrix4f view, proj;
        Vec3 sunPos;
    }
    private static final TerrainMap[] tMaps = {
            new TerrainMap(TERRAIN_SIZE, TERRAIN_COVERAGE, DEPTH_RANGE, SUN_DISTANCE),
            new TerrainMap(TERRAIN_SIZE, TERRAIN_COVERAGE, DEPTH_RANGE, SUN_DISTANCE)};

    // --- far cascade: Shadow Distance 8 / 16 chunks ------------------------------------------------------------------
    // One big, coarse terrain map (4096² over 2 × the shadow distance: 16 px per block at 8 chunks, 8 at 16) used past
    // the near map's edge. Redrawn rarely: every 0.5° of sun, after moving 1/8 of its width, after block changes (at
    // most once a second) or every 10 s, and never in the same frame as a near-map redraw.
    private static final int FAR_SIZE = 4096;
    private static final double FAR_STEP = Math.toRadians(0.5);
    private static TerrainMap far;
    private static boolean farOn, farValid;
    private static Vec3 farAround;
    private static long farVersion = -1, farTime, lastFarDrawNs;
    private static ClientLevel farLevel;
    private static boolean nearDrewThisFrame;
    private static int tLo = 0; // index of the lower-step map; the other one is hi
    private static float terrainBlend; // 0 = all lo, 1 = all hi
    private static boolean terrainValid;
    private static Vec3 terrainAround;
    private static long terrainVersion = -1, terrainTime;
    private static ClientLevel terrainLevel;
    private static int terrainRedraws;
    private static long lastTerrainDrawNs;

    private static TerrainMap tLoMap() { return tMaps[tLo]; }
    private static TerrainMap tHiMap() { return tMaps[1 - tLo]; }

    /**
     * Keeps the two terrain maps at the sun steps around the real sun angle. A map is redrawn when the sun reaches a
     * new step (only the new hi), or when the world around it changed: the camera moved TERRAIN_MOVE blocks, the block
     * map changed (loading, block edits), the world changed, or it is 2 s old (both, lo first, hi on the next frame).
     */
    private static void updateTerrain(CameraRenderState main, ClientLevel level, Vec3 cam, double time, GpuDevice device,
                                      CommandEncoder encoder) {
        double exact = time / 24000.0 * Math.PI * 2.0;
        double a0 = Math.floor(exact / TERRAIN_STEP) * TERRAIN_STEP, a1 = a0 + TERRAIN_STEP;
        long now = System.nanoTime();
        boolean worldStale = level != terrainLevel || terrainAround == null
                || cam.distanceToSqr(terrainAround) > TERRAIN_MOVE * TERRAIN_MOVE
                || blocks.editVersion() != terrainVersion || now - terrainTime > TERRAIN_MAX_AGE;
        if (worldStale) {
            for (TerrainMap m : tMaps) m.dirty = true;
            terrainLevel = level;
            terrainAround = cam;
            terrainVersion = blocks.editVersion();
            terrainTime = now;
        }
        if (tLoMap().angle != a0) {
            if (tHiMap().angle == a0) {
                tLo = 1 - tLo;              // the sun reached the next step: old hi is the new lo
            } else {
                tLoMap().dirty = true;      // jumped (time set, first frame): both
                tLoMap().angle = a0;
            }
            tHiMap().angle = a1;
            tHiMap().dirty = true;
        }
        TerrainMap lo = tLoMap(), hi = tHiMap();
        // redraws that only refresh the world (block edits, moving, age) are capped at ~10/s, so busy places (Create
        // machines, farms, explosions) can't redraw every frame; a map showing the wrong sun step always redraws
        boolean worldCapped = now - lastTerrainDrawNs < 100_000_000L;
        boolean loWrongStep = lo.drawnAngle != lo.angle, hiWrongStep = hi.drawnAngle != hi.angle;
        if (lo.dirty && (loWrongStep || !worldCapped)) drawTerrainMap(lo, main, cam, device, encoder);
        else if (hi.dirty && (hiWrongStep || !worldCapped)) drawTerrainMap(hi, main, cam, device, encoder);
        // a map waiting for a world redraw is still fine for a frame; one showing the wrong sun step is not
        terrainValid = lo.valid && lo.drawnAngle == lo.angle;
        float t = (float) ((exact - a0) / TERRAIN_STEP);
        terrainBlend = hi.valid && hi.drawnAngle == hi.angle ? Math.max(0f, Math.min(1f, t)) : 0f;
    }

    /** Keeps the far cascade (Shadow Distance 8 / 16 chunks) up to date; see FAR_SIZE. */
    private static void updateFar(CameraRenderState main, ClientLevel level, Vec3 cam, double time, GpuDevice device,
                                  CommandEncoder encoder) {
        int chunks = QuasiumConfig.shadowDistance;
        farOn = chunks > 4;
        if (!farOn) {
            farValid = false;
            return;
        }
        // The far map is recentred after the camera moves `move` blocks. At 8 chunks it gets a margin of that much on
        // every side, so it can be recentred every 48 blocks (was 32) and still reach the full Shadow Distance;
        // 16 chunks keeps 512 blocks (sharpness) and recentres every 64.
        float dist = chunks * 16f;
        float move = Math.max(48f, dist / 4f);
        float coverage = chunks <= 8 ? 2f * (dist + move) : 2f * dist;
        float depthRange = coverage * 0.5f + 192f;      // terrain heights at low sun angles
        if (far == null) far = new TerrainMap(FAR_SIZE, coverage, depthRange, depthRange + 16.0);
        if (far.coverage != coverage) {
            far.coverage = coverage;
            far.depthRange = depthRange;
            far.sunDistance = depthRange + 16.0;
            far.drawnAngle = Double.NaN;
        }
        double angle = Math.floor(time / 24000.0 * Math.PI * 2.0 / FAR_STEP) * FAR_STEP;
        long now = System.nanoTime();
        boolean wrongStep = angle != far.drawnAngle;
        boolean stale = wrongStep || level != farLevel || farAround == null
                || cam.distanceToSqr(farAround) > (double) move * move
                || (blocks.editVersion() != farVersion && now - lastFarDrawNs > 1_000_000_000L)
                || now - farTime > 10_000_000_000L;
        // never two big terrain draws in one frame (unless the far map shows nothing usable yet)
        if (stale && (!nearDrewThisFrame || !farValid)) {
            far.angle = angle;
            drawTerrainMap(far, main, cam, device, encoder);
            farLevel = level;
            farAround = cam;
            farVersion = blocks.editVersion();
            farTime = now;
            lastFarDrawNs = now;
        }
        farValid = far.valid && !Double.isNaN(far.drawnAngle);
    }

    private static void drawTerrainMap(TerrainMap m, CameraRenderState main, Vec3 cam, GpuDevice device,
                                       CommandEncoder encoder) {
        long t0 = System.nanoTime();
        io.github.kriskreemurr.quasarmc.quasium.debug.GpuTimers.begin(io.github.kriskreemurr.quasarmc.quasium.debug.GpuTimers.TERRAIN_MAPS);
        try {
            drawTerrainMapImpl(m, main, cam, device, encoder);
        } finally {
            io.github.kriskreemurr.quasarmc.quasium.debug.GpuTimers.end(io.github.kriskreemurr.quasarmc.quasium.debug.GpuTimers.TERRAIN_MAPS);
            long dt = System.nanoTime() - t0;
            if (m == far) { farRedraws++; farRedrawNs += dt; } else { nearRedraws++; nearRedrawNs += dt; }
        }
    }

    private static int nearRedraws, farRedraws;
    private static long nearRedrawNs, farRedrawNs;

    private static void drawTerrainMapImpl(TerrainMap m, CameraRenderState main, Vec3 cam, GpuDevice device,
                                           CommandEncoder encoder) {
        double angle = m.angle;
        double sx = Math.cos(angle), sy = Math.sin(angle);
        Matrix4f view = new Matrix4f().lookAlong((float) -sx, (float) -sy, 0f, 0f, 0f, 1f);
        Vector4f right = view.getRow(0, new Vector4f()), up = view.getRow(1, new Vector4f()),
                back = view.getRow(2, new Vector4f());
        double texel = m.coverage / m.size;
        double cr = Math.floor(dot(cam, right) / texel) * texel, cu = Math.floor(dot(cam, up) / texel) * texel,
                cb = dot(cam, back);
        Vec3 center = new Vec3(right.x * cr + up.x * cu + back.x * cb, right.y * cr + up.y * cu + back.y * cb,
                right.z * cr + up.z * cu + back.z * cb);
        float half = m.coverage * 0.5f;
        Matrix4f proj = new Matrix4f().setOrtho(-half, half, -half, half,
                (float) m.sunDistance + m.depthRange, (float) m.sunDistance - m.depthRange, true);
        Vec3 sunPos = center.add(sx * m.sunDistance, sy * m.sunDistance, 0.0);
        CameraRenderState c = new CameraRenderState();
        c.pos = sunPos;
        c.blockPos = BlockPos.containing(sunPos);
        c.initialized = true;
        c.xRot = main.xRot;
        c.yRot = main.yRot;
        c.orientation = main.orientation;
        c.fogType = main.fogType;
        c.fogData = main.fogData;
        c.depthFar = main.depthFar;
        c.hudFov = main.hudFov;
        c.isFirstPerson = false;
        c.viewRotationMatrix = view;
        c.projectionMatrix = proj;
        Frustum frustum = new Frustum(view, proj);
        frustum.prepare(sunPos.x, sunPos.y, sunPos.z);
        c.cullFrustum = frustum;

        if (m.color == null) {
            int usage = GpuTexture.USAGE_RENDER_ATTACHMENT | GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_COPY_DST;
            m.color = device.createTexture("quasium_terrain_shadow_color", usage, GpuFormat.RGBA8_UNORM,
                    m.size, m.size, 1, 1);
            m.depth = device.createTexture("quasium_terrain_shadow_depth", usage, GpuFormat.D32_FLOAT,
                    m.size, m.size, 1, 1);
            m.colorView = device.createTextureView(m.color);
            m.depthView = device.createTextureView(m.depth);
        }
        encoder.clearColorAndDepthTextures(m.color, new Vector4f(0f, 0f, 0f, 0f), m.depth, 0.0);
        GpuBufferSlice projSlice;
        try (MemoryStack stack = MemoryStack.stackPush()) {
            ByteBuffer pb = stack.calloc(64);
            proj.get(pb);
            projSlice = encoder.transientMemory().uploadGpu(pb, 256, GpuBuffer.USAGE_UNIFORM);
        }
        RenderSystem.backupProjectionMatrix();
        Matrix4fStack modelView = RenderSystem.getModelViewStack();
        modelView.pushMatrix();
        try {
            RenderSystem.setProjectionMatrix(projSlice, com.mojang.blaze3d.ProjectionType.ORTHOGRAPHIC);
            modelView.set(view);
            drawTerrain(c, m.colorView, m.depthView, m.size,
                    (int) Math.ceil((m.sunDistance + m.coverage) / 16.0) + 1, (float) sx, (float) sy);
        } finally {
            modelView.popMatrix();
            RenderSystem.restoreProjectionMatrix();
        }
        m.view = view;
        m.proj = proj;
        m.sunPos = sunPos;
        m.valid = drawTerrainMethod != null;
        m.drawnAngle = angle;
        m.dirty = false;
        if (m != far) {
            lastTerrainDrawNs = System.nanoTime();
            nearDrewThisFrame = true;
        }
        terrainRedraws++;
    }

    // Quasar Meshelium's portal-view hook: draws the resident opaque terrain from any camera
    private static java.lang.reflect.Method drawTerrainMethod;
    private static java.lang.reflect.Field renderDistanceField;
    private static java.lang.reflect.Field lightFacingField, lightXField, lightYField, lightZField;
    private static boolean terrainLooked;
    static int lastTerrainSections;

    private static void drawTerrain(CameraRenderState sunCam, GpuTextureView colorTarget, GpuTextureView depthTarget,
                                    int size, int reachChunks, float lightX, float lightY) {
        drawTerrainImpl(sunCam, colorTarget, depthTarget, size, reachChunks, lightX, lightY);
    }

    private static void drawTerrainImpl(CameraRenderState sunCam, GpuTextureView colorTarget, GpuTextureView depthTarget,
                                    int size, int reachChunks, float lightX, float lightY) {
        if (!terrainLooked) {
            terrainLooked = true;
            try {
                Class<?> hook = Class.forName("com.deds.meshelium.quasar.QuasarPortalHook", true,
                        PlayerShadows.class.getClassLoader());
                drawTerrainMethod = hook.getMethod("drawTerrain", CameraRenderState.class, GpuTextureView.class,
                        GpuTextureView.class, int.class, int.class);
                renderDistanceField = hook.getField("portalRenderDistance");
                try {
                    lightFacingField = hook.getField("lightFacing");
                    lightXField = hook.getField("lightX");
                    lightYField = hook.getField("lightY");
                    lightZField = hook.getField("lightZ");
                } catch (Throwable old) {
                    lightFacingField = null; // older Quasar Meshelium: camera-side face culling (hill tops can leak)
                }
            } catch (Throwable t) {
                drawTerrainMethod = null;
                Quasium.LOGGER.info("[Quasium] block shadows need Quasar Meshelium's terrain hook ({})", t.toString());
            }
        }
        if (drawTerrainMethod == null) return;
        int previous = Integer.MAX_VALUE;
        try {
            // the sun camera sits SUN_DISTANCE away: reach back over the map (horizontal sections around the camera)
            if (renderDistanceField != null) {
                previous = renderDistanceField.getInt(null);
                renderDistanceField.setInt(null, reachChunks);
            }
            // keep faces by the sun's direction: Meshelium's camera-side test dropped the sun-facing tops of terrain
            // higher than the sun camera (low sun, mountains, ravine rims), so hills didn't shade what they should
            if (lightFacingField != null) {
                lightXField.setFloat(null, lightX);
                lightYField.setFloat(null, lightY);
                lightZField.setFloat(null, 0f);
                lightFacingField.setBoolean(null, true);
            }
            drawTerrainMethod.invoke(null, sunCam, colorTarget, depthTarget, size, size);
        } catch (Throwable t) {
            drawTerrainMethod = null;
            Quasium.LOGGER.warn("[Quasium] block shadows: terrain draw failed, turned off ({})", t.toString());
        } finally {
            try {
                if (renderDistanceField != null) renderDistanceField.setInt(null, previous);
                if (lightFacingField != null) lightFacingField.setBoolean(null, false);
            } catch (Throwable ignored) {
            }
        }
    }

    /** whether sunlight reaches {@code eye}: a short march towards the sun through solid blocks and leaves */
    private static boolean seesSun(ClientLevel level, Vec3 eye, double sunX, double sunY) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (double t = 0.5; t <= 48.0; t += 0.5) {
            pos.set(eye.x + sunX * t, eye.y + sunY * t, eye.z);
            if (level.isOutsideBuildHeight(pos)) return true;
            BlockState s = level.getBlockState(pos);
            if (!s.isAir() && (s.canOcclude() || s.is(BlockTags.LEAVES))) return false;
        }
        return true;
    }

    /** The camera entity is extracted as in third person: first-person body mods hide parts of it in first person. */
    private static EntityRenderState extract(Minecraft mc, EntityRenderDispatcher erd, Entity e, float partialTick) {
        CameraType type = mc.options.getCameraType();
        if (e != mc.getCameraEntity() || !type.isFirstPerson()) return erd.extractEntity(e, partialTick);
        mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        try {
            return erd.extractEntity(e, partialTick);
        } finally {
            mc.options.setCameraType(type);
        }
    }

    // Quasar Figura: while set, avatars are drawn in this frame's pose without running their render scripts again
    // (jiggle physics step per render event and became stiff when the shadow passes drew the avatar 3x a frame)
    private static Field figuraExtraPass, figuraMainPose;
    private static boolean figuraLooked;

    /** extra pass drawn from the main view's own build (the pose on screen): character-shadow passes */
    private static void setFiguraMainPose(boolean on) {
        setFiguraExtraPass(on);
        if (figuraMainPose == null) return;
        try {
            figuraMainPose.setBoolean(null, on);
        } catch (Throwable ignored) {
        }
    }

    private static void setFiguraExtraPass(boolean on) {
        if (!figuraLooked) {
            figuraLooked = true;
            try {
                Class<?> c = Class.forName("org.figuramc.figura.quasar.QuasarRenderPasses", true,
                        PlayerShadows.class.getClassLoader());
                figuraExtraPass = c.getField("extraPass");
                try {
                    figuraMainPose = c.getField("mainPose");
                } catch (Throwable ignored) {
                    figuraMainPose = null; // older Quasar Figura: falls back to the shadow pass's build
                }
            } catch (Throwable ignored) {
                figuraExtraPass = null; // no (or older) Quasar Figura
            }
        }
        if (figuraExtraPass == null) return;
        try {
            figuraExtraPass.setBoolean(null, on);
        } catch (Throwable ignored) {
        }
    }

    // vanilla render-state fields, by name (NeoForge runs with Mojang names): looked up at runtime so a renamed field
    // only loses that feature instead of breaking the build
    private static Field nameTagField, shadowPiecesField;
    private static boolean fieldsLooked;

    private static void lookFields() {
        if (fieldsLooked) return;
        fieldsLooked = true;
        try {
            nameTagField = EntityRenderState.class.getField("nameTag");
        } catch (Throwable ignored) {
        }
        try {
            shadowPiecesField = EntityRenderState.class.getField("shadowPieces");
        } catch (Throwable ignored) {
        }
    }

    /** no name tag and no round blob shadow in the shadow map (both would cast a shadow) */
    // --- entity shadows (entity-shadows-1) ---------------------------------------------------------------------------
    // Mobs, vehicles and Create contraptions (trains) cast sun shadows too. Their pose is worked out once per game
    // tick (20/s, like the game's own animation), and only their position follows every frame, so a moving train's
    // shadow glides with it. Only within the player map's reach (CASTER_RADIUS around you).
    private static final class Held {
        EntityRenderState state;
        int tick;
        long builtNs, usedFrame;
        ClientLevel level;
    }
    private static final java.util.Map<Entity, Held> held = new java.util.IdentityHashMap<>();
    private static long casterFrame;
    private static Class<?> contraptionClass;
    private static boolean contraptionLooked;

    private static boolean castsEntityShadow(Entity e) {
        if (e instanceof net.minecraft.world.entity.LivingEntity || e instanceof net.minecraft.world.entity.vehicle.VehicleEntity)
            return true;
        if (!contraptionLooked) {
            contraptionLooked = true;
            try {
                contraptionClass = Class.forName("com.simibubi.create.content.contraptions.AbstractContraptionEntity",
                        false, PlayerShadows.class.getClassLoader());
            } catch (Throwable ignored) {
                contraptionClass = null; // no Create
            }
        }
        return contraptionClass != null && contraptionClass.isInstance(e);
    }

    private static EntityRenderState tickState(EntityRenderDispatcher erd, Entity e, float partialTick, ClientLevel level) {
        long now = System.nanoTime();
        Held h = held.get(e);
        if (h != null && h.tick == e.tickCount && h.level == level && now - h.builtNs < 60_000_000L) {
            Vec3 pos = e.getPosition(partialTick);
            h.state.x = pos.x;
            h.state.y = pos.y;
            h.state.z = pos.z;
            h.usedFrame = casterFrame;
            return h.state;
        }
        if (h == null) {
            h = new Held();
            held.put(e, h);
        }
        try {
            h.state = erd.extractEntity(e, partialTick);
        } catch (Throwable t) {
            held.remove(e);
            return null;
        }
        h.tick = e.tickCount;
        h.builtNs = now;
        h.level = level;
        h.usedFrame = casterFrame;
        if ((casterFrame & 255) == 0) held.entrySet().removeIf(en -> en.getKey().isRemoved() || casterFrame - en.getValue().usedFrame > 512);
        return h.state;
    }

    static void stripForShadowMap(EntityRenderState state) {
        lookFields();
        try {
            if (nameTagField != null) nameTagField.set(state, null);
        } catch (Throwable ignored) {
        }
        hideBlob(state);
    }

    /** Removes vanilla's round blob shadow from a render state (players, while real shadows are drawn). */
    public static void hideBlob(EntityRenderState state) {
        lookFields();
        try {
            if (shadowPiecesField != null && shadowPiecesField.get(state) instanceof java.util.Collection<?> c) {
                c.clear();
            }
        } catch (Throwable ignored) {
        }
    }

    private static void ensureTarget(GpuDevice device, int size) {
        if (color != null && mapSize == size) return;
        if (colorView != null) colorView.close();
        if (depthView != null) depthView.close();
        if (color != null) color.close();
        if (depth != null) depth.close();
        // COPY_DST: clearColorAndDepthTextures requires it
        int usage = GpuTexture.USAGE_RENDER_ATTACHMENT | GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_COPY_DST;
        color = device.createTexture("quasium_player_shadow_color", usage, GpuFormat.RGBA8_UNORM, size, size, 1, 1);
        depth = device.createTexture("quasium_player_shadow_depth", usage, GpuFormat.D32_FLOAT, size, size, 1, 1);
        colorView = device.createTextureView(color);
        depthView = device.createTextureView(depth);
        mapSize = size;
    }

    private static void ensurePipeline(GpuDevice device) {
        if (pipeline != null) return;
        pipeline = RenderPipeline.builder()
                .withLocation(Identifier.parse("quasarmc_quasium:pipeline/player_shadow"))
                .withVertexShader(Identifier.parse("quasarmc_quasium:player_shadow"))
                .withFragmentShader(Identifier.parse("quasarmc_quasium:player_shadow"))
                .withBindGroupLayout(BindGroupLayout.builder()
                        .withUniform("MainDepth", UniformType.COMBINED_IMAGE_SAMPLER)
                        .withUniform("ShadowDepth", UniformType.COMBINED_IMAGE_SAMPLER)
                        .withUniform("ShadowUniforms", UniformType.UNIFORM_BUFFER)
                        .withUniform("TerrainDepth", UniformType.COMBINED_IMAGE_SAMPLER)
                        .withUniform("TerrainDepth2", UniformType.COMBINED_IMAGE_SAMPLER)
                        .withUniform("FarDepth", UniformType.COMBINED_IMAGE_SAMPLER)
                        .withUniform("PlayerData", UniformType.COMBINED_IMAGE_SAMPLER)
                        .withUniform("PlayerDepth", UniformType.COMBINED_IMAGE_SAMPLER)
                        .withUniform("BlockSolid", UniformType.UNIFORM_BUFFER)
                        .withUniform("BlockLeaves", UniformType.UNIFORM_BUFFER)
                        .withUniform("BlockSkyHi", UniformType.UNIFORM_BUFFER)
                        .withUniform("EntityFar", UniformType.COMBINED_IMAGE_SAMPLER)
                        .withUniform("Inset0", UniformType.COMBINED_IMAGE_SAMPLER)
                        .withUniform("Inset1", UniformType.COMBINED_IMAGE_SAMPLER)
                        .withUniform("Inset2", UniformType.COMBINED_IMAGE_SAMPLER)
                        .withUniform("Inset3", UniformType.COMBINED_IMAGE_SAMPLER)
                        .withUniform("MainColorCopy", UniformType.COMBINED_IMAGE_SAMPLER)
                        .build())
                .withCull(false)
                .withPolygonMode(PolygonMode.FILL)
                // multiply the picture by the shadow's colour: it can only darken (a tint shifts the hue of the shade,
                // never brightens dark pixels the way blending a colour over them did); alpha set to the output's 1
                // (lit-shadows-1: puts back the marker alpha the lit terrain left on its pixels)
                .withColorTargetState(new ColorTargetState(Optional.of(new BlendFunction(
                        com.mojang.renderpearl.api.pipeline.BlendFactor.DST_COLOR, com.mojang.renderpearl.api.pipeline.BlendFactor.ZERO,
                        com.mojang.renderpearl.api.pipeline.BlendFactor.ONE, com.mojang.renderpearl.api.pipeline.BlendFactor.ZERO)), ColorTargetState.WRITE_ALL))
                .withVertexBinding(0, VertexFormat.builder(0).addAttribute("Position", GpuFormat.RGB32_FLOAT).build())
                .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
                .build();
        sampler = device.createSampler(AddressMode.CLAMP_TO_EDGE, AddressMode.CLAMP_TO_EDGE,
                FilterMode.NEAREST, FilterMode.NEAREST, 1, OptionalDouble.empty());
    }

    private static void stats(long ns, int casters) {
        sumNs += ns;
        sumCasters += casters;
        frames++;
        long now = System.nanoTime();
        if (now - windowStart < 500_000_000L) return;
        if (!QuasiumConfig.playerShadows) {
            line = "Player shadows: off";
        } else if (failed) {
            line = "Player shadows: failed (see log)";
        } else {
            double secs = (now - windowStart) / 1e9;
            String near = String.format("near %.1f/s", nearRedraws / secs)
                    + (nearRedraws > 0 ? String.format(" (%.2f ms CPU each)", nearRedrawNs / 1e6 / nearRedraws) : "");
            String farS = (far != null && far.valid) || farRedraws > 0 ? String.format(", far %.1f/s", farRedraws / secs)
                    + (farRedraws > 0 ? String.format(" (%.2f ms CPU each)", farRedrawNs / 1e6 / farRedraws) : "") : "";
            nearRedraws = farRedraws = 0;
            nearRedrawNs = farRedrawNs = 0;
            terrainRedraws = 0;
            int reuses = mapReuses;
            mapReuses = 0;
            double blockReads = BlockShadowMap.reads / secs;
            BlockShadowMap.reads = 0;
            String chars = QuasiumConfig.characterShadows ? String.format(", character maps %.1f drawn + %.1f reused/frame",
                    insetDraws / (double) Math.max(1, frames), insetReuses / (double) Math.max(1, frames)) : ", character maps off";
            insetDraws = 0;
            insetReuses = 0;
            chars += QuasiumConfig.entityShadows ? String.format(", far entities %d (%.0f redraws/s)", entFarCasters, entFarDraws / secs) : "";
            entFarDraws = 0;
            line = String.format("Shadows: on" + (lightIsMoon ? " (moon)" : "") + ", terrain " + near + farS + ", %.1f casters, player map reused %d%%" + chars + ", block map %.0f reads/s, CPU %.3f ms",
                    sumCasters / (double) frames, frames > 0 ? Math.round(100.0 * reuses / frames) : 0,
                    blockReads, sumNs / 1e6 / frames);
        }
        sumNs = sumCasters = frames = 0;
        windowStart = now;
    }

    private static double dot(Vec3 a, Vector4f b) {
        return a.x * b.x + a.y * b.y + a.z * b.z;
    }

    private static float smoothstep(float e0, float e1, float x) {
        float t = Math.max(0f, Math.min(1f, (x - e0) / (e1 - e0)));
        return t * t * (3f - 2f * t);
    }
}
