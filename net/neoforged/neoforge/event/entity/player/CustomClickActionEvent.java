package net.neoforged.neoforge.event.entity.player;

import com.mojang.authlib.GameProfile;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.ICancellableEvent;
import org.jetbrains.annotations.ApiStatus.Internal;
import org.jspecify.annotations.Nullable;

public class CustomClickActionEvent extends Event implements ICancellableEvent {
   @Nullable
   private final ServerPlayer player;
   private final GameProfile profile;
   private final Identifier identifier;
   @Nullable
   private final Tag payload;

   @Internal
   public CustomClickActionEvent(@Nullable ServerPlayer player, GameProfile profile, Identifier identifier, @Nullable Tag payload) {
      this.player = player;
      this.profile = profile;
      this.identifier = identifier;
      this.payload = payload;
   }

   @Nullable
   public ServerPlayer getPlayer() {
      return this.player;
   }

   public GameProfile getProfile() {
      return this.profile;
   }

   public Identifier getIdentifier() {
      return this.identifier;
   }

   @Nullable
   public Tag getPayload() {
      return this.payload;
   }
}
