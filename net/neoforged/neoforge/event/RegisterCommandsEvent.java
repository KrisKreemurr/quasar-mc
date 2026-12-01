package net.neoforged.neoforge.event;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands.CommandSelection;
import net.neoforged.bus.api.Event;

public class RegisterCommandsEvent extends Event {
   private final CommandDispatcher<CommandSourceStack> dispatcher;
   private final CommandSelection environment;
   private final CommandBuildContext context;

   public RegisterCommandsEvent(CommandDispatcher<CommandSourceStack> dispatcher, CommandSelection environment, CommandBuildContext context) {
      this.dispatcher = dispatcher;
      this.environment = environment;
      this.context = context;
   }

   public CommandDispatcher<CommandSourceStack> getDispatcher() {
      return this.dispatcher;
   }

   public CommandSelection getCommandSelection() {
      return this.environment;
   }

   public CommandBuildContext getBuildContext() {
      return this.context;
   }
}
