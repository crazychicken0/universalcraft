package dev.universalcraft.join;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientConfigurationNetworking;

/** Answers a server's {@link JoinCheck}. */
public final class JoinCheckClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientConfigurationNetworking.registerGlobalReceiver(JoinCheck.Hello.TYPE,
                (server, context) -> context.responseSender().sendPacket(JoinCheck.own()));
    }
}
