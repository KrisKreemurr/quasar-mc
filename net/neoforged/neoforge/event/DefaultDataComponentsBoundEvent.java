package net.neoforged.neoforge.event;

import net.neoforged.bus.api.Event;
import org.jetbrains.annotations.ApiStatus.Internal;

public class DefaultDataComponentsBoundEvent extends Event {
   private final DefaultDataComponentsBoundEvent.UpdateCause updateCause;
   private final boolean integratedServer;

   @Internal
   public DefaultDataComponentsBoundEvent(boolean fromClientPacket, boolean isIntegratedServerConnection) {
      this.updateCause = fromClientPacket
         ? DefaultDataComponentsBoundEvent.UpdateCause.CLIENT_PACKET_RECEIVED
         : DefaultDataComponentsBoundEvent.UpdateCause.SERVER_DATA_LOAD;
      this.integratedServer = isIntegratedServerConnection;
   }

   public DefaultDataComponentsBoundEvent.UpdateCause getUpdateCause() {
      return this.updateCause;
   }

   public boolean shouldUpdateStaticData() {
      return this.updateCause == DefaultDataComponentsBoundEvent.UpdateCause.SERVER_DATA_LOAD || !this.integratedServer;
   }

   public static enum UpdateCause {
      SERVER_DATA_LOAD,
      CLIENT_PACKET_RECEIVED;
   }
}
