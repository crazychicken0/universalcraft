package net.minecraftforge.event;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraftforge.eventbus.api.Event;

/**
 * Forge's event to add commands to the server's dispatcher, after the game's own (Forge posts it in the Commands
 * constructor; here from Fabric API's CommandRegistrationCallback, called at the same point: Tinkers10Bootstrap).
 */
public class RegisterCommandsEvent extends Event {
    private final CommandDispatcher<CommandSourceStack> dispatcher;
    private final Commands.CommandSelection environment;
    private final CommandBuildContext context;

    public RegisterCommandsEvent(CommandDispatcher<CommandSourceStack> dispatcher, Commands.CommandSelection environment, CommandBuildContext context) {
        this.dispatcher = dispatcher;
        this.environment = environment;
        this.context = context;
    }

    public CommandDispatcher<CommandSourceStack> getDispatcher() { return dispatcher; }
    public Commands.CommandSelection getCommandSelection() { return environment; }
    public CommandBuildContext getBuildContext() { return context; }
}