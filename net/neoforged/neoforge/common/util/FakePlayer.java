package net.neoforged.neoforge.common.util;

import com.mojang.authlib.GameProfile;
import com.mojang.datafixers.DataFixer;
import io.netty.channel.ChannelFutureListener;
import java.nio.file.Path;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.network.Connection;
import net.minecraft.network.DisconnectionDetails;
import net.minecraft.network.PacketListener;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.network.chat.ChatType.Bound;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.ServerboundClientInformationPacket;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.ServerboundKeepAlivePacket;
import net.minecraft.network.protocol.common.ServerboundResourcePackPacket;
import net.minecraft.network.protocol.game.ServerboundAcceptTeleportationPacket;
import net.minecraft.network.protocol.game.ServerboundBlockEntityTagQueryPacket;
import net.minecraft.network.protocol.game.ServerboundChangeDifficultyPacket;
import net.minecraft.network.protocol.game.ServerboundChatAckPacket;
import net.minecraft.network.protocol.game.ServerboundChatCommandPacket;
import net.minecraft.network.protocol.game.ServerboundChatPacket;
import net.minecraft.network.protocol.game.ServerboundChatSessionUpdatePacket;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import net.minecraft.network.protocol.game.ServerboundCommandSuggestionPacket;
import net.minecraft.network.protocol.game.ServerboundContainerButtonClickPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.network.protocol.game.ServerboundEditBookPacket;
import net.minecraft.network.protocol.game.ServerboundEntityTagQueryPacket;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundJigsawGeneratePacket;
import net.minecraft.network.protocol.game.ServerboundLockDifficultyPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundMoveVehiclePacket;
import net.minecraft.network.protocol.game.ServerboundPaddleBoatPacket;
import net.minecraft.network.protocol.game.ServerboundPlaceRecipePacket;
import net.minecraft.network.protocol.game.ServerboundPlayerAbilitiesPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;
import net.minecraft.network.protocol.game.ServerboundPunchPacket;
import net.minecraft.network.protocol.game.ServerboundRecipeBookChangeSettingsPacket;
import net.minecraft.network.protocol.game.ServerboundRecipeBookSeenRecipePacket;
import net.minecraft.network.protocol.game.ServerboundRenameItemPacket;
import net.minecraft.network.protocol.game.ServerboundSeenAdvancementsPacket;
import net.minecraft.network.protocol.game.ServerboundSelectTradePacket;
import net.minecraft.network.protocol.game.ServerboundSetBeaconPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.network.protocol.game.ServerboundSetCommandBlockPacket;
import net.minecraft.network.protocol.game.ServerboundSetCommandMinecartPacket;
import net.minecraft.network.protocol.game.ServerboundSetCreativeModeSlotPacket;
import net.minecraft.network.protocol.game.ServerboundSetJigsawBlockPacket;
import net.minecraft.network.protocol.game.ServerboundSetStructureBlockPacket;
import net.minecraft.network.protocol.game.ServerboundSignUpdatePacket;
import net.minecraft.network.protocol.game.ServerboundTeleportToEntityPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.ServerAdvancementManager;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.server.players.PlayerList;
import net.minecraft.stats.Stat;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.PositionMoveRotation;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

public class FakePlayer extends ServerPlayer {
   public FakePlayer(ServerLevel level, GameProfile name) {
      super(level.getServer(), level, name, ClientInformation.createDefault());
      this.connection = new FakePlayer.FakePlayerNetHandler(level.getServer(), this);
      this.setPermanentlyInvulnerable(true);
   }

   public void sendSystemMessage(Component chatComponent, boolean actionBar) {
   }

   public void awardStat(Stat<?> stat, int amount) {
   }

   public boolean canHarmPlayer(Player player) {
      return false;
   }

   public void die(DamageSource source) {
   }

   public void tick() {
   }

   public void updateOptions(ClientInformation information) {
   }

   public OptionalInt openMenu(@Nullable MenuProvider menuProvider, @Nullable Consumer<RegistryFriendlyByteBuf> extraDataWriter) {
      return OptionalInt.empty();
   }

   public void openHorseInventory(AbstractHorse horse, Container container) {
   }

   public boolean startRiding(Entity entityToRide, boolean force, boolean sendEventAndTriggers) {
      return false;
   }

   public boolean isFakePlayer() {
      return true;
   }

   private static final class FakeConnection extends Connection {
      public FakeConnection() {
         super(PacketFlow.SERVERBOUND);
      }

      public void setListenerForServerboundHandshake(PacketListener listener) {
      }
   }

   public static class FakePlayerAdvancements extends PlayerAdvancements {
      public FakePlayerAdvancements(DataFixer fixer, PlayerList playerList, ServerAdvancementManager manager, Path path, ServerPlayer player) {
         super(fixer, playerList, manager, path, player);
      }

      protected void load(ServerAdvancementManager manager) {
      }

      public void setPlayer(ServerPlayer player) {
      }

      public void clearTriggers() {
      }

      public void reload(ServerAdvancementManager manager) {
      }

      public void save() {
      }

      public boolean award(AdvancementHolder advancement, String criterion) {
         return false;
      }

      public boolean revoke(AdvancementHolder advancement, String criterion) {
         return false;
      }

      public void flushDirty(ServerPlayer player, boolean showAdvancements) {
      }

      public void setSelectedTab(@Nullable AdvancementHolder advancement) {
      }

      public AdvancementProgress getOrStartProgress(AdvancementHolder advancement) {
         return new AdvancementProgress();
      }
   }

   private static class FakePlayerNetHandler extends ServerGamePacketListenerImpl {
      private static final Connection DUMMY_CONNECTION = new FakePlayer.FakeConnection();

      public FakePlayerNetHandler(MinecraftServer server, ServerPlayer player) {
         super(server, DUMMY_CONNECTION, player, CommonListenerCookie.createInitial(player.getGameProfile(), false));
      }

      public void tick() {
      }

      public void resetPosition() {
      }

      public void disconnect(Component message) {
      }

      public void handlePlayerInput(ServerboundPlayerInputPacket packet) {
      }

      public void handleMoveVehicle(ServerboundMoveVehiclePacket packet) {
      }

      public void handleAcceptTeleportPacket(ServerboundAcceptTeleportationPacket packet) {
      }

      public void handleRecipeBookSeenRecipePacket(ServerboundRecipeBookSeenRecipePacket packet) {
      }

      public void handleRecipeBookChangeSettingsPacket(ServerboundRecipeBookChangeSettingsPacket packet) {
      }

      public void handleSeenAdvancements(ServerboundSeenAdvancementsPacket packet) {
      }

      public void handleCustomCommandSuggestions(ServerboundCommandSuggestionPacket packet) {
      }

      public void handleSetCommandBlock(ServerboundSetCommandBlockPacket packet) {
      }

      public void handleSetCommandMinecart(ServerboundSetCommandMinecartPacket packet) {
      }

      public void handleRenameItem(ServerboundRenameItemPacket packet) {
      }

      public void handleSetBeaconPacket(ServerboundSetBeaconPacket packet) {
      }

      public void handleSetStructureBlock(ServerboundSetStructureBlockPacket packet) {
      }

      public void handleSetJigsawBlock(ServerboundSetJigsawBlockPacket packet) {
      }

      public void handleJigsawGenerate(ServerboundJigsawGeneratePacket packet) {
      }

      public void handleSelectTrade(ServerboundSelectTradePacket packet) {
      }

      public void handleEditBook(ServerboundEditBookPacket packet) {
      }

      public void handleEntityTagQuery(ServerboundEntityTagQueryPacket packet) {
      }

      public void handleBlockEntityTagQuery(ServerboundBlockEntityTagQueryPacket packet) {
      }

      public void handleMovePlayer(ServerboundMovePlayerPacket packet) {
      }

      public void teleport(double x, double y, double z, float yaw, float pitch) {
      }

      public void handlePlayerAction(ServerboundPlayerActionPacket packet) {
      }

      public void handleUseItemOn(ServerboundUseItemOnPacket packet) {
      }

      public void handleUseItem(ServerboundUseItemPacket packet) {
      }

      public void handleTeleportToEntityPacket(ServerboundTeleportToEntityPacket packet) {
      }

      public void handleResourcePackResponse(ServerboundResourcePackPacket packet) {
      }

      public void handlePaddleBoat(ServerboundPaddleBoatPacket packet) {
      }

      public void onDisconnect(DisconnectionDetails details) {
      }

      public void send(Packet<?> packet) {
      }

      public void send(Packet<?> packet, @Nullable ChannelFutureListener sendListener) {
      }

      public void handleSetCarriedItem(ServerboundSetCarriedItemPacket packet) {
      }

      public void handleChat(ServerboundChatPacket packet) {
      }

      public void handlePunch(ServerboundPunchPacket packet) {
      }

      public void handlePlayerCommand(ServerboundPlayerCommandPacket packet) {
      }

      public void handleInteract(ServerboundInteractPacket packet) {
      }

      public void handleClientCommand(ServerboundClientCommandPacket packet) {
      }

      public void handleContainerClose(ServerboundContainerClosePacket packet) {
      }

      public void handleContainerClick(ServerboundContainerClickPacket packet) {
      }

      public void handlePlaceRecipe(ServerboundPlaceRecipePacket packet) {
      }

      public void handleContainerButtonClick(ServerboundContainerButtonClickPacket packet) {
      }

      public void handleSetCreativeModeSlot(ServerboundSetCreativeModeSlotPacket packet) {
      }

      public void handleSignUpdate(ServerboundSignUpdatePacket packet) {
      }

      public void handleKeepAlive(ServerboundKeepAlivePacket packet) {
      }

      public void handleCustomPayload(ServerboundCustomPayloadPacket packet) {
      }

      public void handleClientInformation(ServerboundClientInformationPacket packet) {
      }

      public void handlePlayerAbilities(ServerboundPlayerAbilitiesPacket packet) {
      }

      public void handleChangeDifficulty(ServerboundChangeDifficultyPacket packet) {
      }

      public void handleLockDifficulty(ServerboundLockDifficultyPacket packet) {
      }

      public void teleport(PositionMoveRotation posMoveRot, Set<Relative> relatives) {
      }

      public void ackBlockChangesUpTo(int sequence) {
      }

      public void handleChatCommand(ServerboundChatCommandPacket packet) {
      }

      public void handleChatAck(ServerboundChatAckPacket packet) {
      }

      public void sendPlayerChatMessage(PlayerChatMessage message, Bound boundChatType) {
      }

      public void sendDisguisedChatMessage(Component content, Bound boundChatType) {
      }

      public void handleChatSessionUpdate(ServerboundChatSessionUpdatePacket packet) {
      }

      public boolean hasChannel(Identifier payloadId) {
         return false;
      }
   }
}
