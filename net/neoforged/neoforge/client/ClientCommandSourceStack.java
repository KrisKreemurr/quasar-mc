package net.neoforged.neoforge.client;

import java.util.Collection;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.Scoreboard;
import org.jspecify.annotations.Nullable;

public class ClientCommandSourceStack extends CommandSourceStack {
   public ClientCommandSourceStack(CommandSource source, Vec3 position, Vec2 rotation, PermissionSet permissions, Entity executing) {
      super(source, position, rotation, null, permissions, null, executing);
   }

   private ClientPacketListener connection() {
      return Minecraft.getInstance().getConnection();
   }

   public void sendSuccess(Supplier<Component> message, boolean sendToAdmins) {
      super.sendSuccess(message, false);
   }

   public Collection<String> getAllTeams() {
      return this.getScoreboard().getTeamNames();
   }

   public Collection<String> getOnlinePlayerNames() {
      return this.connection().getOnlinePlayers().stream().map(player -> player.getProfile().name()).collect(Collectors.toList());
   }

   public Set<ResourceKey<Level>> levels() {
      return this.connection().levels();
   }

   public RegistryAccess registryAccess() {
      return this.connection().registryAccess();
   }

   public FeatureFlagSet enabledFeatures() {
      return this.connection().enabledFeatures();
   }

   public Scoreboard getScoreboard() {
      return this.connection().scoreboard();
   }

   @Nullable
   public AdvancementHolder getAdvancement(Identifier id) {
      return this.connection().getAdvancements().get(id);
   }

   public Level getUnsidedLevel() {
      return this.connection().getLevel();
   }

   public MinecraftServer getServer() {
      throw new UnsupportedOperationException("Attempted to get server in client command");
   }

   public ServerLevel getLevel() {
      throw new UnsupportedOperationException("Attempted to get server level in client command");
   }
}
