package net.neoforged.neoforge.client;

import com.google.common.collect.ListMultimap;
import com.google.common.collect.Lists;
import com.google.common.collect.MultimapBuilder;
import com.google.common.collect.ImmutableMap.Builder;
import com.mojang.blaze3d.framegraph.FrameGraphBuilder;
import com.mojang.blaze3d.pipeline.MainTarget;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.datafixers.util.Either;
import com.mojang.renderpearl.api.GpuFormat;
import it.unimi.dsi.fastutil.floats.FloatComparators;
import it.unimi.dsi.fastutil.objects.Object2BooleanMap;
import it.unimi.dsi.fastutil.objects.Object2BooleanMaps;
import it.unimi.dsi.fastutil.objects.Object2BooleanOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import it.unimi.dsi.fastutil.objects.Object2BooleanMap.Entry;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SequencedMap;
import java.util.Set;
import java.util.Stack;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import joptsimple.ArgumentAcceptingOptionSpec;
import joptsimple.ValueConverter;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.Options;
import net.minecraft.client.KeyMapping.Category;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud.HeartType;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.client.gui.components.debug.DebugEntryCategory;
import net.minecraft.client.gui.components.debug.DebugScreenEntries;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.input.PreeditEvent;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.object.skull.SkullModelBase;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.particle.ParticleResources;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelTargetBundle;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.blockentity.SkullBlockRenderer;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.chunk.RenderSectionRegion;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.environment.FogEnvironment;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.SpriteLoader.Preparations;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.client.resources.model.EquipmentClientInfo.Layer;
import net.minecraft.client.resources.model.EquipmentClientInfo.LayerType;
import net.minecraft.client.resources.model.ModelBakery.BakingResult;
import net.minecraft.client.resources.model.sprite.MaterialBaker;
import net.minecraft.client.resources.model.sprite.AtlasManager.AtlasConfig;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.network.chat.ChatType.Bound;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.metadata.MetadataSectionType;
import net.minecraft.server.packs.resources.ReloadableResourceManager;
import net.minecraft.sounds.Music;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeMap;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SkullBlock.Type;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.FogType;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.ModLoader;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.client.config.NeoForgeClientConfig;
import net.neoforged.neoforge.client.entity.animation.json.AnimationTypeManager;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.AddSectionGeometryEvent;
import net.neoforged.neoforge.client.event.CalculateDetachedCameraDistanceEvent;
import net.neoforged.neoforge.client.event.CalculatePlayerTurnEvent;
import net.neoforged.neoforge.client.event.ClientChatEvent;
import net.neoforged.neoforge.client.event.ClientChatReceivedEvent;
import net.neoforged.neoforge.client.event.ClientPauseChangeEvent;
import net.neoforged.neoforge.client.event.ClientPlayerChangeGameTypeEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientResourceLoadFinishedEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;
import net.neoforged.neoforge.client.event.ConfigureMainRenderTargetEvent;
import net.neoforged.neoforge.client.event.CustomizeGuiOverlayEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ExtractBlockScreenEffectEvent;
import net.neoforged.neoforge.client.event.FrameGraphSetupEvent;
import net.neoforged.neoforge.client.event.GatherEffectScreenTooltipsEvent;
import net.neoforged.neoforge.client.event.InitializeClientRegistriesEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.PlayerHeartTypeEvent;
import net.neoforged.neoforge.client.event.RecipesReceivedEvent;
import net.neoforged.neoforge.client.event.RegisterFluidModelsEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.event.RegisterPictureInPictureRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterTextureAtlasesEvent;
import net.neoforged.neoforge.client.event.RenderArmEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderTooltipEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.event.ScreenshotEvent;
import net.neoforged.neoforge.client.event.SelectMusicEvent;
import net.neoforged.neoforge.client.event.TextureAtlasStitchedEvent;
import net.neoforged.neoforge.client.event.ToastAddEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.event.WindowResizeEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import net.neoforged.neoforge.client.extensions.common.ClientExtensionsManager;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.IClientMobEffectExtensions;
import net.neoforged.neoforge.client.gamerules.GameRuleEntryFactoryManager;
import net.neoforged.neoforge.client.gui.ClientTooltipComponentManager;
import net.neoforged.neoforge.client.gui.PictureInPictureRendererRegistration;
import net.neoforged.neoforge.client.gui.map.MapDecorationRendererManager;
import net.neoforged.neoforge.client.model.block.BlockStateModelHooks;
import net.neoforged.neoforge.client.pipeline.PipelineModifiers;
import net.neoforged.neoforge.client.renderstate.BaseRenderState;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.VersionChecker;
import org.apache.commons.lang3.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.Marker;
import org.apache.logging.log4j.MarkerManager;
import org.jetbrains.annotations.ApiStatus.Internal;
import org.joml.Matrix4fc;
import org.joml.Vector2ic;
import org.joml.Vector4f;
import org.jspecify.annotations.Nullable;

public class ClientHooks {
   private static final Logger LOGGER = LogManager.getLogger();
   private static final Marker CLIENTHOOKS = MarkerManager.getMarker("CLIENTHOOKS");
   private static int slotMainHand = 0;
   private static final Map<ModelLayerLocation, Supplier<LayerDefinition>> layerDefinitions = new HashMap<>();
   private static final Map<Type, Function<EntityModelSet, SkullModelBase>> skullModelsByType = new HashMap<>();
   private static final Identifier ICON_SHEET = Identifier.fromNamespaceAndPath("neoforge", "textures/gui/icons.png");
   private static boolean initializedClientHooks = false;
   private static boolean initializedClientRegistries = false;
   private static final HashSet<MetadataSectionType<?>> DEFAULT_METADATA_SECTION_TYPES = new HashSet<>();

   public static HeartType firePlayerHeartTypeEvent(Player player, HeartType heartType) {
      return ((PlayerHeartTypeEvent)NeoForge.EVENT_BUS.post(new PlayerHeartTypeEvent(player, heartType))).getType();
   }

   public static Identifier getArmorTexture(ItemStack armor, LayerType type, Layer layer, Identifier _default) {
      Identifier result = IClientItemExtensions.of(armor).getArmorTexture(armor, type, layer, _default);
      return result != null ? result : _default;
   }

   public static boolean onClientPauseChangePre(boolean pause) {
      ClientPauseChangeEvent.Pre event = (ClientPauseChangeEvent.Pre)NeoForge.EVENT_BUS.post(new ClientPauseChangeEvent.Pre(pause));
      return event.isCanceled();
   }

   public static void onClientPauseChangePost(boolean pause) {
      NeoForge.EVENT_BUS.post(new ClientPauseChangeEvent.Post(pause));
   }

   public static boolean renderSpecificFirstPersonHand(
      InteractionHand hand,
      PoseStack poseStack,
      SubmitNodeCollector submitNodeCollector,
      PlayerRenderState playerState,
      float partialTick,
      float interpPitch,
      float swingProgress,
      float equipProgress,
      ItemStack stack
   ) {
      return ((RenderHandEvent)NeoForge.EVENT_BUS
            .post(new RenderHandEvent(hand, poseStack, submitNodeCollector, playerState, partialTick, interpPitch, swingProgress, equipProgress, stack)))
         .isCanceled();
   }

   public static boolean renderSpecificFirstPersonArm(
      PoseStack poseStack,
      SubmitNodeCollector submitNodeCollector,
      int lightCoords,
      Identifier skinTexture,
      boolean hasSleeve,
      PlayerRenderState renderState,
      HumanoidArm arm,
      ModelPart armPart
   ) {
      return ((RenderArmEvent)NeoForge.EVENT_BUS
            .post(new RenderArmEvent(poseStack, submitNodeCollector, lightCoords, skinTexture, hasSleeve, renderState, arm, armPart)))
         .isCanceled();
   }

   public static void onTextureAtlasStitched(TextureAtlas atlas) {
      ModLoader.postEvent(new TextureAtlasStitchedEvent(atlas));
   }

   public static void copyModelProperties(HumanoidModel<?> original, HumanoidModel<?> replacement) {
      copyModelPartProperties(original.head, replacement.head);
      copyModelPartProperties(original.hat, replacement.hat);
      copyModelPartProperties(original.body, replacement.body);
      copyModelPartProperties(original.rightArm, replacement.rightArm);
      copyModelPartProperties(original.leftArm, replacement.leftArm);
      copyModelPartProperties(original.rightLeg, replacement.rightLeg);
      copyModelPartProperties(original.leftLeg, replacement.leftLeg);
   }

   private static void copyModelPartProperties(ModelPart original, ModelPart replacement) {
      replacement.visible = original.visible;
      replacement.x = original.x;
      replacement.y = original.y;
      replacement.z = original.z;
      replacement.xRot = original.xRot;
      replacement.yRot = original.yRot;
      replacement.zRot = original.zRot;
      replacement.xScale = original.xScale;
      replacement.yScale = original.yScale;
      replacement.zScale = original.zScale;
   }

   public static String fixDomain(String base, String complex) {
      int idx = complex.indexOf(58);
      if (idx == -1) {
         return base + complex;
      } else {
         String name = complex.substring(idx + 1, complex.length());
         if (idx > 1) {
            String domain = complex.substring(0, idx);
            return domain + ":" + base + name;
         } else {
            return base + name;
         }
      }
   }

   public static float getFieldOfViewModifier(Player entity, float fovModifier, float fovScale) {
      ComputeFovModifierEvent fovModifierEvent = new ComputeFovModifierEvent(entity, fovModifier, fovScale);
      NeoForge.EVENT_BUS.post(fovModifierEvent);
      return fovModifierEvent.getNewFovModifier();
   }

   public static float getFieldOfView(GameRenderer renderer, Camera camera, float partialTick, float fov) {
      ViewportEvent.ComputeFov event = new ViewportEvent.ComputeFov(renderer, camera, partialTick, fov);
      NeoForge.EVENT_BUS.post(event);
      return event.getFOV();
   }

   public static CalculatePlayerTurnEvent getTurnPlayerValues(double mouseSensitivity, boolean cinematicCameraEnabled) {
      CalculatePlayerTurnEvent event = new CalculatePlayerTurnEvent(mouseSensitivity, cinematicCameraEnabled);
      NeoForge.EVENT_BUS.post(event);
      return event;
   }

   public static float getDetachedCameraDistance(
      Camera camera, boolean flipped, float entityScale, float entityDistance, float vehicleEntityScale, float vehicleDistance
   ) {
      CalculateDetachedCameraDistanceEvent event = new CalculateDetachedCameraDistanceEvent(
         camera, flipped, entityScale, entityDistance, vehicleEntityScale, vehicleDistance
      );
      NeoForge.EVENT_BUS.post(event);
      return event.getDistance();
   }

   public static void renderMainMenu(TitleScreen param0, GuiGraphicsExtractor param1, Font param2, int param3, int param4, int param5) {
      // $VF: Couldn't be decompiled
      // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
      // java.lang.IllegalStateException: Invalid switch case set: [[VersionChecker.Status.OUTDATED, const(1)], [const(null), null]] for selector of type Lnet/neoforged/neoforge/common/VersionChecker$Status;
      //   at org.jetbrains.java.decompiler.modules.decompiler.exps.SwitchHeadExprent.checkExprTypeBounds(SwitchHeadExprent.java:66)
      //   at org.jetbrains.java.decompiler.modules.decompiler.vars.VarTypeProcessor.checkTypeExpr(VarTypeProcessor.java:140)
      //   at org.jetbrains.java.decompiler.modules.decompiler.vars.VarTypeProcessor.checkTypeExprent(VarTypeProcessor.java:126)
      //   at org.jetbrains.java.decompiler.modules.decompiler.vars.VarTypeProcessor.lambda$processVarTypes$2(VarTypeProcessor.java:114)
      //   at org.jetbrains.java.decompiler.modules.decompiler.flow.DirectGraph.iterateExprents(DirectGraph.java:107)
      //   at org.jetbrains.java.decompiler.modules.decompiler.vars.VarTypeProcessor.processVarTypes(VarTypeProcessor.java:114)
      //   at org.jetbrains.java.decompiler.modules.decompiler.vars.VarTypeProcessor.calculateVarTypes(VarTypeProcessor.java:44)
      //   at org.jetbrains.java.decompiler.modules.decompiler.vars.VarVersionsProcessor.setVarVersions(VarVersionsProcessor.java:68)
      //   at org.jetbrains.java.decompiler.modules.decompiler.vars.VarProcessor.setVarVersions(VarProcessor.java:47)
      //   at org.jetbrains.java.decompiler.main.rels.MethodProcessor.codeToJava(MethodProcessor.java:302)
      //
      // Bytecode:
      // 00: getstatic net/neoforged/neoforge/client/ClientHooks$2.$SwitchMap$net$neoforged$neoforge$common$NeoForgeBuildType [I
      // 03: invokestatic net/neoforged/neoforge/common/NeoForgeVersion.getBuildType ()Lnet/neoforged/neoforge/common/NeoForgeBuildType;
      // 06: invokevirtual net/neoforged/neoforge/common/NeoForgeBuildType.ordinal ()I
      // 09: iaload
      // 0a: lookupswitch 165 2 1 26 2 62
      // 24: aload 1
      // 25: aload 2
      // 26: ldc "loadwarning.neoforge.prbuild"
      // 28: invokestatic net/minecraft/network/chat/Component.translatable (Ljava/lang/String;)Lnet/minecraft/network/chat/MutableComponent;
      // 2b: iload 3
      // 2c: bipush 2
      // 2d: idiv
      // 2e: bipush 4
      // 2f: aload 2
      // 30: invokestatic java/util/Objects.requireNonNull (Ljava/lang/Object;)Ljava/lang/Object;
      // 33: pop
      // 34: bipush 9
      // 36: bipush 1
      // 37: iadd
      // 38: bipush 2
      // 39: idiv
      // 3a: iadd
      // 3b: iload 5
      // 3d: ldc 16777215
      // 3f: invokestatic net/minecraft/util/ARGB.color (II)I
      // 42: invokevirtual net/minecraft/client/gui/GuiGraphicsExtractor.centeredText (Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;III)V
      // 45: goto af
      // 48: ldc "neoforge.update.beta.1"
      // 4a: bipush 2
      // 4b: anewarray 2
      // 4e: dup
      // 4f: bipush 0
      // 50: getstatic net/minecraft/ChatFormatting.RED Lnet/minecraft/ChatFormatting;
      // 53: invokevirtual net/minecraft/ChatFormatting.toString ()Ljava/lang/String;
      // 56: aastore
      // 57: dup
      // 58: bipush 1
      // 59: getstatic net/minecraft/ChatFormatting.RESET Lnet/minecraft/ChatFormatting;
      // 5c: invokevirtual net/minecraft/ChatFormatting.toString ()Ljava/lang/String;
      // 5f: aastore
      // 60: invokestatic net/minecraft/network/chat/Component.translatable (Ljava/lang/String;[Ljava/lang/Object;)Lnet/minecraft/network/chat/MutableComponent;
      // 63: getstatic net/minecraft/ChatFormatting.RED Lnet/minecraft/ChatFormatting;
      // 66: invokevirtual net/minecraft/network/chat/MutableComponent.withStyle (Lnet/minecraft/ChatFormatting;)Lnet/minecraft/network/chat/MutableComponent;
      // 69: astore 6
      // 6b: aload 1
      // 6c: aload 2
      // 6d: aload 6
      // 6f: iload 3
      // 70: bipush 2
      // 71: idiv
      // 72: bipush 4
      // 73: bipush 0
      // 74: aload 2
      // 75: invokestatic java/util/Objects.requireNonNull (Ljava/lang/Object;)Ljava/lang/Object;
      // 78: pop
      // 79: bipush 9
      // 7b: bipush 1
      // 7c: iadd
      // 7d: imul
      // 7e: iadd
      // 7f: iload 5
      // 81: ldc 16777215
      // 83: invokestatic net/minecraft/util/ARGB.color (II)I
      // 86: invokevirtual net/minecraft/client/gui/GuiGraphicsExtractor.centeredText (Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;III)V
      // 89: ldc_w "neoforge.update.beta.2"
      // 8c: invokestatic net/minecraft/network/chat/Component.translatable (Ljava/lang/String;)Lnet/minecraft/network/chat/MutableComponent;
      // 8f: astore 6
      // 91: aload 1
      // 92: aload 2
      // 93: aload 6
      // 95: iload 3
      // 96: bipush 2
      // 97: idiv
      // 98: bipush 4
      // 99: bipush 1
      // 9a: aload 2
      // 9b: invokestatic java/util/Objects.requireNonNull (Ljava/lang/Object;)Ljava/lang/Object;
      // 9e: pop
      // 9f: bipush 9
      // a1: bipush 1
      // a2: iadd
      // a3: imul
      // a4: iadd
      // a5: iload 5
      // a7: ldc 16777215
      // a9: invokestatic net/minecraft/util/ARGB.color (II)I
      // ac: invokevirtual net/minecraft/client/gui/GuiGraphicsExtractor.centeredText (Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;III)V
      // af: invokestatic net/neoforged/neoforge/internal/NeoForgeVersionCheck.getStatus ()Lnet/neoforged/neoforge/common/VersionChecker$Status;
      // b2: astore 6
      // b4: bipush 0
      // b5: istore 7
      // b7: aload 6
      // b9: iload 7
      // bb: invokedynamic enumSwitch (Lnet/neoforged/neoforge/common/VersionChecker$Status;I)I bsm=java/lang/runtime/SwitchBootstraps.enumSwitch (Ljava/lang/invoke/MethodHandles$Lookup;Ljava/lang/String;Ljava/lang/invoke/MethodType;[Ljava/lang/Object;)Ljava/lang/invoke/CallSite; args=[ "OUTDATED", "BETA_OUTDATED" ]
      // c0: tableswitch 47 -1 1 47 28 28
      // dc: ldc_w "neoforge.update.newversion"
      // df: bipush 1
      // e0: anewarray 2
      // e3: dup
      // e4: bipush 0
      // e5: invokestatic net/neoforged/neoforge/internal/NeoForgeVersionCheck.getTarget ()Ljava/lang/String;
      // e8: aastore
      // e9: invokestatic net/minecraft/client/resources/language/I18n.get (Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;
      // ec: goto f0
      // ef: aconst_null
      // f0: invokestatic net/neoforged/neoforge/internal/BrandingControl.setForgeStatusLine (Ljava/lang/String;)V
      // f3: return
   }

   @Nullable
   public static SoundInstance playSound(SoundEngine manager, SoundInstance sound) {
      PlaySoundEvent e = new PlaySoundEvent(manager, sound);
      NeoForge.EVENT_BUS.post(e);
      return e.getSound();
   }

   @Nullable
   public static Music selectMusic(Music situational, @Nullable SoundInstance playing) {
      SelectMusicEvent e = new SelectMusicEvent(situational, playing);
      NeoForge.EVENT_BUS.post(e);
      return e.getMusic();
   }

   public static Component getPageButtonComponent(boolean left) {
      return Component.literal(left != Language.getInstance().isDefaultRightToLeft() ? "<" : ">");
   }

   public static void extractScreen(Screen screen, Stack<Screen> backgroundLayers, GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
      for (Screen layer : backgroundLayers) {
         extractScreenInternal(layer, guiGraphics, Integer.MAX_VALUE, Integer.MAX_VALUE, partialTick);
         guiGraphics.nextStratum();
      }

      extractScreenInternal(screen, guiGraphics, mouseX, mouseY, partialTick);
   }

   private static void extractScreenInternal(Screen screen, GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
      if (!((ScreenEvent.Render.Pre)NeoForge.EVENT_BUS.post(new ScreenEvent.Render.Pre(screen, guiGraphics, mouseX, mouseY, partialTick))).isCanceled()) {
         screen.extractRenderStateWithTooltipAndSubtitles(guiGraphics, mouseX, mouseY, partialTick);
      }

      NeoForge.EVENT_BUS.post(new ScreenEvent.Render.Post(screen, guiGraphics, mouseX, mouseY, partialTick));
   }

   public static void getFogColor(
      Camera camera,
      float partialTick,
      ClientLevel level,
      int renderDistance,
      float darkenWorldAmount,
      float fogRed,
      float fogGreen,
      float fogBlue,
      Vector4f dest
   ) {
      FluidState state = level.getFluidState(camera.blockPosition());
      dest.set(fogRed, fogGreen, fogBlue, 1.0F);
      if (camera.position().y < camera.blockPosition().getY() + state.getHeight(level, camera.blockPosition())) {
         IClientFluidTypeExtensions.of(state).modifyFogColor(camera, partialTick, level, renderDistance, darkenWorldAmount, dest);
      }

      ViewportEvent.ComputeFogColor event = new ViewportEvent.ComputeFogColor(camera, partialTick, dest);
      NeoForge.EVENT_BUS.post(event);
   }

   public static void onSetupFog(@Nullable FogEnvironment environment, FogType type, Camera camera, float partialTick, float renderDistance, FogData fogData) {
      FluidState state = camera.entity().level().getFluidState(camera.blockPosition());
      if (camera.position().y < camera.blockPosition().getY() + state.getHeight(camera.entity().level(), camera.blockPosition())) {
         IClientFluidTypeExtensions.of(state).modifyFogRender(camera, environment, renderDistance, partialTick, fogData);
      }

      NeoForge.EVENT_BUS.post(new ViewportEvent.RenderFog(environment, type, camera, partialTick, fogData));
   }

   public static void onModifyBakingResult(
      BakingResult bakingResult, MaterialBaker materialBaker, Preparations blockAtlas, Preparations itemAtlas, ModelBakery modelBakery
   ) {
      ModLoader.postEvent(new ModelEvent.ModifyBakingResult(bakingResult, materialBaker, blockAtlas, itemAtlas, modelBakery));
   }

   public static void onModelBake(ModelManager modelManager, BakingResult bakingResult, ModelBakery modelBakery) {
      ModLoader.postEvent(new ModelEvent.BakingCompleted(modelManager, bakingResult, modelBakery));
   }

   public static boolean loadEntityShader(@Nullable Entity entity, GameRenderer gameRenderer) {
      if (entity != null) {
         Identifier shader = EntitySpectatorShaderManager.get(entity.getType());
         if (shader != null) {
            gameRenderer.setSpectatedEntityPostEffect(shader);
            return true;
         }
      }

      return false;
   }

   public static boolean shouldCauseReequipAnimation(ItemStack from, ItemStack to, int slot) {
      boolean fromInvalid = from.isEmpty();
      boolean toInvalid = to.isEmpty();
      if (fromInvalid && toInvalid) {
         return false;
      } else if (!fromInvalid && !toInvalid) {
         boolean changed = false;
         if (slot != -1) {
            changed = slot != slotMainHand;
            slotMainHand = slot;
         }

         return from.getItem().shouldCauseReequipAnimation(from, to, changed);
      } else {
         return true;
      }
   }

   public static CustomizeGuiOverlayEvent.BossEventProgress onCustomizeBossEventProgress(
      GuiGraphicsExtractor guiGraphics, Window window, LerpingBossEvent bossInfo, int x, int y, int increment
   ) {
      CustomizeGuiOverlayEvent.BossEventProgress evt = new CustomizeGuiOverlayEvent.BossEventProgress(
         window, guiGraphics, Minecraft.getInstance().getDeltaTracker(), bossInfo, x, y, increment
      );
      NeoForge.EVENT_BUS.post(evt);
      return evt;
   }

   public static ScreenshotEvent onScreenshot(NativeImage image, File screenshotFile) {
      ScreenshotEvent event = new ScreenshotEvent(image, screenshotFile);
      NeoForge.EVENT_BUS.post(event);
      return event;
   }

   public static void onClientChangeGameType(PlayerInfo info, GameType currentGameMode, GameType newGameMode) {
      if (currentGameMode != newGameMode) {
         ClientPlayerChangeGameTypeEvent evt = new ClientPlayerChangeGameTypeEvent(info, currentGameMode, newGameMode);
         NeoForge.EVENT_BUS.post(evt);
      }
   }

   public static void onMovementInputUpdate(Player player, ClientInput movementInput) {
      NeoForge.EVENT_BUS.post(new MovementInputUpdateEvent(player, movementInput));
   }

   public static boolean onScreenMouseClickedPre(Screen guiScreen, MouseButtonEvent mouseEvent, boolean doubleClick) {
      ScreenEvent.MouseButtonPressed.Pre event = new ScreenEvent.MouseButtonPressed.Pre(guiScreen, mouseEvent, doubleClick);
      return ((ScreenEvent.MouseButtonPressed.Pre)NeoForge.EVENT_BUS.post(event)).isCanceled();
   }

   public static boolean onScreenMouseClickedPost(Screen guiScreen, MouseButtonEvent mouseEvent, boolean doubleClick, boolean handled) {
      ScreenEvent.MouseButtonPressed.Post event = new ScreenEvent.MouseButtonPressed.Post(guiScreen, mouseEvent, doubleClick, handled);
      NeoForge.EVENT_BUS.post(event);
      return event.getClickResult();
   }

   public static boolean onScreenMouseReleasedPre(Screen guiScreen, MouseButtonEvent mouseEvent) {
      ScreenEvent.MouseButtonReleased.Pre event = new ScreenEvent.MouseButtonReleased.Pre(guiScreen, mouseEvent);
      return ((ScreenEvent.MouseButtonReleased.Pre)NeoForge.EVENT_BUS.post(event)).isCanceled();
   }

   public static boolean onScreenMouseReleasedPost(Screen guiScreen, MouseButtonEvent mouseEvent, boolean handled) {
      ScreenEvent.MouseButtonReleased.Post event = new ScreenEvent.MouseButtonReleased.Post(guiScreen, mouseEvent, handled);
      NeoForge.EVENT_BUS.post(event);
      return event.getReleaseResult();
   }

   public static boolean onScreenMouseDragPre(Screen guiScreen, MouseButtonEvent mouseEvent, double dragX, double dragY) {
      ScreenEvent.MouseDragged.Pre event = new ScreenEvent.MouseDragged.Pre(guiScreen, mouseEvent, dragX, dragY);
      return ((ScreenEvent.MouseDragged.Pre)NeoForge.EVENT_BUS.post(event)).isCanceled();
   }

   public static void onScreenMouseDragPost(Screen guiScreen, MouseButtonEvent mouseEvent, double dragX, double dragY) {
      Event event = new ScreenEvent.MouseDragged.Post(guiScreen, mouseEvent, dragX, dragY);
      NeoForge.EVENT_BUS.post(event);
   }

   public static boolean onScreenMouseScrollPre(MouseHandler mouseHelper, Screen guiScreen, double scrollDeltaX, double scrollDeltaY) {
      Window mainWindow = guiScreen.getMinecraft().getWindow();
      double mouseX = mouseHelper.xpos() * mainWindow.getGuiScaledWidth() / mainWindow.getScreenWidth();
      double mouseY = mouseHelper.ypos() * mainWindow.getGuiScaledHeight() / mainWindow.getScreenHeight();
      ScreenEvent.MouseScrolled.Pre event = new ScreenEvent.MouseScrolled.Pre(guiScreen, mouseX, mouseY, scrollDeltaX, scrollDeltaY);
      return ((ScreenEvent.MouseScrolled.Pre)NeoForge.EVENT_BUS.post(event)).isCanceled();
   }

   public static void onScreenMouseScrollPost(MouseHandler mouseHelper, Screen guiScreen, double scrollDeltaX, double scrollDeltaY) {
      Window mainWindow = guiScreen.getMinecraft().getWindow();
      double mouseX = mouseHelper.xpos() * mainWindow.getGuiScaledWidth() / mainWindow.getScreenWidth();
      double mouseY = mouseHelper.ypos() * mainWindow.getGuiScaledHeight() / mainWindow.getScreenHeight();
      Event event = new ScreenEvent.MouseScrolled.Post(guiScreen, mouseX, mouseY, scrollDeltaX, scrollDeltaY);
      NeoForge.EVENT_BUS.post(event);
   }

   public static boolean onScreenKeyPressedPre(Screen guiScreen, KeyEvent keyEvent) {
      ScreenEvent.KeyPressed.Pre event = new ScreenEvent.KeyPressed.Pre(guiScreen, keyEvent);
      return ((ScreenEvent.KeyPressed.Pre)NeoForge.EVENT_BUS.post(event)).isCanceled();
   }

   public static boolean onScreenKeyPressedPost(Screen guiScreen, KeyEvent keyEvent) {
      ScreenEvent.KeyPressed.Post event = new ScreenEvent.KeyPressed.Post(guiScreen, keyEvent);
      return ((ScreenEvent.KeyPressed.Post)NeoForge.EVENT_BUS.post(event)).isCanceled();
   }

   public static boolean onScreenKeyReleasedPre(Screen guiScreen, KeyEvent keyEvent) {
      ScreenEvent.KeyReleased.Pre event = new ScreenEvent.KeyReleased.Pre(guiScreen, keyEvent);
      return ((ScreenEvent.KeyReleased.Pre)NeoForge.EVENT_BUS.post(event)).isCanceled();
   }

   public static boolean onScreenKeyReleasedPost(Screen guiScreen, KeyEvent keyEvent) {
      ScreenEvent.KeyReleased.Post event = new ScreenEvent.KeyReleased.Post(guiScreen, keyEvent);
      return ((ScreenEvent.KeyReleased.Post)NeoForge.EVENT_BUS.post(event)).isCanceled();
   }

   public static boolean onScreenCharTypedPre(Screen guiScreen, CharacterEvent charEvent) {
      ScreenEvent.CharacterTyped.Pre event = new ScreenEvent.CharacterTyped.Pre(guiScreen, charEvent);
      return ((ScreenEvent.CharacterTyped.Pre)NeoForge.EVENT_BUS.post(event)).isCanceled();
   }

   public static void onScreenCharTypedPost(Screen guiScreen, CharacterEvent charEvent) {
      Event event = new ScreenEvent.CharacterTyped.Post(guiScreen, charEvent);
      NeoForge.EVENT_BUS.post(event);
   }

   public static boolean onScreenPreeditPre(Screen guiScreen, @Nullable PreeditEvent preeditEvent) {
      ScreenEvent.Preedit.Pre event = new ScreenEvent.Preedit.Pre(guiScreen, preeditEvent);
      return ((ScreenEvent.Preedit.Pre)NeoForge.EVENT_BUS.post(event)).isCanceled();
   }

   public static void onScreenPreeditPost(Screen guiScreen, @Nullable PreeditEvent preeditEvent) {
      Event event = new ScreenEvent.Preedit.Post(guiScreen, preeditEvent);
      NeoForge.EVENT_BUS.post(event);
   }

   public static boolean onMouseButtonPre(MouseButtonInfo mouseButtonInfo, int action) {
      return ((InputEvent.MouseButton.Pre)NeoForge.EVENT_BUS.post(new InputEvent.MouseButton.Pre(mouseButtonInfo, action))).isCanceled();
   }

   public static void onMouseButtonPost(MouseButtonInfo mouseButtonInfo, int action) {
      NeoForge.EVENT_BUS.post(new InputEvent.MouseButton.Post(mouseButtonInfo, action));
   }

   public static boolean onMouseScroll(MouseHandler mouseHelper, double scrollDeltaX, double scrollDeltaY, Vector2ic acummulatedScroll) {
      InputEvent.MouseScrollingEvent event = new InputEvent.MouseScrollingEvent(
         scrollDeltaX,
         scrollDeltaY,
         acummulatedScroll,
         mouseHelper.isLeftPressed(),
         mouseHelper.isMiddlePressed(),
         mouseHelper.isRightPressed(),
         mouseHelper.xpos(),
         mouseHelper.ypos()
      );
      return ((InputEvent.MouseScrollingEvent)NeoForge.EVENT_BUS.post(event)).isCanceled();
   }

   public static void onKeyInput(KeyEvent keyEvent, int action) {
      NeoForge.EVENT_BUS.post(new InputEvent.Key(keyEvent, action));
   }

   public static InputEvent.InteractionKeyMappingTriggered onClickInput(int button, KeyMapping keyBinding, InteractionHand hand) {
      InputEvent.InteractionKeyMappingTriggered event = new InputEvent.InteractionKeyMappingTriggered(button, keyBinding, hand);
      NeoForge.EVENT_BUS.post(event);
      return event;
   }

   public static boolean shouldRenderEffect(MobEffectInstance effectInstance) {
      return IClientMobEffectExtensions.of(effectInstance).isVisibleInInventory(effectInstance);
   }

   public static void registerLayerDefinition(ModelLayerLocation layerLocation, Supplier<LayerDefinition> supplier) {
      layerDefinitions.put(layerLocation, supplier);
   }

   public static void loadLayerDefinitions(Builder<ModelLayerLocation, LayerDefinition> builder) {
      layerDefinitions.forEach((k, v) -> builder.put(k, v.get()));
   }

   @Nullable
   public static SkullModelBase getModdedSkullModel(EntityModelSet modelSet, Type type) {
      return skullModelsByType.getOrDefault(type, set -> null).apply(modelSet);
   }

   public static void firePlayerLogin(MultiPlayerGameMode pc, LocalPlayer player, Connection networkManager) {
      NeoForge.EVENT_BUS.post(new ClientPlayerNetworkEvent.LoggingIn(pc, player, networkManager));
   }

   public static void firePlayerLogout(@Nullable MultiPlayerGameMode pc, @Nullable LocalPlayer player) {
      NeoForge.EVENT_BUS
         .post(
            new ClientPlayerNetworkEvent.LoggingOut(pc, player, player != null ? (player.connection != null ? player.connection.getConnection() : null) : null)
         );
   }

   public static void firePlayerRespawn(MultiPlayerGameMode pc, LocalPlayer oldPlayer, LocalPlayer newPlayer, Connection networkManager) {
      NeoForge.EVENT_BUS.post(new ClientPlayerNetworkEvent.Clone(pc, oldPlayer, newPlayer, networkManager));
   }

   public static void onRegisterParticleProviders(ParticleResources particleResources) {
      ModLoader.postEvent(new RegisterParticleProvidersEvent(particleResources));
   }

   @Internal
   public static void onRegisterKeyMappings(Options options, List<Category> categories) {
      RegisterKeyMappingsEvent event = new RegisterKeyMappingsEvent(options);
      ModLoader.postEvent(event);
      event.sortAndStoreCategories(categories);
   }

   @Nullable
   public static Component onClientChat(Bound boundChatType, Component message, UUID sender) {
      ClientChatReceivedEvent event = new ClientChatReceivedEvent(boundChatType, message, sender);
      return ((ClientChatReceivedEvent)NeoForge.EVENT_BUS.post(event)).isCanceled() ? null : event.getMessage();
   }

   @Nullable
   public static Component onClientPlayerChat(Bound boundChatType, Component message, PlayerChatMessage playerChatMessage, UUID sender) {
      ClientChatReceivedEvent.Player event = new ClientChatReceivedEvent.Player(boundChatType, message, playerChatMessage, sender);
      return ((ClientChatReceivedEvent.Player)NeoForge.EVENT_BUS.post(event)).isCanceled() ? null : event.getMessage();
   }

   @Nullable
   public static Component onClientSystemChat(Component message, boolean overlay) {
      ClientChatReceivedEvent.System event = new ClientChatReceivedEvent.System(message, overlay);
      return ((ClientChatReceivedEvent.System)NeoForge.EVENT_BUS.post(event)).isCanceled() ? null : event.getMessage();
   }

   public static String onClientSendMessage(String message) {
      ClientChatEvent event = new ClientChatEvent(message);
      return ((ClientChatEvent)NeoForge.EVENT_BUS.post(event)).isCanceled() ? "" : event.getMessage();
   }

   @Internal
   public static void handleUpdateRecipes(ClientPacketListener packetListener) {
      if (!packetListener.getConnectionType().isNeoForge()) {
         NeoForge.EVENT_BUS.post(new RecipesReceivedEvent(Set.of(), RecipeMap.EMPTY));
      }
   }

   public static Font getTooltipFont(ItemStack stack, Font fallbackFont) {
      Font stackFont = IClientItemExtensions.of(stack).getFont(stack, IClientItemExtensions.FontContext.TOOLTIP);
      return stackFont == null ? fallbackFont : stackFont;
   }

   public static RenderTooltipEvent.Pre onRenderTooltipPre(
      ItemStack stack,
      GuiGraphicsExtractor graphics,
      int x,
      int y,
      int screenWidth,
      int screenHeight,
      List<ClientTooltipComponent> components,
      Font fallbackFont,
      ClientTooltipPositioner positioner
   ) {
      RenderTooltipEvent.Pre preEvent = new RenderTooltipEvent.Pre(
         stack, graphics, x, y, screenWidth, screenHeight, getTooltipFont(stack, fallbackFont), components, positioner
      );
      NeoForge.EVENT_BUS.post(preEvent);
      return preEvent;
   }

   public static RenderTooltipEvent.Texture onRenderTooltipTexture(
      ItemStack stack, GuiGraphicsExtractor graphics, int x, int y, Font font, List<ClientTooltipComponent> components, @Nullable Identifier texture
   ) {
      return (RenderTooltipEvent.Texture)NeoForge.EVENT_BUS.post(new RenderTooltipEvent.Texture(stack, graphics, x, y, font, components, texture));
   }

   public static List<ClientTooltipComponent> gatherTooltipComponents(
      ItemStack stack, List<? extends FormattedText> textElements, int mouseX, int screenWidth, int screenHeight, Font fallbackFont
   ) {
      return gatherTooltipComponents(stack, textElements, Optional.empty(), mouseX, screenWidth, screenHeight, fallbackFont);
   }

   public static List<ClientTooltipComponent> gatherTooltipComponents(
      ItemStack stack,
      List<? extends FormattedText> textElements,
      Optional<TooltipComponent> itemComponent,
      int mouseX,
      int screenWidth,
      int screenHeight,
      Font fallbackFont
   ) {
      List<Either<FormattedText, TooltipComponent>> elements = textElements.stream()
         .<Either<FormattedText, TooltipComponent>>map(Either::left)
         .collect(Collectors.toCollection(ArrayList::new));
      itemComponent.ifPresent(c -> elements.add(elements.isEmpty() ? 0 : 1, Either.right(c)));
      return gatherTooltipComponentsFromElements(stack, elements, mouseX, screenWidth, screenHeight, fallbackFont);
   }

   public static List<ClientTooltipComponent> gatherTooltipComponentsFromElements(
      ItemStack stack, List<Either<FormattedText, TooltipComponent>> elements, int mouseX, int screenWidth, int screenHeight, Font fallbackFont
   ) {
      Font font = getTooltipFont(stack, fallbackFont);
      RenderTooltipEvent.GatherComponents event = new RenderTooltipEvent.GatherComponents(stack, screenWidth, screenHeight, elements, -1);
      NeoForge.EVENT_BUS.post(event);
      if (event.isCanceled()) {
         return List.of();
      } else {
         int tooltipTextWidth = event.getTooltipElements().stream().mapToInt(either -> (Integer)either.map(font::width, component -> 0)).max().orElse(0);
         boolean needsWrap = false;
         int tooltipX = mouseX + 12;
         if (tooltipX + tooltipTextWidth + 4 > screenWidth) {
            tooltipX = mouseX - 16 - tooltipTextWidth;
            if (tooltipX < 4) {
               if (mouseX > screenWidth / 2) {
                  tooltipTextWidth = mouseX - 12 - 8;
               } else {
                  tooltipTextWidth = screenWidth - 16 - mouseX;
               }

               needsWrap = true;
            }
         }

         if (event.getMaxWidth() > 0 && tooltipTextWidth > event.getMaxWidth()) {
            tooltipTextWidth = event.getMaxWidth();
            needsWrap = true;
         }

         int tooltipTextWidthF = tooltipTextWidth;
         return needsWrap
            ? event.getTooltipElements()
               .stream()
               .flatMap(
                  either -> (Stream<? extends ClientTooltipComponent>)either.map(
                     text -> splitLine(text, font, tooltipTextWidthF), component -> Stream.of(ClientTooltipComponent.create(component))
                  )
               )
               .toList()
            : event.getTooltipElements()
               .stream()
               .map(
                  either -> (ClientTooltipComponent)either.map(
                     text -> ClientTooltipComponent.create(
                        text instanceof Component ? ((Component)text).getVisualOrderText() : Language.getInstance().getVisualOrder(text)
                     ),
                     ClientTooltipComponent::create
                  )
               )
               .toList();
      }
   }

   private static Stream<ClientTooltipComponent> splitLine(FormattedText text, Font font, int maxWidth) {
      return text instanceof Component component && component.getString().isEmpty()
         ? Stream.of(component.getVisualOrderText()).map(ClientTooltipComponent::create)
         : font.split(text, maxWidth).stream().map(ClientTooltipComponent::create);
   }

   public static ScreenEvent.RenderInventoryMobEffects onScreenPotionSize(Screen screen, int availableSpace, boolean compact, int horizontalOffset) {
      ScreenEvent.RenderInventoryMobEffects event = new ScreenEvent.RenderInventoryMobEffects(screen, availableSpace, compact, horizontalOffset);
      NeoForge.EVENT_BUS.post(event);
      return event;
   }

   public static boolean onToastAdd(Toast toast) {
      return ((ToastAddEvent)NeoForge.EVENT_BUS.post(new ToastAddEvent(toast))).isCanceled();
   }

   public static void extractFireScreenEffect(
      LocalPlayer player, PlayerRenderState playerRenderState, Camera camera, float worldPartialTick, float playerPartialTick
   ) {
      extractBlockScreenEffect(
         player,
         playerRenderState,
         player.blockPosition(),
         Blocks.FIRE.defaultBlockState(),
         camera,
         worldPartialTick,
         playerPartialTick,
         ExtractBlockScreenEffectEvent.OverlayType.FIRE
      );
   }

   public static boolean extractWaterScreenEffect(
      LocalPlayer player, PlayerRenderState playerRenderState, Camera camera, float worldPartialTick, float playerPartialTick
   ) {
      return extractBlockScreenEffect(
         player,
         playerRenderState,
         BlockPos.containing(player.getEyePosition()),
         Blocks.WATER.defaultBlockState(),
         camera,
         worldPartialTick,
         playerPartialTick,
         ExtractBlockScreenEffectEvent.OverlayType.WATER
      );
   }

   public static boolean extractBlockScreenEffect(
      LocalPlayer player, PlayerRenderState playerRenderState, BlockPos pos, BlockState state, Camera camera, float worldPartialTick, float playerPartialTick
   ) {
      return extractBlockScreenEffect(
         player, playerRenderState, pos, state, camera, worldPartialTick, playerPartialTick, ExtractBlockScreenEffectEvent.OverlayType.BLOCK
      );
   }

   private static boolean extractBlockScreenEffect(
      LocalPlayer player,
      PlayerRenderState playerRenderState,
      BlockPos pos,
      BlockState state,
      Camera camera,
      float worldPartialTick,
      float playerPartialTick,
      ExtractBlockScreenEffectEvent.OverlayType type
   ) {
      return ((ExtractBlockScreenEffectEvent)NeoForge.EVENT_BUS
            .post(new ExtractBlockScreenEffectEvent(player, playerRenderState, pos, state, camera, worldPartialTick, playerPartialTick, type)))
         .isCanceled();
   }

   public static List<AddSectionGeometryEvent.AdditionalSectionRenderer> gatherAdditionalRenderers(BlockPos sectionOrigin, Level level) {
      AddSectionGeometryEvent event = new AddSectionGeometryEvent(sectionOrigin, level);
      NeoForge.EVENT_BUS.post(event);
      return event.getAdditionalRenderers();
   }

   public static void addAdditionalGeometry(
      List<AddSectionGeometryEvent.AdditionalSectionRenderer> additionalRenderers,
      Function<ChunkSectionLayer, VertexConsumer> getOrCreateBuilder,
      RenderSectionRegion region,
      ModelBlockRenderer blockRenderer
   ) {
      if (!additionalRenderers.isEmpty()) {
         AddSectionGeometryEvent.SectionRenderingContext context = new AddSectionGeometryEvent.SectionRenderingContext(
            getOrCreateBuilder, region, blockRenderer
         );

         for (AddSectionGeometryEvent.AdditionalSectionRenderer renderer : additionalRenderers) {
            renderer.render(context);
         }
      }
   }

   @Internal
   public static void initClientHooks(Minecraft mc, ReloadableResourceManager resourceManager) {
      if (initializedClientHooks) {
         throw new IllegalStateException("Client hooks initialized more than once");
      } else {
         initializedClientHooks = true;
         ClientExtensionsManager.init();
         MenuScreens.init();
         initClientRegistries();
         AddClientReloadListenersEvent rlEvent = new AddClientReloadListenersEvent(resourceManager);
         ModLoader.postEvent(rlEvent);
         resourceManager.updateListenersFrom(rlEvent);
         ModLoader.postEvent(new EntityRenderersEvent.RegisterLayerDefinitions());
         ModLoader.postEvent(new EntityRenderersEvent.CreateSkullModels(skullModelsByType, SkullBlockRenderer.SKIN_BY_TYPE));
         ModLoader.postEvent(new EntityRenderersEvent.RegisterRenderers());
         ModLoader.postEvent(new RegisterRenderStateModifiersEvent());
         ClientTooltipComponentManager.init();
         EntitySpectatorShaderManager.init();
         RecipeBookManager.init();
         mc.gui.hud.initModdedOverlays();
         CustomEnvironmentEffectsRendererManager.init();
         ColorResolverManager.init();
         ItemDecoratorHandler.init();
         PresetEditorManager.init();
         MapDecorationRendererManager.init();
         DimensionTransitionScreenManager.init();
         RenderPipelines.registerCustomPipelines();
         PipelineModifiers.init();
         GameRuleEntryFactoryManager.register();
      }
   }

   public static void initClientRegistries() {
      if (initializedClientRegistries) {
         throw new IllegalStateException("Client registries initialized more than once");
      } else {
         initializedClientRegistries = true;
         AnimationTypeManager.init();
         BlockStateModelHooks.init();
         ModLoader.postEvent(new InitializeClientRegistriesEvent());
      }
   }

   public static void fireRenderFramePre(DeltaTracker partialTick) {
      NeoForge.EVENT_BUS.post(new RenderFrameEvent.Pre(partialTick));
   }

   public static void fireRenderFramePost(DeltaTracker partialTick) {
      NeoForge.EVENT_BUS.post(new RenderFrameEvent.Post(partialTick));
      RenderSystem.ensurePipelineModifiersEmpty();
   }

   public static void fireResourceLoadFinishedEvent(boolean initial) {
      NeoForge.EVENT_BUS.post(new ClientResourceLoadFinishedEvent(initial));
   }

   public static void fireClientTickPre() {
      NeoForge.EVENT_BUS.post(new ClientTickEvent.Pre());
   }

   public static void fireClientTickPost() {
      NeoForge.EVENT_BUS.post(new ClientTickEvent.Post());
   }

   public static void fireWindowResize(Window window) {
      NeoForge.EVENT_BUS.post(new WindowResizeEvent(window));
   }

   public static List<Component> getEffectTooltip(AbstractContainerScreen<?> screen, MobEffectInstance effectInst, List<Component> tooltip) {
      GatherEffectScreenTooltipsEvent event = new GatherEffectScreenTooltipsEvent(screen, effectInst, tooltip);
      NeoForge.EVENT_BUS.post(event);
      return event.getTooltip();
   }

   public static void reloadRenderer() {
      Minecraft.getInstance().levelExtractor.allChanged();
   }

   public static List<AtlasConfig> gatherTextureAtlases(List<AtlasConfig> vanillaAtlases) {
      SequencedMap<Identifier, AtlasConfig> atlasMap = new LinkedHashMap<>(vanillaAtlases.size());
      vanillaAtlases.forEach(atlas -> atlasMap.put(atlas.definitionLocation(), atlas));
      ModLoader.postEvent(new RegisterTextureAtlasesEvent(atlasMap));
      return List.copyOf(atlasMap.values());
   }

   @Internal
   public static FrameGraphSetupEvent fireFrameGraphSetup(
      FrameGraphBuilder builder, LevelTargetBundle targets, CameraRenderState cameraState, Matrix4fc modelViewMatrix, ProfilerFiller profiler
   ) {
      return (FrameGraphSetupEvent)NeoForge.EVENT_BUS.post(new FrameGraphSetupEvent(builder, targets, cameraState, modelViewMatrix, profiler));
   }

   @Internal
   public static MainTarget instantiateMainTarget(int width, int height) {
      ConfigureMainRenderTargetEvent e = (ConfigureMainRenderTargetEvent)ModLoader.postEventWithReturn(new ConfigureMainRenderTargetEvent());
      return new MainTarget(width, height, e.isStencilEnabled() ? getStencilFormat() : GpuFormat.D32_FLOAT);
   }

   @Internal
   public static GpuFormat getStencilFormat() {
      boolean reducedPrecision = NeoForgeClientConfig.INSTANCE.reducedDepthStencilFormat.getAsBoolean();
      return reducedPrecision ? GpuFormat.D24_UNORM_S8_UINT : GpuFormat.D32_FLOAT_S8_UINT;
   }

   @Internal
   public static Set<MetadataSectionType<?>> getSpriteDefaultMetadataSectionTypes(Set<MetadataSectionType<?>> vanillaTypes) {
      DEFAULT_METADATA_SECTION_TYPES.addAll(vanillaTypes);
      return Collections.unmodifiableSet(DEFAULT_METADATA_SECTION_TYPES);
   }

   public static List<PictureInPictureRendererRegistration<?>> gatherPictureInPictureRenderers(List<PictureInPictureRendererRegistration<?>> vanillaRenderers) {
      List<PictureInPictureRendererRegistration<?>> var1 = new ArrayList<>(vanillaRenderers);
      ModLoader.postEvent(new RegisterPictureInPictureRenderersEvent(var1));
      return List.copyOf(var1);
   }

   @Internal
   public static ValueConverter<String> convertUsername() {
      return new ValueConverter<String>() {
         public String convert(String value) {
            if (FMLEnvironment.isProduction()) {
               return value;
            } else {
               Matcher m = Pattern.compile("#+").matcher(value);
               StringBuilder replaced = new StringBuilder();

               while (m.find()) {
                  m.appendReplacement(replaced, getRandomNumbers(m.group().length()));
               }

               m.appendTail(replaced);
               return replaced.toString();
            }
         }

         public Class<? extends String> valueType() {
            return String.class;
         }

         public String valuePattern() {
            return null;
         }

         private static String getRandomNumbers(int length) {
            return Long.toString(System.nanoTime() % (int)Math.pow(10.0, length));
         }
      };
   }

   @Internal
   public static <T> ArgumentAcceptingOptionSpec<T> optionalInDev(ArgumentAcceptingOptionSpec<T> option, T defaultValue) {
      return FMLEnvironment.isProduction() ? option.required() : option.defaultsTo(defaultValue, new Object[0]);
   }

   @Internal
   public static void updateDebugScreenEntriesForSearch(String searchText, Consumer<DebugEntryCategory> addCategory, Consumer<Identifier> addEntry) {
      ListMultimap<DebugEntryCategory, Identifier> byCategory = MultimapBuilder.hashKeys().arrayListValues().build();
      DebugScreenEntries.allEntries().forEach((id, value) -> {
         if (isValidDebugEntryForSearch(searchText, id)) {
            byCategory.put(value.category(), id);
         }
      });
      ArrayList<DebugEntryCategory> sortedCategories = Lists.newArrayList(byCategory.keySet());
      sortedCategories.sort((a, b) -> FloatComparators.NATURAL_COMPARATOR.compare(a.sortKey(), b.sortKey()));
      sortedCategories.forEach(category -> {
         addCategory.accept(category);
         List<Identifier> entries = byCategory.get(category);
         entries.sort(CommonHooks.CMP_BY_NAMESPACE_VANILLA_FIRST);
         entries.forEach(addEntry);
      });
   }

   private static boolean isValidDebugEntryForSearch(String searchText, Identifier id) {
      if (searchText.isBlank()) {
         return true;
      } else {
         return StringUtils.contains(searchText, 58)
            ? SharedSuggestionProvider.matchesSubStr(searchText, id.toString())
            : SharedSuggestionProvider.matchesSubStr(searchText, id.getNamespace()) || SharedSuggestionProvider.matchesSubStr(searchText, id.getPath());
      }
   }

   public static Map<Fluid, FluidModel> gatherFluidModels(Map<Fluid, FluidModel> models, MaterialBaker materials) {
      Map<Fluid, FluidModel> var4 = new HashMap<>(models);
      ModLoader.postEvent(new RegisterFluidModelsEvent(var4, materials));

      for (Fluid fluid : BuiltInRegistries.FLUID) {
         if (fluid != Fluids.EMPTY && !var4.containsKey(fluid)) {
            LOGGER.warn("Missing FluidModel for fluid '{}'", fluid);
         }
      }

      return Map.copyOf(var4);
   }

   @Internal
   @Nullable
   public static Object2BooleanMap<ModelPart> updateModelVisibility(Model<?> model, Object state) {
      if (!(state instanceof BaseRenderState baseRenderState)) {
         return null;
      } else {
         Object2BooleanOpenHashMap previousVisibility = null;
         Object2BooleanMap<String> renderData = baseRenderState.getModelPartVisibility();
         if (renderData != null) {
            ModelPart root = model.root();
            ObjectIterator<Entry<String>> iterator = Object2BooleanMaps.fastIterator(renderData);

            while (iterator.hasNext()) {
               Entry<String> entry = (Entry<String>)iterator.next();
               String modelPart = (String)entry.getKey();
               if (root.hasChild(modelPart)) {
                  ModelPart child = root.getChild(modelPart);
                  boolean desiredVisibility = entry.getBooleanValue();
                  if (child.visible != desiredVisibility) {
                     if (previousVisibility == null) {
                        previousVisibility = new Object2BooleanOpenHashMap();
                     }

                     previousVisibility.put(child, child.visible);
                     child.visible = desiredVisibility;
                  }
               }
            }
         }

         return previousVisibility;
      }
   }

   public static void resetVisibility(@Nullable Object2BooleanMap<ModelPart> previousVisibility) {
      if (previousVisibility != null) {
         ObjectIterator<Entry<ModelPart>> iterator = Object2BooleanMaps.fastIterator(previousVisibility);

         while (iterator.hasNext()) {
            Entry<ModelPart> entry = (Entry<ModelPart>)iterator.next();
            ((ModelPart)entry.getKey()).visible = entry.getBooleanValue();
         }
      }
   }
}
