package net.neoforged.neoforge.common.extensions;

import com.mojang.authlib.GameProfile;
import java.util.Optional;

public interface ICommandSourceExtension {
   default Optional<GameProfile> getGameProfile() {
      return Optional.empty();
   }
}
