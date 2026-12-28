package dev.universalcraft.join;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientConfigurationNetworking;

import java.util.Set;
import java.util.stream.Collectors;

/** Answers a server's {@link JoinCheck}. */
public final class JoinCheckClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientConfigurationNetworking.registerGlobalReceiver(JoinCheck.Hello.TYPE,
                (server, context) -> {
                    Set<String> asked = server.game().mods().stream().map(JoinRules.Mod::id).collect(Collectors.toSet());
                    context.responseSender().sendPacket(new JoinCheck.Hello(JoinCheck.game(mod -> asked.contains(mod.getMetadata().getId()))));
                });
    }
}
