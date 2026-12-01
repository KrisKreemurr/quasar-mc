package net.neoforged.neoforge.client.gui.modlist;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.UnmodifiableIterator;
import com.google.common.collect.ImmutableList.Builder;
import com.mojang.blaze3d.Blaze3D;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.logging.LogUtils;
import com.mojang.renderpearl.api.textures.FilterMode;
import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.file.Path;
import java.time.Month;
import java.time.MonthDay;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractStringWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.FocusableTextWidget;
import net.minecraft.client.gui.components.ImageWidget;
import net.minecraft.client.gui.components.LogoRenderer;
import net.minecraft.client.gui.components.MultiLineTextWidget;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.components.ScrollableLayout;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.FocusableTextWidget.BackgroundFill;
import net.minecraft.client.gui.layouts.EqualSpacingLayout;
import net.minecraft.client.gui.layouts.FrameLayout;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.layouts.SpacerElement;
import net.minecraft.client.gui.layouts.GridLayout.RowHelper;
import net.minecraft.client.gui.layouts.LinearLayout.Orientation;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.chat.ClickEvent.CopyToClipboard;
import net.minecraft.network.chat.ClickEvent.OpenFile;
import net.minecraft.network.chat.ClickEvent.OpenUrl;
import net.minecraft.network.chat.HoverEvent.ShowText;
import net.minecraft.network.chat.contents.PlainTextContents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.util.ARGB;
import net.minecraft.util.CommonLinks;
import net.minecraft.util.SpecialDates;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.gui.widget.BackgroundWithPipingWidget;
import net.neoforged.neoforge.client.gui.widget.ResizableTextureImageWidget;
import net.neoforged.neoforge.client.gui.widget.SolidColorWidget;
import net.neoforged.neoforge.common.VersionChecker;
import org.jetbrains.annotations.ApiStatus.Internal;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

@Internal
public class ModListScreen extends Screen {
   private static final Logger LOGGER = LogUtils.getLogger();
   private static final int SIDEBAR_CONTROLS_WIDTH = 150;
   private static final int SIDEBAR_SORT_BUTTON_WIDTH = 50;
   private static final int SIDEBAR_CONTROLS_HEIGHT = 20;
   private static final int SIDEBAR_MODS_LIST_WIDTH = 150;
   static final int INFO_PANEL_WIDTH = 250;
   private static final int INFO_PANEL_FRAME_PADDING = 2;
   static final int ICON_SIZE = 24;
   static final int BANNER_HEIGHT = 50;
   @Nullable
   private final Screen lastScreen;
   private final ImmutableList<ModDisplayInfo> mods;
   private final Path modsFolder;
   private final ConfigurationScreenFactory configFactory;
   private final VersionCheckResultSupplier versionCheck;
   private final List<ModListScreen.ModsList.Entry> allEntries;
   private ModListScreen.SortType currentSort = ModListScreen.SortType.A_TO_Z;
   @Nullable
   private HeaderAndFooterLayout layout;
   @Nullable
   private EqualSpacingLayout fixedSidebarLayout;
   private ModListScreen.ModsList displayList;
   private ModListScreen.ModInfoPanel displayPanel;
   @Nullable
   private EditBox search;
   private static final Comparator<ModListScreen.ModsList.Entry> COMPARATOR_BY_NAME = Comparator.comparing(
      c -> c.displayInfo.displayName().getString().toLowerCase(Locale.ROOT)
   );

   public static ModListScreen create(@Nullable Screen lastScreen) {
      Builder<ModDisplayInfo> mods = ImmutableList.builder();

      for (ModContainer container : ModList.get().getSortedMods()) {
         String modId = container.getModId();
         ModDisplayInfo displayInfo;
         if (!FMLEnvironment.isProduction() && modId.equals("minecraft")) {
            displayInfo = new DefaultModDisplayInfo(container) {
               @Override
               public ImageResource icon() {
                  return ImageResource.packRoot("vanilla", "pack.png");
               }

               @Override
               public ImageResource banner() {
                  return ImageResource.packAsset(LogoRenderer.MINECRAFT_LOGO);
               }

               @Override
               public Component authors() {
                  return Component.literal("Mojang Studios");
               }

               @Override
               public Component license() {
                  return Component.literal("Minecraft EULA").withStyle(style -> style.withUnderlined(true).withClickEvent(new OpenUrl(CommonLinks.EULA)));
               }

               @Override
               public URI displayUrl() {
                  return URI.create("https://minecraft.net");
               }

               @Override
               public URI issuesUrl() {
                  return URI.create("https://bugs.mojang.com");
               }

               @Override
               public Component description() {
                  return Component.empty();
               }
            };
         } else {
            displayInfo = container.getCustomExtension(ModDisplayInfo.class).orElseGet(() -> new DefaultModDisplayInfo(container));
         }

         mods.add(displayInfo);
      }

      return new ModListScreen(lastScreen, mods.build(), FMLPaths.MODSDIR.get(), ConfigurationScreenFactory.DEFAULT, VersionCheckResultSupplier.DEFAULT);
   }

   private ModListScreen(
      @Nullable Screen lastScreen,
      ImmutableList<ModDisplayInfo> mods,
      Path modsFolder,
      ConfigurationScreenFactory configFactory,
      VersionCheckResultSupplier versionCheck
   ) {
      super(Component.translatable("neoforge.screen.mods.title"));
      this.lastScreen = lastScreen;
      this.mods = mods;
      this.modsFolder = modsFolder;
      this.allEntries = new ArrayList<>(mods.size());
      this.configFactory = configFactory;
      this.versionCheck = versionCheck;
   }

   protected void init() {
      super.init();
      this.layout = new HeaderAndFooterLayout(this, 8, 38);
      LinearLayout footer = (LinearLayout)this.layout.addToFooter(new LinearLayout(0, 0, Orientation.HORIZONTAL));
      footer.spacing(4).defaultCellSetting().paddingTop(5);
      footer.addChild(Button.builder(Component.translatable("neoforge.screen.mods.button.open_folder"), var1x -> Blaze3D.openPath(this.modsFolder)).build());
      footer.addChild(Button.builder(CommonComponents.GUI_BACK, var1x -> this.onClose()).build());
      GridLayout contentBase = ((GridLayout)this.layout.addToContents(new GridLayout())).columnSpacing(-3);
      contentBase.defaultCellSetting().alignVerticallyTop().alignHorizontallyCenter().padding(0);
      RowHelper contentBaseHelper = contentBase.createRowHelper(3);
      LinearLayout sidebar = (LinearLayout)contentBaseHelper.addChild(LinearLayout.vertical(), contentBaseHelper.newCellSettings().paddingVertical(-2));
      sidebar.spacing(6).defaultCellSetting().alignVerticallyTop();
      LinearLayout main = (LinearLayout)contentBaseHelper.addChild(LinearLayout.vertical(), 2);
      this.fixedSidebarLayout = (EqualSpacingLayout)sidebar.addChild(
         new EqualSpacingLayout(150, 20, net.minecraft.client.gui.layouts.EqualSpacingLayout.Orientation.HORIZONTAL)
      );
      this.search = (EditBox)this.fixedSidebarLayout.addChild(new EditBox(this.font, 96, 20, Component.translatable("neoforge.screen.mods.search")));
      this.search.setHint(Component.translatable("neoforge.screen.mods.search").withStyle(ChatFormatting.GRAY));
      this.search.setFocused(false);
      this.search.setCanLoseFocus(true);
      this.search.setResponder(var1x -> this.updateModsList());
      this.fixedSidebarLayout
         .addChild(
            CycleButton.builder(ModListScreen.SortType::getName, this.currentSort)
               .displayOnlyValue()
               .withValues(ModListScreen.SortType.values())
               .withTooltip(sort -> Tooltip.create(sort.getHover()))
               .create(0, 0, 50, 20, Component.translatable("neoforge.screen.mods.button.sort"), (var1x, newValue) -> {
                  this.currentSort = newValue;
                  this.updateModsList();
               })
         );
      this.fixedSidebarLayout.arrangeElements();
      this.displayList = (ModListScreen.ModsList)sidebar.addChild(
         new ModListScreen.ModsList(this.layout.getContentHeight() - this.fixedSidebarLayout.getHeight() - 5)
      );
      this.displayPanel = new ModListScreen.ModInfoPanel(250, this.layout.getContentHeight());
      main.addChild(this.displayPanel.getMainLayout());
      this.allEntries.clear();
      UnmodifiableIterator var6 = this.mods.iterator();

      while (var6.hasNext()) {
         ModDisplayInfo mod = (ModDisplayInfo)var6.next();
         this.allEntries.add(this.displayList.new Entry(this.versionCheck.get(mod.id()), mod));
      }

      this.updateModsList();
      this.layout.visitWidgets(x$0 -> this.addRenderableWidget(x$0));
      this.repositionElements();
   }

   protected void repositionElements() {
      assert this.layout != null;

      assert this.displayList != null;

      assert this.displayPanel != null;

      assert this.fixedSidebarLayout != null;

      this.displayPanel.updateHeight(this.layout.getContentHeight());
      this.displayList.updateSizeAndPosition(150, this.layout.getContentHeight() - this.fixedSidebarLayout.getHeight() - 5, 0);
      this.displayPanel.getMainLayout().arrangeElements();
      this.layout.arrangeElements();
      this.displayList.setScrollAmount(this.displayList.scrollAmount());
   }

   public void onClose() {
      TextureManager textureManager = this.minecraft.getTextureManager();

      for (ModListScreen.ModsList.Entry entry : this.allEntries) {
         if (entry.iconData != null) {
            textureManager.release(entry.iconData.sprite);
         }
      }

      assert this.displayPanel != null;

      this.displayPanel.close();
      this.minecraft.gui.setScreen(this.lastScreen);
   }

   private void updateModsList() {
      if (this.displayList != null) {
         ArrayList<ModListScreen.ModsList.Entry> entries = new ArrayList<>(this.allEntries);
         this.currentSort.sort(entries);

         assert this.search != null;

         String filter = this.search.getValue().toLowerCase(Locale.ROOT);
         if (!filter.isEmpty()) {
            entries.removeIf(entry -> !entry.displayInfo.displayName().getString().toLowerCase(Locale.ROOT).contains(filter));
         }

         ModListScreen.ModsList.Entry selected = (ModListScreen.ModsList.Entry)this.displayList.getSelected();
         this.displayList.replaceEntries(entries);
         if (entries.contains(selected)) {
            this.displayList.setSelected(selected);
         } else if (entries.size() == 1) {
            this.displayList.setSelected(entries.getFirst());
         }
      }
   }

   @Nullable
   private ModListScreen.ImageData loadImage(String type, String modId, ImageResource imageResource, final boolean blurred) {
      IoSupplier<InputStream> resource = imageResource.get(this.minecraft.getResourceManager());
      if (resource == null) {
         LOGGER.warn("Failed to find {} resource {} for mod ID {} as it did not exist", new Object[]{type, imageResource, modId});
         return null;
      } else {
         NativeImage image;
         try (InputStream imageStream = (InputStream)resource.get()) {
            image = NativeImage.read(imageStream);
         } catch (IOException var12) {
            LOGGER.warn("Failed to load {} resource {} for mod ID {}", new Object[]{type, imageResource, modId});
            return null;
         }

         TextureManager textureManager = this.minecraft.getTextureManager();
         Identifier sprite = Identifier.fromNamespaceAndPath("neoforge", "mod/" + type + "/" + modId);
         textureManager.register(sprite, new DynamicTexture(sprite::toString, image) {
            {
               Objects.requireNonNull(ModListScreen.this);
            }

            public void upload() {
               this.sampler = RenderSystem.getSamplerCache().getClampToEdge(blurred ? FilterMode.LINEAR : FilterMode.NEAREST);
               super.upload();
            }
         });
         return new ModListScreen.ImageData(sprite, image.getWidth(), image.getHeight());
      }
   }

   private record ImageData(Identifier sprite, int width, int height) {
   }

   private class ModInfoPanel implements Closeable {
      private static final MonthDay APRIL_FOOLS = MonthDay.of(Month.APRIL, 1);
      private static final int MAIN_PADDING = 4;
      private final int width;
      private final ResizableTextureImageWidget bannerWidget;
      private final MultiLineTextWidget displayNameWidget;
      private final MultiLineTextWidget idAndVersionWidget;
      private final MultiLineTextWidget newerVersionWidget;
      private final Button newerVersionButton;
      private final MultiLineTextWidget licenseWidget;
      private final MultiLineTextWidget authorsWidget;
      private final MultiLineTextWidget creditsWidget;
      private final SolidColorWidget separator;
      private final Button homepageButton;
      private final Button issuesButton;
      private final Button configButton;
      private final MultiLineTextWidget descriptionWidget;
      private ModListScreen.ModsList.Entry selected;
      @Nullable
      private ModListScreen.ImageData bannerData;
      @Nullable
      private UnaryOperator<Screen> configScreenFactory;
      private static final int BUTTON_PANEL_HEIGHT = 26;
      private final LinearLayout mainLayout;
      private final FrameLayout contentFrame;
      private final BackgroundWithPipingWidget backgroundWithPipingWidget;
      private final ScrollableLayout scrollableContentContainer;
      private final ImageWidget squirr;

      public ModInfoPanel(int width, int height) {
         Objects.requireNonNull(ModListScreen.this);
         super();
         this.mainLayout = LinearLayout.vertical();
         this.mainLayout.defaultCellSetting().alignHorizontallyCenter();
         this.contentFrame = (FrameLayout)this.mainLayout.addChild(new FrameLayout(width, height - 26));
         LinearLayout contentLayout = new LinearLayout(0, 0, Orientation.VERTICAL);
         this.width = width;
         contentLayout.addChild(SpacerElement.width(width));
         this.bannerWidget = (ResizableTextureImageWidget)contentLayout.addChild(
            new ResizableTextureImageWidget(0, 0, 0, 0, MissingTextureAtlasSprite.getLocation(), 0, 0),
            contentLayout.newCellSettings().paddingTop(2).alignHorizontallyCenter()
         );
         contentLayout.addChild(SpacerElement.height(4));
         this.displayNameWidget = this.buildTextWidget(contentLayout).setCentered(true);
         this.displayNameWidget.setComponentClickHandler(null);
         this.idAndVersionWidget = this.buildTextWidget(contentLayout).setCentered(true);
         this.newerVersionWidget = (MultiLineTextWidget)contentLayout.addChild(
            FocusableTextWidget.builder(Component.empty(), ModListScreen.this.font, 2)
               .alwaysShowBorder(false)
               .backgroundFill(BackgroundFill.NEVER)
               .maxWidth(width)
               .build()
               .setCentered(true),
            contentLayout.newCellSettings().paddingVertical(3)
         );
         this.newerVersionWidget.setComponentClickHandler(this::handleClickEvent);
         this.newerVersionButton = (Button)contentLayout.addChild(Button.builder(Component.translatable("neoforge.screen.mods.button.changelog"), var1 -> {
            if (this.selected != null && this.selected.checkResult != null) {
               this.openChangelogScreen(this.selected.checkResult);
            }
         }).build(), contentLayout.newCellSettings().alignHorizontallyCenter());
         contentLayout.addChild(SpacerElement.height(4));
         this.licenseWidget = this.buildTextWidget(contentLayout);
         this.authorsWidget = this.buildTextWidget(contentLayout);
         this.creditsWidget = this.buildTextWidget(contentLayout);
         this.separator = (SolidColorWidget)contentLayout.addChild(
            new SolidColorWidget(width - 8, 1).setColor(ARGB.opaque(TextColor.GRAY.getValue())).calculateShadow(),
            contentLayout.newCellSettings().paddingVertical(4).alignHorizontallyCenter()
         );
         this.descriptionWidget = this.buildTextWidget(contentLayout);
         this.backgroundWithPipingWidget = (BackgroundWithPipingWidget)this.contentFrame
            .addChild(
               new BackgroundWithPipingWidget(ModListScreen.this.minecraft, 0, 0, 254, height - 26 + 4), this.contentFrame.newChildLayoutSettings().padding(-2)
            );
         this.scrollableContentContainer = (ScrollableLayout)this.contentFrame
            .addChild(
               new ScrollableLayout(ModListScreen.this.minecraft, contentLayout, height - 26), this.contentFrame.newChildLayoutSettings().alignVerticallyTop()
            );
         this.squirr = (ImageWidget)this.contentFrame
            .addChild(
               ImageWidget.texture(32, 30, Identifier.fromNamespaceAndPath("neoforge", "textures/gui/bigsquirr.png"), 32, 30),
               this.contentFrame.newChildLayoutSettings().alignVerticallyBottom().alignHorizontallyRight().paddingRight(16).paddingBottom(-1)
            );
         EqualSpacingLayout buttonsLayout = (EqualSpacingLayout)this.mainLayout
            .addChild(new EqualSpacingLayout(width, 26, net.minecraft.client.gui.layouts.EqualSpacingLayout.Orientation.HORIZONTAL));
         buttonsLayout.defaultChildLayoutSetting().alignVerticallyBottom().paddingHorizontal(-2);
         int buttonSpacing = 3;
         int buttonWidth = width / 3 - 1;
         int buttonHeight = 20;
         this.homepageButton = (Button)buttonsLayout.addChild(Button.builder(Component.translatable("neoforge.screen.mods.button.homepage"), var2 -> {
            if (this.displayInfo().displayUrl() != null) {
               ConfirmLinkScreen.confirmLinkNow(ModListScreen.this, Objects.requireNonNull(this.displayInfo().displayUrl()));
            }
         }).size(buttonWidth, 20).build());
         this.issuesButton = (Button)buttonsLayout.addChild(Button.builder(Component.translatable("neoforge.screen.mods.button.issues"), var2 -> {
            if (this.displayInfo().issuesUrl() != null) {
               ConfirmLinkScreen.confirmLinkNow(ModListScreen.this, Objects.requireNonNull(this.displayInfo().issuesUrl()));
            }
         }).size(buttonWidth, 20).build());
         this.configButton = (Button)buttonsLayout.addChild(Button.builder(Component.translatable("neoforge.screen.mods.button.config"), var2 -> {
            if (this.configScreenFactory != null) {
               ModListScreen.this.minecraft.gui.setScreen(this.configScreenFactory.apply(ModListScreen.this));
            }
         }).size(buttonWidth, 20).build());
         this.reset();
      }

      private MultiLineTextWidget buildTextWidget(LinearLayout layout) {
         MultiLineTextWidget widget = (MultiLineTextWidget)layout.addChild(
            FocusableTextWidget.builder(Component.empty(), ModListScreen.this.font, 2)
               .alwaysShowBorder(false)
               .backgroundFill(BackgroundFill.NEVER)
               .maxWidth(this.width)
               .build()
               .setCentered(false)
         );
         widget.setComponentClickHandler(this::handleClickEvent);
         return widget;
      }

      private void handleClickEvent(Style style) {
         ClickEvent event = style.getClickEvent();
         if (event != null) {
            switch (event) {
               case OpenUrl var5:
                  OpenUrl var15 = var5;

                  try {
                     var16 = var15.uri();
                  } catch (Throwable var12) {
                     throw new MatchException(var12.toString(), var12);
                  }

                  URI var13 = var16;
                  ConfirmLinkScreen.confirmLinkNow(ModListScreen.this, var13);
                  break;
               case OpenFile openFile:
                  Blaze3D.openPath(openFile.file().toPath());
                  break;
               case CopyToClipboard var8:
                  CopyToClipboard var10000 = var8;

                  try {
                     var14 = var10000.value();
                  } catch (Throwable var11) {
                     throw new MatchException(var11.toString(), var11);
                  }

                  String var10 = var14;
                  ModListScreen.this.minecraft.keyboardHandler.setClipboard(var10);
                  break;
               default:
                  ModListScreen.LOGGER.error("Unable to handle click event ‘{}’", event);
            }
         }
      }

      public LinearLayout getMainLayout() {
         return this.mainLayout;
      }

      private ModDisplayInfo displayInfo() {
         return (ModDisplayInfo)(this.selected == null ? BlankModDisplayInfo.INSTANCE : this.selected.displayInfo);
      }

      public void updateHeight(int height) {
         int infoHeight = height - 26;
         this.contentFrame.setMinHeight(infoHeight);
         this.backgroundWithPipingWidget.setHeight(infoHeight);
         this.scrollableContentContainer.setMaxHeight(infoHeight);
      }

      public void updateSelected(ModListScreen.ModsList.Entry newSelected) {
         if (newSelected != this.selected) {
            this.selected = newSelected;
            this.update();

            assert ModListScreen.this.layout != null;

            assert ModListScreen.this.displayPanel != null;

            ModListScreen.this.displayPanel.getMainLayout().arrangeElements();
            ModListScreen.this.layout.arrangeElements();
            ModListScreen.this.repositionElements();
         }
      }

      private void reset() {
         if (this.bannerData != null) {
            TextureManager textureManager = ModListScreen.this.minecraft.getTextureManager();
            textureManager.release(this.bannerData.sprite);
            this.bannerData = null;
         }

         this.bannerWidget.updateResource(MissingTextureAtlasSprite.getLocation(), 0, 0);
         this.hideTextWidget(this.displayNameWidget);
         this.hideTextWidget(this.idAndVersionWidget);
         this.hideTextWidget(this.newerVersionWidget);
         this.newerVersionButton.visible = this.newerVersionButton.active = false;
         this.newerVersionButton.setHeight(0);
         this.hideTextWidget(this.licenseWidget);
         this.hideTextWidget(this.authorsWidget);
         this.hideTextWidget(this.creditsWidget);
         this.homepageButton.active = false;
         this.issuesButton.active = false;
         this.configScreenFactory = null;
         this.configButton.active = false;
         this.separator.visible = false;
         this.hideTextWidget(this.descriptionWidget);
         this.squirr.visible = false;
      }

      private void hideTextWidget(AbstractStringWidget widget) {
         widget.setMessage(Component.empty());
         widget.visible = false;
         widget.setHeight(0);
      }

      public void update() {
         this.reset();
         if (this.selected != null) {
            ModDisplayInfo displayInfo = this.selected.displayInfo;
            ImageResource bannerResource = displayInfo.banner();
            if (bannerResource != null) {
               if (displayInfo.id().equals("minecraft")) {
                  float scaleFactor = Math.min(1.0F, this.width / 256.0F);
                  int bannerWidth = (int)(256.0F * scaleFactor);
                  this.bannerWidget.useMinecraftLogo(bannerWidth);
               } else {
                  this.bannerData = ModListScreen.this.loadImage("banner", displayInfo.id(), bannerResource, false);
                  if (this.bannerData != null) {
                     float widthScaleFactor = (float)this.width / this.bannerData.width();
                     float heightScaleFactor = 50.0F / this.bannerData.height();
                     float scaleFactor = Math.min(widthScaleFactor, heightScaleFactor);
                     int bannerWidth = (int)(this.bannerData.width() * scaleFactor);
                     int bannerHeight = (int)(this.bannerData.height() * scaleFactor);
                     this.bannerWidget.updateResource(this.bannerData.sprite(), bannerWidth, bannerHeight);
                  }
               }
            }

            this.displayNameWidget.setMessage(displayInfo.displayName());
            this.displayNameWidget.visible = true;
            this.idAndVersionWidget
               .setMessage(
                  Component.translatable(
                        "neoforge.screen.mods.info.subtitle",
                        new Object[]{
                           Component.literal(displayInfo.id())
                              .withStyle(
                                 style -> style.withItalic(true)
                                    .withHoverEvent(new ShowText(Component.translatable("neoforge.screen.mods.info.subtitle.modid.click")))
                                    .withClickEvent(new CopyToClipboard(displayInfo.id()))
                              ),
                           Component.literal(displayInfo.version())
                              .withStyle(
                                 style -> style.withHoverEvent(new ShowText(Component.translatable("neoforge.screen.mods.info.subtitle.version.click")))
                                    .withClickEvent(new CopyToClipboard(displayInfo.version()))
                              )
                        }
                     )
                     .withStyle(ChatFormatting.GRAY)
               );
            this.idAndVersionWidget.visible = true;
            VersionChecker.CheckResult checkResult = this.selected.checkResult;
            if (checkResult != null) {
               this.newerVersionWidget
                  .setMessage(
                     Component.translatable(
                           "neoforge.screen.mods.info.update",
                           new Object[]{Component.literal(Objects.toString(checkResult.target())).withStyle(style -> style.withItalic(false))}
                        )
                        .withStyle(style -> style.withItalic(true))
                  );
               this.newerVersionWidget.visible = true;
               this.newerVersionButton.setHeight(20);
               this.newerVersionButton.visible = this.newerVersionButton.active = true;
            }

            this.licenseWidget
               .setMessage(
                  Component.translatable(
                        "neoforge.screen.mods.info.license",
                        new Object[]{displayInfo.license().copy().withStyle(ChatFormatting.WHITE).withStyle(style -> style.withBold(false))}
                     )
                     .withStyle(ChatFormatting.GRAY)
                     .withStyle(style -> style.withBold(true))
               );
            this.licenseWidget.visible = true;
            if (containsText(displayInfo.authors())) {
               this.authorsWidget
                  .setMessage(
                     Component.translatable(
                           "neoforge.screen.mods.info.authors",
                           new Object[]{displayInfo.authors().copy().withStyle(ChatFormatting.WHITE).withStyle(style -> style.withBold(false))}
                        )
                        .withStyle(ChatFormatting.GRAY)
                        .withStyle(style -> style.withBold(true))
                  );
               this.authorsWidget.visible = true;
            }

            if (containsText(displayInfo.credits())) {
               this.creditsWidget
                  .setMessage(
                     Component.translatable(
                           "neoforge.screen.mods.info.credits",
                           new Object[]{displayInfo.credits().copy().withStyle(ChatFormatting.WHITE).withStyle(style -> style.withBold(false))}
                        )
                        .withStyle(ChatFormatting.GRAY)
                        .withStyle(style -> style.withBold(true))
                  );
               this.creditsWidget.visible = true;
            }

            this.homepageButton.active = displayInfo.displayUrl() != null;
            this.issuesButton.active = displayInfo.issuesUrl() != null;
            this.configScreenFactory = ModListScreen.this.configFactory.create(displayInfo);
            this.configButton.active = this.configScreenFactory != null;
            if (containsText(displayInfo.description()) && !displayInfo.description().getString().equals("MISSING DESCRIPTION")) {
               this.separator.visible = true;
               this.descriptionWidget.setMessage(displayInfo.description());
               this.descriptionWidget.visible = true;
            }

            if (displayInfo.id().equals("neoforge") && SpecialDates.dayNow().equals(APRIL_FOOLS)) {
               this.squirr.visible = true;
            }
         }
      }

      private void openChangelogScreen(VersionChecker.CheckResult checkResult) {
         ModListScreen.this.minecraft.gui.setScreen(new ChangelogScreen(ModListScreen.this, this.displayInfo(), checkResult));
      }

      private static boolean containsText(Component component) {
         return !component.getContents().equals(PlainTextContents.EMPTY) && !component.getString().isEmpty();
      }

      @Override
      public void close() {
         this.reset();
      }
   }

   private class ModsList extends ObjectSelectionList<ModListScreen.ModsList.Entry> {
      public ModsList(int height) {
         Objects.requireNonNull(ModListScreen.this);
         super(ModListScreen.this.minecraft, 150, height, 0, 28);
      }

      public void clearEntries() {
         super.clearEntries();
         this.setSelected(null);
      }

      public int getRowLeft() {
         return this.getX() + 3;
      }

      public int getRowWidth() {
         int rowWidth = this.getWidth() - 6;
         if (this.scrollable()) {
            rowWidth -= this.scrollbarWidth();
         }

         return rowWidth;
      }

      protected int scrollBarX() {
         return this.getRight() - this.scrollbarWidth();
      }

      public void setSelected(ModListScreen.ModsList.Entry selectedEntry) {
         super.setSelected(selectedEntry);

         assert ModListScreen.this.displayPanel != null;

         ModListScreen.this.displayPanel.updateSelected(selectedEntry);
         this.refreshScrollAmount();
      }

      class Entry extends net.minecraft.client.gui.components.ObjectSelectionList.Entry<ModListScreen.ModsList.Entry> {
         private static final Identifier UPDATE_INDICATOR_ICON = Identifier.fromNamespaceAndPath("neoforge", "update_indicator");
         @Nullable
         final VersionChecker.CheckResult checkResult;
         final ModDisplayInfo displayInfo;
         @Nullable
         final ModListScreen.ImageData iconData;

         Entry(@Nullable VersionChecker.CheckResult checkResult, ModDisplayInfo displayInfo) {
            Objects.requireNonNull(ModsList.this);
            super();
            this.checkResult = checkResult;
            this.displayInfo = displayInfo;
            if (displayInfo.icon() != null) {
               this.iconData = ModListScreen.this.loadImage("icon", displayInfo.id(), Objects.requireNonNull(displayInfo.icon()), displayInfo.iconBlur());
            } else {
               this.iconData = null;
            }
         }

         public Component getNarration() {
            return Component.translatable(
               "narrator.select",
               new Object[]{
                  Component.translatable("neoforge.screen.mods.list.narration", new Object[]{this.displayInfo.displayName(), this.displayInfo.version()})
               }
            );
         }

         public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float a) {
            int left = this.getContentX();
            int top = this.getContentY();
            int textLeft = left + 2;
            if (this.iconData != null) {
               graphics.blit(this.iconData.sprite, left, top, left + 24, top + 24, 0.0F, 1.0F, 0.0F, 1.0F);
               textLeft += 28;
            }

            int maxTextWidth = ModsList.this.getRowWidth() - textLeft + left - 4;
            if (this.checkResult != null && this.checkResult.status().shouldDraw() && VersionChecker.isEnabled()) {
               graphics.blitSprite(RenderPipelines.GUI_TEXTURED, UPDATE_INDICATOR_ICON, this.getContentRight() - 10, this.getContentYMiddle() - 4, 8, 8);
               maxTextWidth -= 14;
            }

            top += 4;
            Language language = Language.getInstance();
            graphics.text(
               ModListScreen.this.font,
               language.getVisualOrder(ModListScreen.this.font.ellipsize(this.displayInfo.displayName(), maxTextWidth)),
               textLeft,
               top,
               -1
            );
            top += 9;
            graphics.text(
               ModListScreen.this.font,
               language.getVisualOrder(ModListScreen.this.font.ellipsize(Component.literal(this.displayInfo.version()), maxTextWidth)),
               textLeft,
               top,
               -16777216 + TextColor.GRAY.getValue()
            );
         }
      }
   }

   private static enum SortType {
      A_TO_Z("neoforge.screen.mods.sort.a_to_z", list -> list.sort(ModListScreen.COMPARATOR_BY_NAME)),
      Z_TO_A("neoforge.screen.mods.sort.z_to_a", list -> list.sort(ModListScreen.COMPARATOR_BY_NAME.reversed()));

      private final String translationKey;
      private final Consumer<List<ModListScreen.ModsList.Entry>> sorter;

      private SortType(String translationKey, Consumer<List<ModListScreen.ModsList.Entry>> sorter) {
         this.translationKey = translationKey;
         this.sorter = sorter;
      }

      public Component getName() {
         return Component.translatable(this.translationKey);
      }

      public Component getHover() {
         return Component.translatable(this.translationKey + ".hover");
      }

      public void sort(List<ModListScreen.ModsList.Entry> list) {
         this.sorter.accept(list);
      }
   }
}
