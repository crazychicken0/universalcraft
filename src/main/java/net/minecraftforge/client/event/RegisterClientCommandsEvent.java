package net.minecraftforge.client.event;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraftforge.eventbus.api.Event;

/**
 * Posted on MinecraftForge.EVENT_BUS when the client builds its commands, as Forge did each time the server sent its
 * command tree: here from Fabric API's ClientCommandRegistrationCallback, which is called at the same point. The
 * dispatcher is a fresh one over CommandSourceStack, as with Forge; once the event is done, ClientCommands copies its
 * tree into Fabric API's client dispatcher, whose commands are run with a client command source like Forge's.
 */
public class RegisterClientCommandsEvent extends Event {
    private final CommandDispatcher<CommandSourceStack> dispatcher;
    private final CommandBuildContext context;

    public RegisterClientCommandsEvent(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext context) {
        this.dispatcher = dispatcher;
        this.context = context;
    }

    public CommandDispatcher<CommandSourceStack> getDispatcher() {
        return dispatcher;
    }

    public CommandBuildContext getBuildContext() {
        return context;
    }
}
