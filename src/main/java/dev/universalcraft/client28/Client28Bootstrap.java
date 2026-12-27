package dev.universalcraft.client28;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;

/** Forge's client commands (see {@link ClientCommands}): RegisterClientCommandsEvent each time the client builds them. */
public final class Client28Bootstrap implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientCommandRegistrationCallback.EVENT.register(ClientCommands::register);
    }
}
