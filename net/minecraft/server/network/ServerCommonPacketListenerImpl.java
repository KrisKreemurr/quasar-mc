package net.minecraft.server.network;

import com.mojang.authlib.GameProfile;
import com.mojang.logging.LogUtils;
import io.netty.channel.ChannelFutureListener;
import java.util.Set;
import net.minecraft.CrashReport;
import net.minecraft.CrashReportCategory;
import net.minecraft.ReportedException;
import net.minecraft.network.Connection;
import net.minecraft.network.DisconnectionDetails;
import net.minecraft.network.PacketProcessor;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketUtils;
import net.minecraft.network.protocol.common.ClientboundDisconnectPacket;
import net.minecraft.network.protocol.common.ClientboundKeepAlivePacket;
import net.minecraft.network.protocol.common.ServerCommonPacketListener;
import net.minecraft.network.protocol.common.ServerboundCustomClickActionPacket;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.ServerboundKeepAlivePacket;
import net.minecraft.network.protocol.common.ServerboundPongPacket;
import net.minecraft.network.protocol.common.ServerboundResourcePackPacket;
import net.minecraft.network.protocol.cookie.ServerboundCookieResponsePacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.players.NameAndId;
import net.minecraft.util.Util;
import net.minecraft.util.VisibleForDebug;
import net.minecraft.util.profiling.Profiler;
import net.neoforged.neoforge.network.connection.ConnectionType;
import net.neoforged.neoforge.network.payload.CommonRegisterPayload;
import net.neoforged.neoforge.network.payload.CommonVersionPayload;
import net.neoforged.neoforge.network.payload.MinecraftRegisterPayload;
import net.neoforged.neoforge.network.payload.MinecraftUnregisterPayload;
import net.neoforged.neoforge.network.registration.NetworkRegistry;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

public abstract class ServerCommonPacketListenerImpl implements ServerCommonPacketListener {
   private static final Logger LOGGER = LogUtils.getLogger();
   public static final int LATENCY_CHECK_INTERVAL = 15000;
   private static final int CLOSED_LISTENER_TIMEOUT = 15000;
   private static final Component TIMEOUT_DISCONNECTION_MESSAGE = Component.translatable("disconnect.timeout");
   static final Component DISCONNECT_UNEXPECTED_QUERY = Component.translatable("multiplayer.disconnect.unexpected_query_response");
   protected final MinecraftServer server;
   protected final Connection connection;
   private final boolean transferred;
   private long keepAliveTime;
   private boolean keepAlivePending;
   private long keepAliveChallenge;
   private long closedListenerTime;
   private boolean closed = false;
   private int latency;
   private volatile boolean suspendFlushingOnServerThread = false;
   protected ConnectionType connectionType;

   public ServerCommonPacketListenerImpl(MinecraftServer server, Connection connection, CommonListenerCookie cookie) {
      this.server = server;
      this.connection = connection;
      this.keepAliveTime = Util.getMillis();
      this.latency = cookie.latency();
      this.transferred = cookie.transferred();
      this.connectionType = cookie.connectionType();
   }

   private void close() {
      if (!this.closed) {
         this.closedListenerTime = Util.getMillis();
         this.closed = true;
      }
   }

   @Override
   public void onDisconnect(DisconnectionDetails details) {
      if (this.isSingleplayerOwner()) {
         LOGGER.info("Stopping singleplayer server as player logged out");
         this.server.halt(false);
      }
   }

   @Override
   public void onPacketError(Packet packet, Exception e) throws ReportedException {
      ServerCommonPacketListener.super.onPacketError(packet, e);
      this.server.reportPacketHandlingException(e, packet.type());
   }

   @Override
   public void handleKeepAlive(ServerboundKeepAlivePacket packet) {
      if (this.keepAlivePending && packet.getId() == this.keepAliveChallenge) {
         int time = (int)(Util.getMillis() - this.keepAliveTime);
         this.latency = (this.latency * 3 + time) / 4;
         this.keepAlivePending = false;
      } else if (!this.isSingleplayerOwner()) {
         this.disconnect(TIMEOUT_DISCONNECTION_MESSAGE);
      }
   }

   @Override
   public void handlePong(ServerboundPongPacket serverboundPongPacket) {
   }

   @Override
   public void handleCustomPayload(ServerboundCustomPayloadPacket packet) {
      switch (packet.payload()) {
         case MinecraftRegisterPayload var4:
            MinecraftRegisterPayload var16 = var4;

            try {
               var17 = var16.newChannels();
            } catch (Throwable var11) {
               throw new MatchException(var11.toString(), var11);
            }

            Set var12 = var17;
            NetworkRegistry.onMinecraftRegister(this.getConnection(), var12);
            return;
         case MinecraftUnregisterPayload var6:
            MinecraftUnregisterPayload var14 = var6;

            try {
               var15 = var14.forgottenChannels();
            } catch (Throwable var10) {
               throw new MatchException(var10.toString(), var10);
            }

            Set var13 = var15;
            NetworkRegistry.onMinecraftUnregister(this.getConnection(), var13);
            return;
         case CommonVersionPayload commonVersionPayload:
            NetworkRegistry.checkCommonVersion(this, commonVersionPayload);
            return;
         case CommonRegisterPayload commonRegisterPayload:
            NetworkRegistry.onCommonRegister(this, commonRegisterPayload);
            return;
         default:
            if (NetworkRegistry.isModdedPayload(packet.payload())) {
               NetworkRegistry.handleModdedPayload(this, packet);
            }
      }
   }

   @Override
   public void handleCustomClickAction(ServerboundCustomClickActionPacket packet) {
      PacketUtils.ensureRunningOnSameThread(packet, this, this.server.packetProcessor());
      this.server
         .handleCustomClickAction(
            packet.id(),
            packet.payload(),
            this instanceof ServerGamePacketListenerImpl gamePacketListener ? gamePacketListener.getPlayer() : null,
            this.playerProfile()
         );
   }

   @Override
   public void handleResourcePackResponse(ServerboundResourcePackPacket packet) {
      PacketUtils.ensureRunningOnSameThread(packet, this, this.server.packetProcessor());
      if (packet.action() == ServerboundResourcePackPacket.Action.DECLINED && this.server.isResourcePackRequired()) {
         LOGGER.info("Disconnecting {} due to resource pack {} rejection", this.playerProfile().name(), packet.id());
         this.disconnect(Component.translatable("multiplayer.requiredTexturePrompt.disconnect"));
      }
   }

   @Override
   public void handleCookieResponse(ServerboundCookieResponsePacket packet) {
      this.disconnect(DISCONNECT_UNEXPECTED_QUERY);
   }

   protected void keepConnectionAlive() {
      Profiler.get().push("keepAlive");
      long now = Util.getMillis();
      if (!this.isSingleplayerOwner() && now - this.keepAliveTime >= 15000L) {
         if (this.keepAlivePending) {
            this.disconnect(TIMEOUT_DISCONNECTION_MESSAGE);
         } else if (this.checkIfClosed(now)) {
            this.keepAlivePending = true;
            this.keepAliveTime = now;
            this.keepAliveChallenge = now;
            this.send(new ClientboundKeepAlivePacket(this.keepAliveChallenge));
         }
      }

      Profiler.get().pop();
   }

   private boolean checkIfClosed(long now) {
      if (this.closed) {
         if (now - this.closedListenerTime >= 15000L) {
            this.disconnect(TIMEOUT_DISCONNECTION_MESSAGE);
         }

         return false;
      } else {
         return true;
      }
   }

   public void suspendFlushing() {
      this.suspendFlushingOnServerThread = true;
   }

   public void resumeFlushing() {
      this.suspendFlushingOnServerThread = false;
      this.connection.flushChannel();
   }

   public void send(Packet<?> packet) {
      this.send(packet, null);
   }

   public void send(Packet<?> packet, @Nullable ChannelFutureListener listener) {
      NetworkRegistry.checkPacket(packet, this);
      if (packet.isTerminal()) {
         this.close();
      }

      boolean flush = !this.suspendFlushingOnServerThread || !this.server.isSameThread();

      try {
         this.connection.send(packet, listener, flush);
      } catch (Throwable var7) {
         CrashReport report = CrashReport.forThrowable(var7, "Sending packet");
         CrashReportCategory category = report.addCategory("Packet being sent");
         category.setDetail("Packet class", () -> packet.getClass().getCanonicalName());
         throw new ReportedException(report);
      }
   }

   public void disconnect(Component reason) {
      this.disconnect(new DisconnectionDetails(reason));
   }

   public void disconnect(DisconnectionDetails details) {
      this.connection.send(new ClientboundDisconnectPacket(details.reason()), PacketSendListener.thenRun(() -> this.connection.disconnect(details)));
      this.connection.setReadOnly();
      this.server.executeBlocking(this.connection::handleDisconnection);
   }

   protected boolean isSingleplayerOwner() {
      return this.server.isSingleplayerOwner(new NameAndId(this.playerProfile()));
   }

   protected abstract GameProfile playerProfile();

   @VisibleForDebug
   public GameProfile getOwner() {
      return this.playerProfile();
   }

   public int latency() {
      return this.latency;
   }

   @Deprecated
   protected CommonListenerCookie createCookie(ClientInformation clientInformation) {
      return new CommonListenerCookie(this.playerProfile(), this.latency, clientInformation, this.transferred);
   }

   protected CommonListenerCookie createCookie(ClientInformation clientInformation, ConnectionType connectionType) {
      return new CommonListenerCookie(this.playerProfile(), this.latency, clientInformation, this.transferred, connectionType);
   }

   public Connection getConnection() {
      return this.connection;
   }

   public PacketProcessor getPacketProcessor() {
      return this.server.packetProcessor();
   }

   public ConnectionType getConnectionType() {
      return this.connectionType;
   }
}
