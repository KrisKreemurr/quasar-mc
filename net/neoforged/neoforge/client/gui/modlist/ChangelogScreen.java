package net.neoforged.neoforge.client.gui.modlist;

import com.mojang.logging.LogUtils;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.Map.Entry;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.FocusableTextWidget;
import net.minecraft.client.gui.components.ScrollableLayout;
import net.minecraft.client.gui.components.FocusableTextWidget.BackgroundFill;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.layouts.LinearLayout.Orientation;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.common.VersionChecker;
import org.apache.maven.artifact.versioning.ComparableVersion;
import org.jetbrains.annotations.ApiStatus.Internal;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

@Internal
class ChangelogScreen extends Screen {
   private static final Logger LOGGER = LogUtils.getLogger();
   @Nullable
   private final Screen lastScreen;
   private final ModDisplayInfo info;
   private final VersionChecker.CheckResult checkResult;
   @Nullable
   private HeaderAndFooterLayout layout;

   protected ChangelogScreen(@Nullable Screen lastScreen, ModDisplayInfo info, VersionChecker.CheckResult checkResult) {
      super(Component.translatable("neoforge.screen.mods.changelog.title", new Object[]{info.displayName()}));
      this.lastScreen = lastScreen;
      this.info = info;
      this.checkResult = checkResult;
   }

   protected void init() {
      super.init();
      this.layout = new HeaderAndFooterLayout(this);
      this.layout.addTitleHeader(Component.translatable("neoforge.screen.mods.changelog.title", new Object[]{this.info.displayName()}), this.font);
      LinearLayout footer = (LinearLayout)this.layout.addToFooter(new LinearLayout(0, 0, Orientation.HORIZONTAL));
      footer.spacing(4).defaultCellSetting().paddingTop(5);
      Button updateSiteButton = (Button)footer.addChild(
         Button.builder(
               Component.translatable("neoforge.screen.mods.changelog.open_site"),
               var1x -> clickUrlAction(this.minecraft, this, URI.create(this.checkResult.url()))
            )
            .build()
      );
      updateSiteButton.active = false;
      if (this.checkResult.url() != null) {
         String rawUrl = this.checkResult.url();

         try {
            new URI(rawUrl);
            updateSiteButton.active = true;
         } catch (URISyntaxException var6) {
            LOGGER.warn("Failed to create update site URI for mod {} update checker: {}", this.info.id(), rawUrl);
         }
      }

      footer.addChild(Button.builder(CommonComponents.GUI_BACK, var1x -> this.onClose()).build());
      LinearLayout body = new LinearLayout(0, 0, Orientation.VERTICAL).spacing(4);
      if (this.checkResult.changes().isEmpty()) {
         body.addChild(
            FocusableTextWidget.builder(Component.translatable("neoforge.screen.mods.changelog.no_changelog").withStyle(ChatFormatting.ITALIC), this.font)
               .alwaysShowBorder(false)
               .backgroundFill(BackgroundFill.NEVER)
               .maxWidth(310)
               .build()
               .setCentered(false)
         );
      } else {
         for (Entry<ComparableVersion, String> updateEntry : this.checkResult.changes().entrySet()) {
            body.addChild(
               FocusableTextWidget.builder(
                     Component.translatable(
                        "neoforge.screen.mods.changelog.entry",
                        new Object[]{
                           Component.literal(updateEntry.getKey().toString()).withStyle(ChatFormatting.BOLD), Component.literal(updateEntry.getValue())
                        }
                     ),
                     this.font
                  )
                  .alwaysShowBorder(false)
                  .backgroundFill(BackgroundFill.NEVER)
                  .maxWidth(310)
                  .build()
                  .setCentered(false)
            );
         }
      }

      ((ScrollableLayout)this.layout.addToContents(new ScrollableLayout(this.minecraft, body, this.layout.getContentHeight()))).setMinWidth(310);
      this.layout.visitWidgets(x$0 -> this.addRenderableWidget(x$0));
      this.repositionElements();
   }

   protected void repositionElements() {
      assert this.layout != null;

      this.layout.arrangeElements();
   }

   public void onClose() {
      this.minecraft.gui.setScreen(this.lastScreen);
   }
}
