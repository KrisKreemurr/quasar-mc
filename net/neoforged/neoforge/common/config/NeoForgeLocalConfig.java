package net.neoforged.neoforge.common.config;

import net.neoforged.neoforge.common.ModConfigSpec;
import org.apache.commons.lang3.tuple.Pair;
import org.jetbrains.annotations.ApiStatus.Internal;

public final class NeoForgeLocalConfig {
   @Internal
   public static final ModConfigSpec SPEC;
   public static final NeoForgeLocalConfig INSTANCE;
   public final ModConfigSpec.BooleanValue attributeAdvancedTooltipDebugInfo;
   public final ModConfigSpec.IntValue splitPacketMaxSizeLimitMb;
   public final ModConfigSpec.IntValue maxAdhocChannelLimit;

   private NeoForgeLocalConfig(ModConfigSpec.Builder builder) {
      this.attributeAdvancedTooltipDebugInfo = builder.comment(
            "Set this to true to enable showing debug information about attributes on an item when advanced tooltips is on."
         )
         .translation("neoforge.configgui.attributeAdvancedTooltipDebugInfo")
         .define("attributeAdvancedTooltipDebugInfo", true);
      this.splitPacketMaxSizeLimitMb = builder.comment("The maximum allowed size of a reassembled split packet; expressed in MBs.")
         .translation("neoforge.configgui.splitPacketMaxSizeLimitMb")
         .defineInRange("splitPacketMaxSizeLimitMb", 128, 1, 2048);
      this.maxAdhocChannelLimit = builder.comment("The maximum number of adhoc channels allowed to be registered.")
         .translation("neoforge.configgui.maxAdhocChannelLimit")
         .defineInRange("maxAdhocChannelLimit", 2048, 1024, 16384);
   }

   static {
      Pair<NeoForgeLocalConfig, ModConfigSpec> specPair = new ModConfigSpec.Builder().configure(NeoForgeLocalConfig::new);
      SPEC = (ModConfigSpec)specPair.getRight();
      INSTANCE = (NeoForgeLocalConfig)specPair.getLeft();
   }
}
