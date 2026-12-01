package net.neoforged.neoforge.network.configuration;

import java.util.function.Consumer;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.network.ConfigurationTask.Type;
import net.neoforged.neoforge.network.payload.CommonVersionPayload;
import org.jetbrains.annotations.ApiStatus.Internal;

@Internal
public record CommonVersionTask() implements ICustomConfigurationTask {
   public static final Type TYPE = new Type(Identifier.fromNamespaceAndPath("neoforge", "common_version"));

   public Type type() {
      return TYPE;
   }

   @Override
   public void run(Consumer<CustomPacketPayload> sender) {
      sender.accept(new CommonVersionPayload());
   }
}
