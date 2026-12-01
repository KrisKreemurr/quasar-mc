package net.neoforged.neoforge.common.extensions;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.jetbrains.annotations.ApiStatus.OverrideOnly;

public interface IMenuProviderExtension {
   default boolean shouldTriggerClientSideContainerClosingOnOpen() {
      return true;
   }

   default void writeClientSideData(ServerPlayer player, AbstractContainerMenu menu, RegistryFriendlyByteBuf buffer) {
      this.writeClientSideData(menu, buffer);
   }

   @OverrideOnly
   default void writeClientSideData(AbstractContainerMenu menu, RegistryFriendlyByteBuf buffer) {
   }
}
