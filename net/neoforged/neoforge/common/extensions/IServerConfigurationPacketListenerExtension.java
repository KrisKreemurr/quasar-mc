package net.neoforged.neoforge.common.extensions;

import net.minecraft.server.network.ConfigurationTask.Type;

public interface IServerConfigurationPacketListenerExtension extends IServerCommonPacketListenerExtension {
   void finishCurrentTask(Type var1);
}
