package io.github.kriskreemurr.quasarmc.quasium.mixin;

import io.github.kriskreemurr.quasarmc.quasium.QuasiumConfig;
import net.minecraft.client.Options;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.client.gui.screens.options.VideoSettingsScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.gui.components.OptionsList;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.layouts.LinearLayout;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.minecraft.client.gui.components.AbstractWidget;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Quasium: turns Video Settings into a Sodium-style screen with pages in a sidebar
 * (General / Quality / Quasium, plus Meshelium and Portals when those mods are installed:
 * they build their rows into this screen's list through their buildEmbeddedPage). Vanilla still builds every option; we only choose which
 * sections land on the current page, so vanilla's own logic (fullscreen modes, graphics
 * warnings, restart notice) keeps working.
 */
@Mixin(VideoSettingsScreen.class)
public abstract class VideoSettingsScreenMixin extends OptionsSubScreen {
    @Unique private static final int PAGE_GENERAL = 0, PAGE_QUALITY = 1, PAGE_QUASIUM = 2,
            PAGE_MESHELIUM = 3, PAGE_PORTALS = 4, PAGE_HORIZONS = 5, PAGE_CREATE = 6, PAGE_FIGURA = 7;
    /** Create's own menu (settings, Ponder, support/report links), moved here from the title and pause screens. */
    @Unique private static final String CREATE_SCREEN = "com.simibubi.create.infrastructure.gui.CreateMainMenuScreen";
    @Unique private static Class<?> quasium$createClass;
    @Unique private static boolean quasium$createLooked;
    @Unique private static final String MESHELIUM_SCREEN = "com.deds.meshelium.gui.MesheliumOptionsScreen";
    @Unique private static final String PORTALS_SCREEN = "qouteall.imm_ptl.core.render.quasar.PortalSettingsScreen";
    @Unique private static final String HORIZONS_PAGE = "com.seibel.distanthorizons.common.wrappers.gui.QuasarVideoPage";
    /** Quasar Figura's avatar graphics page (GPU avatars, update rates); Quasium adds its crowd settings below. */
    @Unique private static final String FIGURA_PAGE = "org.figuramc.figura.quasar.QuasarVideoPage";
    /** Per-tick hook of the embedded page shown (Meshelium's live status line), or null. */
    @Unique private Runnable quasium$ticker;
    @Unique private static final String[] PAGE_KEYS = {
            "quasarmc_quasium.options.page.general",
            "quasarmc_quasium.options.page.quality",
            "quasarmc_quasium.options.page.quasium"};
    /** Page shown; kept while the game runs so reopening lands where you left off. */
    @Unique private static int quasium$page = PAGE_GENERAL;
    /** Vanilla section being built in addOptions: 1 display, 2 quality, 3 preferences. */
    @Unique private int quasium$section;
    @Unique private final List<Button> quasium$tabs = new ArrayList<>();

    @Shadow @Final private LinearLayout header;
    @Shadow private StringWidget restartWarning;

    protected VideoSettingsScreenMixin(Screen lastScreen, Options options, Component title) {
        super(lastScreen, options, title);
    }

    @Unique
    private boolean quasium$sectionShown() {
        return switch (quasium$section) {
            case 1, 3 -> quasium$page == PAGE_GENERAL;
            case 2 -> quasium$page == PAGE_QUALITY;
            default -> true;
        };
    }

    @Inject(method = "addOptions", at = @At("HEAD"))
    private void quasium$startOptions(CallbackInfo ci) {
        quasium$section = 0;
    }

    @Redirect(method = "addOptions", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/OptionsList;addHeader(Lnet/minecraft/network/chat/Component;)V"))
    private void quasium$header(OptionsList list, Component text) {
        quasium$section++;
        if (quasium$sectionShown()) list.addHeader(text);
    }

    @Redirect(method = "addOptions", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/OptionsList;addBig(Lnet/minecraft/client/OptionInstance;)V"))
    private void quasium$big(OptionsList list, OptionInstance<?> option) {
        if (quasium$sectionShown()) list.addBig(option);
    }

    @Redirect(method = "addOptions", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/OptionsList;addSmall([Lnet/minecraft/client/OptionInstance;)V"))
    private void quasium$small(OptionsList list, OptionInstance<?>[] options) {
        if (quasium$sectionShown()) list.addSmall(options);
    }

    @Override
    protected void init() {
        // A mod page left open last time whose mod is gone (or too old to embed): start on General.
        if ((quasium$page == PAGE_MESHELIUM && quasium$embedder(quasium$mesheliumScreen()) == null)
                || (quasium$page == PAGE_PORTALS && quasium$embedder(quasium$portalsScreen()) == null)
                || (quasium$page == PAGE_HORIZONS && quasium$embedder(quasium$horizonsPage()) == null)
                || (quasium$page == PAGE_FIGURA && quasium$embedder(quasium$figuraPage()) == null)) {
            quasium$page = PAGE_GENERAL;
        }
        super.init();
        quasium$tabs.clear();
        for (int i = 0; i < PAGE_KEYS.length; i++) {
            quasium$addTab(i, Component.translatable(PAGE_KEYS[i]));
        }
        quasium$addModTab(PAGE_MESHELIUM, quasium$mesheliumScreen(), "quasarmc_quasium.options.page.meshelium");
        quasium$addModTab(PAGE_HORIZONS, quasium$horizonsPage(), "quasarmc_quasium.options.page.horizons");
        quasium$addModTab(PAGE_PORTALS, quasium$portalsScreen(), "quasarmc_quasium.options.page.portals");
        quasium$addModTab(PAGE_FIGURA, quasium$figuraPage(), "quasarmc_quasium.options.page.figura");
        quasium$addModTab(PAGE_CREATE, quasium$createScreen(), "quasarmc_quasium.options.page.create");
        quasium$layoutSidebar();
    }

    @Unique
    private void quasium$addTab(int page, Component name) {
        Button tab = Button.builder(page == quasium$page ? Component.literal("» ").append(name).append(" «") : name,
                b -> quasium$switchPage(page)).width(100).build();
        quasium$tabs.add(addRenderableWidget(tab));
    }

    /**
     * A tab for another mod's settings: a page of this screen when the mod can build one,
     * otherwise (an older jar) a button that opens the mod's own screen as before.
     */
    @Unique
    private void quasium$addModTab(int page, Class<?> screenClass, String key) {
        if (screenClass == null) return;
        Component name = Component.translatable(key);
        if (quasium$embedder(screenClass) != null) {
            quasium$addTab(page, name);
            return;
        }
        Button tab = Button.builder(name, b -> {
                    try {
                        if (this.list != null) this.list.applyUnsavedChanges();
                        this.minecraft.gui.setScreen((Screen) screenClass.getConstructor(Screen.class).newInstance(this));
                    } catch (Throwable t) {
                        io.github.kriskreemurr.quasarmc.quasium.Quasium.LOGGER.warn("Could not open {}", screenClass.getName(), t);
                    }
                }).width(100).build();
        quasium$tabs.add(addRenderableWidget(tab));
    }

    @Unique private static final java.util.Map<Class<?>, Method> quasium$embedders = new java.util.HashMap<>();

    /** The mod screen's static buildEmbeddedPage(host, header, big, small, rebuild), or null. */
    @Unique
    private static Method quasium$embedder(Class<?> screenClass) {
        if (screenClass == null) return null;
        return quasium$embedders.computeIfAbsent(screenClass, c -> {
            try {
                return c.getMethod("buildEmbeddedPage", Screen.class, Consumer.class, Consumer.class,
                        BiConsumer.class, Runnable.class);
            } catch (Throwable t) {
                return null;
            }
        });
    }

    @Unique
    private static Class<?> quasium$createScreen() {
        if (!quasium$createLooked) {
            quasium$createLooked = true;
            try {
                quasium$createClass = Class.forName(CREATE_SCREEN, false, VideoSettingsScreenMixin.class.getClassLoader());
            } catch (Throwable t) {
                quasium$createClass = null; // Create not installed
            }
        }
        return quasium$createClass;
    }

    @Unique private static Class<?> quasium$portalsClass;
    @Unique private static boolean quasium$portalsLooked;

    @Unique
    private static Class<?> quasium$portalsScreen() {
        if (!quasium$portalsLooked) {
            quasium$portalsLooked = true;
            try {
                quasium$portalsClass = Class.forName(PORTALS_SCREEN, false,
                        VideoSettingsScreenMixin.class.getClassLoader());
            } catch (Throwable t) {
                quasium$portalsClass = null;
            }
        }
        return quasium$portalsClass;
    }

    @Unique private static Class<?> quasium$horizonsClass;
    @Unique private static boolean quasium$horizonsLooked;

    /** Quasar Horizons' page builder (it has no settings screen of its own to fall back to). */
    @Unique
    private static Class<?> quasium$horizonsPage() {
        if (!quasium$horizonsLooked) {
            quasium$horizonsLooked = true;
            try {
                quasium$horizonsClass = Class.forName(HORIZONS_PAGE, false, VideoSettingsScreenMixin.class.getClassLoader());
            } catch (Throwable t) {
                quasium$horizonsClass = null;
            }
        }
        return quasium$horizonsClass;
    }

    @Unique private static Class<?> quasium$figuraClass;
    @Unique private static boolean quasium$figuraLooked;

    @Unique
    private static Class<?> quasium$figuraPage() {
        if (!quasium$figuraLooked) {
            quasium$figuraLooked = true;
            try {
                quasium$figuraClass = Class.forName(FIGURA_PAGE, false, VideoSettingsScreenMixin.class.getClassLoader());
            } catch (Throwable t) {
                quasium$figuraClass = null; // stock Figura or no Figura: no tab
            }
        }
        return quasium$figuraClass;
    }

    @Unique private static Class<?> quasium$mesheliumClass;
    @Unique private static boolean quasium$mesheliumLooked;

    @Unique
    private static Class<?> quasium$mesheliumScreen() {
        if (!quasium$mesheliumLooked) {
            quasium$mesheliumLooked = true;
            try {
                quasium$mesheliumClass = Class.forName(MESHELIUM_SCREEN, false,
                        VideoSettingsScreenMixin.class.getClassLoader());
            } catch (Throwable t) {
                quasium$mesheliumClass = null;
            }
        }
        return quasium$mesheliumClass;
    }

    @Inject(method = "repositionElements", at = @At("TAIL"))
    private void quasium$reposition(CallbackInfo ci) {
        quasium$layoutSidebar();
    }

    /** Sidebar on the left, option list in the space to its right. */
    @Unique
    private void quasium$layoutSidebar() {
        int sideWidth = Math.max(70, Math.min(110, this.width - 330));
        int top = this.layout.getHeaderHeight() + 6;
        for (int i = 0; i < quasium$tabs.size(); i++) {
            Button tab = quasium$tabs.get(i);
            tab.setWidth(sideWidth - 10);
            tab.setX(6);
            tab.setY(top + i * 24);
        }
        if (this.list != null && !quasium$tabs.isEmpty()) {
            this.list.updateSizeAndPosition(this.width - sideWidth, this.layout.getContentHeight(), sideWidth, this.layout.getHeaderHeight());
        }
    }

    @Unique
    private void quasium$switchPage(int page) {
        if (page == quasium$page) return;
        quasium$page = page;
        quasium$rebuildPage();
    }

    @Unique
    private void quasium$rebuildPage() {
        if (this.list != null) this.list.applyUnsavedChanges();
        // same reset vanilla does before rebuilding this screen
        this.layout.removeChildren();
        this.header.removeChildren();
        this.restartWarning = null;
        this.rebuildWidgets();
    }

    /**
     * An embedded page asks for a rebuild from inside a click (a row whose state follows
     * another): do it on the next client task, and only if this screen is still shown.
     */
    @Unique
    private void quasium$requestRebuild() {
        this.minecraft.schedule(() -> {
            if (this.minecraft.gui.screen() != (Object) this) return;
            // keep the scroll position: expanding a section near the bottom must not jump to the top
            double scroll = this.list != null ? this.list.scrollAmount() : 0;
            quasium$rebuildPage();
            if (this.list != null) this.list.setScrollAmount(scroll);
        });
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void quasium$tick(CallbackInfo ci) {
        Runnable ticker = quasium$ticker;
        if (ticker == null) return;
        try {
            ticker.run();
        } catch (Throwable t) {
            quasium$ticker = null;
            io.github.kriskreemurr.quasarmc.quasium.Quasium.LOGGER.warn("Settings page tick failed", t);
        }
    }

    /** Meshelium / Portals: the mod builds its own rows into this list. */
    @Unique
    private void quasium$addModPage(Class<?> screenClass) {
        Method build = quasium$embedder(screenClass);
        if (build == null) return;
        Consumer<Component> header = this.list::addHeader;
        Consumer<AbstractWidget> big = this.list::addBig;
        BiConsumer<AbstractWidget, AbstractWidget> small = this.list::addSmall;
        Runnable rebuild = this::quasium$requestRebuild;
        try {
            quasium$ticker = (Runnable) build.invoke(null, this, header, big, small, rebuild);
        } catch (Throwable t) {
            io.github.kriskreemurr.quasarmc.quasium.Quasium.LOGGER.warn("Could not build the {} page", screenClass.getName(), t);
        }
    }

    @Inject(method = "addOptions", at = @At("TAIL"))
    private void quasium$addOptions(CallbackInfo ci) {
        quasium$ticker = null;
        if (quasium$page == PAGE_MESHELIUM) {
            quasium$addModPage(quasium$mesheliumScreen());
            return;
        }
        if (quasium$page == PAGE_PORTALS) {
            quasium$addModPage(quasium$portalsScreen());
            return;
        }
        if (quasium$page == PAGE_HORIZONS) {
            quasium$addModPage(quasium$horizonsPage());
            return;
        }
        if (quasium$page == PAGE_FIGURA) {
            quasium$addModPage(quasium$figuraPage());
            io.github.kriskreemurr.quasarmc.quasium.client.AvatarCrowdOptions.addRows(this.list::addHeader, this.list::addSmall);
            return;
        }
        if (quasium$page != PAGE_QUASIUM) return;
        this.list.addHeader(Component.translatable("quasarmc_quasium.options.header"));

        Button faceCulling = Button.builder(quasium$faceCullingLabel(), button -> {
                    QuasiumConfig.faceCulling = !QuasiumConfig.faceCulling;
                    QuasiumConfig.save();
                    button.setMessage(quasium$faceCullingLabel());
                })
                .tooltip(Tooltip.create(Component.translatable("quasarmc_quasium.options.face_culling.tooltip")))
                .width(150)
                .build();

        Button panorama = Button.builder(quasium$panoramaLabel(), button -> {
                    QuasiumConfig.lodPanorama = !QuasiumConfig.lodPanorama;
                    QuasiumConfig.save();
                    button.setMessage(quasium$panoramaLabel());
                })
                .tooltip(Tooltip.create(Component.translatable("quasarmc_quasium.options.lod_panorama.tooltip")))
                .width(150)
                .build();
        Button panoramaStart = Button.builder(quasium$panoramaStartLabel(), button -> {
                    int[] starts = QuasiumConfig.PANORAMA_STARTS;
                    int next = starts[0];
                    for (int i = 0; i < starts.length; i++) {
                        if (starts[i] == QuasiumConfig.panoramaStart) {
                            next = starts[(i + 1) % starts.length];
                            break;
                        }
                    }
                    QuasiumConfig.panoramaStart = next;
                    QuasiumConfig.save();
                    button.setMessage(quasium$panoramaStartLabel());
                })
                .tooltip(Tooltip.create(Component.translatable("quasarmc_quasium.options.panorama_start.tooltip")))
                .width(150)
                .build();

        Button entityLod = Button.builder(quasium$entityLodLabel(), button -> {
                    QuasiumConfig.entityLod = !QuasiumConfig.entityLod;
                    QuasiumConfig.save();
                    button.setMessage(quasium$entityLodLabel());
                })
                .tooltip(Tooltip.create(Component.translatable("quasarmc_quasium.options.entity_lod.tooltip")))
                .width(150)
                .build();

        Button smoothLight = Button.builder(quasium$smoothLightLabel(), button -> {
                    QuasiumConfig.smoothEntityLight = !QuasiumConfig.smoothEntityLight;
                    QuasiumConfig.save();
                    button.setMessage(quasium$smoothLightLabel());
                })
                .tooltip(Tooltip.create(Component.translatable("quasarmc_quasium.options.smooth_entity_light.tooltip")))
                .width(150)
                .build();
        Button roundLight = Button.builder(quasium$roundLightLabel(), button -> {
                    QuasiumConfig.roundLight = !QuasiumConfig.roundLight;
                    QuasiumConfig.save();
                    button.setMessage(quasium$roundLightLabel());
                    // rebuild every chunk mesh so the change shows right away
                    net.minecraft.client.Minecraft.getInstance().levelExtractor.allChanged();
                })
                .tooltip(Tooltip.create(Component.translatable("quasarmc_quasium.options.round_light.tooltip")))
                .width(150)
                .build();

        Button dynamicLights = Button.builder(quasium$dynamicLightsLabel(), button -> {
                    QuasiumConfig.dynamicLights = (QuasiumConfig.dynamicLights + 1) % 4;
                    QuasiumConfig.save();
                    button.setMessage(quasium$dynamicLightsLabel());
                })
                .tooltip(Tooltip.create(Component.translatable("quasarmc_quasium.options.dynamic_lights.tooltip")))
                .width(310)
                .build();

        this.list.addSmall(faceCulling, entityLod);
        Button coloredLight = Button.builder(quasium$coloredLightLabel(), button -> {
                    QuasiumConfig.coloredLight = !QuasiumConfig.coloredLight;
                    QuasiumConfig.save();
                    button.setMessage(quasium$coloredLightLabel());
                    io.github.kriskreemurr.quasarmc.quasium.light.ColorBridge.applySetting();
                })
                .tooltip(Tooltip.create(Component.translatable("quasarmc_quasium.options.colored_light.tooltip")))
                .width(150)
                .build();
        dynamicLights.setWidth(150);
        this.list.addSmall(roundLight, smoothLight);
        this.list.addSmall(dynamicLights, coloredLight);
        this.list.addSmall(panorama, panoramaStart);
        Button playerShadows = Button.builder(quasium$playerShadowsLabel(), button -> {
                    QuasiumConfig.playerShadows = !QuasiumConfig.playerShadows;
                    QuasiumConfig.save();
                    button.setMessage(quasium$playerShadowsLabel());
                })
                .tooltip(Tooltip.create(Component.translatable("quasarmc_quasium.options.player_shadows.tooltip")))
                .width(150)
                .build();
        Button blockShadows = Button.builder(quasium$blockShadowsLabel(), button -> {
                    QuasiumConfig.blockShadows = !QuasiumConfig.blockShadows;
                    QuasiumConfig.save();
                    button.setMessage(quasium$blockShadowsLabel());
                })
                .tooltip(Tooltip.create(Component.translatable("quasarmc_quasium.options.block_shadows.tooltip")))
                .width(150)
                .build();
        this.list.addSmall(playerShadows, blockShadows);
        Button smoothCamera = Button.builder(quasium$smoothCameraLabel(), button -> {
                    QuasiumConfig.smoothCamera = (QuasiumConfig.smoothCamera + 1) % 3;
                    QuasiumConfig.save();
                    button.setMessage(quasium$smoothCameraLabel());
                })
                .tooltip(Tooltip.create(Component.translatable("quasarmc_quasium.options.smooth_camera.tooltip")))
                .width(150)
                .build();
        Button shadowDistance = Button.builder(quasium$shadowDistanceLabel(), button -> {
                    int[] d = QuasiumConfig.SHADOW_DISTANCES;
                    int i = 0;
                    while (i < d.length && d[i] != QuasiumConfig.shadowDistance) i++;
                    QuasiumConfig.shadowDistance = d[(i + 1) % d.length];
                    QuasiumConfig.save();
                    button.setMessage(quasium$shadowDistanceLabel());
                })
                .tooltip(Tooltip.create(Component.translatable("quasarmc_quasium.options.shadow_distance.tooltip")))
                .width(150)
                .build();
        // block shadows draw the terrain from the sun with Quasar Meshelium: grayed (with the reason) on GPUs
        // where Meshelium can't run, instead of a switch that silently does nothing
        if (io.github.kriskreemurr.quasarmc.quasium.light.VanillaColorLight.vanillaTerrain()) {
            Tooltip needs = Tooltip.create(Component.translatable("quasarmc_quasium.options.needs_mesh_shaders"));
            blockShadows.active = false;
            blockShadows.setTooltip(needs);
            shadowDistance.active = false;
            shadowDistance.setTooltip(needs);
        }
        Button entityShadows = Button.builder(quasium$entityShadowsLabel(), button -> {
                    QuasiumConfig.entityShadows = !QuasiumConfig.entityShadows;
                    QuasiumConfig.save();
                    button.setMessage(quasium$entityShadowsLabel());
                })
                .tooltip(Tooltip.create(Component.translatable("quasarmc_quasium.options.entity_shadows.tooltip")))
                .width(150)
                .build();
        this.list.addSmall(entityShadows, shadowDistance);
        Button shadowMethod = Button.builder(quasium$shadowMethodLabel(), button -> {
                    QuasiumConfig.litShadows = !QuasiumConfig.litShadows;
                    QuasiumConfig.save();
                    button.setMessage(quasium$shadowMethodLabel());
                })
                .tooltip(Tooltip.create(Component.literal("Classic: shadows darken the finished picture. Lit (experimental): "
                        + "terrain checks the shadow maps while it is drawn, and only the sunlight dims, so torches stay lit "
                        + "in shade. Players, mobs and block entities are still shaded the Classic way for now.")))
                .width(150)
                .build();
        if (io.github.kriskreemurr.quasarmc.quasium.light.VanillaColorLight.vanillaTerrain()) {
            shadowMethod.active = false;
            shadowMethod.setTooltip(Tooltip.create(Component.translatable("quasarmc_quasium.options.needs_mesh_shaders")));
        }
        this.list.addSmall(shadowMethod, smoothCamera);
        Button frameGen = Button.builder(quasium$frameGenLabel(), button -> {
                    QuasiumConfig.frameGen = (QuasiumConfig.frameGen + 1) % 4;
                    QuasiumConfig.save();
                    button.setMessage(quasium$frameGenLabel());
                })
                .tooltip(Tooltip.create(Component.translatable("quasarmc_quasium.options.frame_gen.tooltip")))
                .width(150)
                .build();
        Button characterShadows = Button.builder(quasium$characterShadowLabel(), button -> {
                    // character-shadows-off-1: Off -> 512 -> 1024 -> 2048 -> Off
                    int[] sizes = QuasiumConfig.CHARACTER_SHADOW_SIZES;
                    if (!QuasiumConfig.characterShadows) {
                        QuasiumConfig.characterShadows = true;
                        QuasiumConfig.characterShadowSize = sizes[0];
                    } else if (QuasiumConfig.characterShadowSize >= sizes[sizes.length - 1]) {
                        QuasiumConfig.characterShadows = false;
                    } else {
                        int next = sizes[0];
                        for (int k = 0; k < sizes.length; k++)
                            if (sizes[k] == QuasiumConfig.characterShadowSize) next = sizes[(k + 1) % sizes.length];
                        QuasiumConfig.characterShadowSize = next;
                    }
                    QuasiumConfig.save();
                    button.setMessage(quasium$characterShadowLabel());
                })
                .tooltip(Tooltip.create(Component.literal("Sharpness of the shadow map that follows each nearby player "
                        + "(up to 4): the shadows a body casts on itself and on other players. Higher keeps small parts "
                        + "steadier and costs more GPU time with several players near. Off: bodies get no self-shadows "
                        + "(they are still shaded by terrain and still cast shadows on the world).")))
                .width(150)
                .build();
        this.list.addSmall(frameGen, characterShadows);
        Button selfShadows = Button.builder(quasium$selfShadowLabel(), button -> {
                    QuasiumConfig.characterSelfShadows = !QuasiumConfig.characterSelfShadows;
                    QuasiumConfig.save();
                    button.setMessage(quasium$selfShadowLabel());
                })
                .tooltip(Tooltip.create(Component.literal("A body's shadow on itself: arms on the chest, hair on the back. "
                        + "Off keeps the shadows other players cast on you. Needs Shadow Method: Lit and Character "
                        + "Shadows on.")))
                .width(150)
                .build();
        Button firstPersonBody = Button.builder(quasium$firstPersonLabel(), button -> {
                    QuasiumConfig.firstPersonBody = !QuasiumConfig.firstPersonBody;
                    QuasiumConfig.save();
                    button.setMessage(quasium$firstPersonLabel());
                })
                .tooltip(Tooltip.create(Component.literal(io.github.kriskreemurr.quasarmc.quasium.firstperson.QuasarFirstPerson.otherModLoaded()
                        ? "Off while the FirstPerson mod is installed: remove it to use this."
                        : "In first person, see your whole body (your own arms hold items), lit and shadowed exactly "
                                + "like third person. Off: vanilla's floating hand.")))
                .width(150)
                .build();
        this.list.addSmall(selfShadows, firstPersonBody);
        Button shadowDebug = Button.builder(quasium$shadowDebugLabel(), button -> {
                    QuasiumConfig.shadowDebug = !QuasiumConfig.shadowDebug;
                    button.setMessage(quasium$shadowDebugLabel());
                })
                .tooltip(Tooltip.create(Component.literal("Lit + GPU Avatars only, not saved. Bodies show what shades them: "
                        + "red = players' shadows (your own body included), green = terrain and trees, "
                        + "blue = side turned away from the sun, white = sunlit.")))
                .width(150)
                .build();
        Button ambientOcclusion = Button.builder(quasium$aoLabel(), button -> {
                    QuasiumConfig.ambientOcclusion = !QuasiumConfig.ambientOcclusion;
                    QuasiumConfig.save();
                    button.setMessage(quasium$aoLabel());
                })
                .tooltip(Tooltip.create(Component.literal("Creases, corners and tucked-in spots darken, on everything "
                        + "within 64 blocks (avatars, mobs, machines, furniture). Half resolution, main view only.")))
                .width(150)
                .build();
        this.list.addSmall(shadowDebug, ambientOcclusion);

        this.list.addHeader(Component.translatable("quasarmc_quasium.options.color_header"));
        var saturation = new io.github.kriskreemurr.quasarmc.quasium.client.QuasiumSlider(150, "quasarmc_quasium.options.saturation", 0, 200,
                () -> QuasiumConfig.saturation, v -> { QuasiumConfig.saturation = v; quasium$gradeChanged(); });
        saturation.setTooltip(Tooltip.create(Component.translatable("quasarmc_quasium.options.saturation.tooltip")));
        var contrast = new io.github.kriskreemurr.quasarmc.quasium.client.QuasiumSlider(150, "quasarmc_quasium.options.contrast", 50, 150,
                () -> QuasiumConfig.contrast, v -> { QuasiumConfig.contrast = v; quasium$gradeChanged(); });
        contrast.setTooltip(Tooltip.create(Component.translatable("quasarmc_quasium.options.contrast.tooltip")));
        var whiteness = new io.github.kriskreemurr.quasarmc.quasium.client.QuasiumSlider(150, "quasarmc_quasium.options.whiteness", 0, 100,
                () -> QuasiumConfig.whiteness, v -> { QuasiumConfig.whiteness = v; quasium$gradeChanged(); });
        whiteness.setTooltip(Tooltip.create(Component.translatable("quasarmc_quasium.options.whiteness.tooltip")));
        Button reset = Button.builder(Component.translatable("quasarmc_quasium.options.color_reset"), button -> {
                    QuasiumConfig.saturation = 150;
                    QuasiumConfig.contrast = 100;
                    QuasiumConfig.whiteness = 40;
                    quasium$gradeChanged();
                    this.rebuildWidgets();
                })
                .width(150)
                .build();
        this.list.addSmall(saturation, contrast);
        this.list.addSmall(whiteness, reset);
    }

    @Unique
    private static void quasium$gradeChanged() {
        QuasiumConfig.save();
        io.github.kriskreemurr.quasarmc.quasium.client.ColorGrade.update();
    }

    @Unique
    private static Component quasium$panoramaLabel() {
        return CommonComponents.optionNameValue(
                Component.translatable("quasarmc_quasium.options.lod_panorama"),
                QuasiumConfig.lodPanorama ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF);
    }

    @Unique
    private static Component quasium$panoramaStartLabel() {
        return CommonComponents.optionNameValue(
                Component.translatable("quasarmc_quasium.options.panorama_start"),
                Component.translatable("quasarmc_quasium.options.blocks", QuasiumConfig.panoramaStart));
    }

    @Unique
    private static Component quasium$smoothCameraLabel() {
        String[] keys = {"options.off", "quasarmc_quasium.options.smooth_camera.snappy",
                "quasarmc_quasium.options.smooth_camera.smooth"};
        return CommonComponents.optionNameValue(Component.translatable("quasarmc_quasium.options.smooth_camera"),
                Component.translatable(keys[QuasiumConfig.smoothCamera]));
    }

    @Unique
    private static Component quasium$shadowDistanceLabel() {
        return CommonComponents.optionNameValue(Component.translatable("quasarmc_quasium.options.shadow_distance"),
                Component.translatable("quasarmc_quasium.options.shadow_distance.chunks", QuasiumConfig.shadowDistance));
    }

    @Unique
    private static Component quasium$frameGenLabel() {
        int f = QuasiumConfig.frameGen;
        Component value = f == 0 ? CommonComponents.OPTION_OFF : Component.literal((f + 1) + "x");
        if (f > 0 && !io.github.kriskreemurr.quasarmc.quasium.framegen.FrameGenNative.running()) {
            value = Component.translatable("quasarmc_quasium.options.frame_gen.restart", value);
        }
        return CommonComponents.optionNameValue(Component.translatable("quasarmc_quasium.options.frame_gen"), value);
    }

    @Unique
    private static Component quasium$entityShadowsLabel() {
        return CommonComponents.optionNameValue(Component.translatable("quasarmc_quasium.options.entity_shadows"),
                QuasiumConfig.entityShadows ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF);
    }

    @Unique
    private static Component quasium$aoLabel() {
        return CommonComponents.optionNameValue(Component.literal("Ambient Occlusion"),
                QuasiumConfig.ambientOcclusion ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF);
    }

    @Unique
    private static Component quasium$shadowDebugLabel() {
        return CommonComponents.optionNameValue(Component.literal("Shadow Debug"),
                QuasiumConfig.shadowDebug ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF);
    }

    @Unique
    private static Component quasium$firstPersonLabel() {
        return CommonComponents.optionNameValue(Component.literal("First Person Body"),
                QuasiumConfig.firstPersonBody ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF);
    }

    @Unique
    private static Component quasium$selfShadowLabel() {
        return CommonComponents.optionNameValue(Component.literal("Self Shadows"),
                QuasiumConfig.characterSelfShadows ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF);
    }

    @Unique
    private static Component quasium$characterShadowLabel() {
        return CommonComponents.optionNameValue(Component.literal("Character Shadows"),
                QuasiumConfig.characterShadows ? Component.literal(Integer.toString(QuasiumConfig.characterShadowSize))
                        : CommonComponents.OPTION_OFF);
    }

    @Unique
    private static Component quasium$shadowMethodLabel() {
        return CommonComponents.optionNameValue(Component.literal("Shadow Method"),
                Component.literal(QuasiumConfig.litShadows ? "Lit" : "Classic"));
    }

    @Unique
    private static Component quasium$blockShadowsLabel() {
        return CommonComponents.optionNameValue(Component.translatable("quasarmc_quasium.options.block_shadows"),
                QuasiumConfig.blockShadows ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF);
    }

    @Unique
    private static Component quasium$playerShadowsLabel() {
        Component value = QuasiumConfig.playerShadows ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF;
        return CommonComponents.optionNameValue(Component.translatable("quasarmc_quasium.options.player_shadows"), value);
    }

    @Unique
    private static Component quasium$entityLodLabel() {
        return CommonComponents.optionNameValue(
                Component.translatable("quasarmc_quasium.options.entity_lod"),
                QuasiumConfig.entityLod ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF);
    }

    @Unique
    private static Component quasium$coloredLightLabel() {
        return CommonComponents.optionNameValue(
                Component.translatable("quasarmc_quasium.options.colored_light"),
                QuasiumConfig.coloredLight ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF);
    }

    @Unique
    private static Component quasium$dynamicLightsLabel() {
        String[] keys = {"options.off", "quasarmc_quasium.options.dynamic_lights.eco",
                "quasarmc_quasium.options.dynamic_lights.balanced", "quasarmc_quasium.options.dynamic_lights.smooth"};
        return CommonComponents.optionNameValue(
                Component.translatable("quasarmc_quasium.options.dynamic_lights"),
                Component.translatable(keys[QuasiumConfig.dynamicLights]));
    }

    @Unique
    private static Component quasium$roundLightLabel() {
        return CommonComponents.optionNameValue(
                Component.translatable("quasarmc_quasium.options.round_light"),
                QuasiumConfig.roundLight ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF);
    }

    @Unique
    private static Component quasium$smoothLightLabel() {
        return CommonComponents.optionNameValue(
                Component.translatable("quasarmc_quasium.options.smooth_entity_light"),
                QuasiumConfig.smoothEntityLight ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF);
    }

    @Unique
    private static Component quasium$faceCullingLabel() {
        return CommonComponents.optionNameValue(
                Component.translatable("quasarmc_quasium.options.face_culling"),
                QuasiumConfig.faceCulling ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF);
    }
}
