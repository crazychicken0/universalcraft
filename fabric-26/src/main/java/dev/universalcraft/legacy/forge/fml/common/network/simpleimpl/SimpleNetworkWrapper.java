package dev.universalcraft.legacy.forge.fml.common.network.simpleimpl;

import dev.universalcraft.legacy.Net;
import dev.universalcraft.legacy.forge.fml.common.network.NetworkRegistry;
import dev.universalcraft.legacy.forge.fml.relauncher.Side;
import net.minecraft.server.level.ServerPlayer;

/** A mod's channel, carried by {@link Net}. */
public class SimpleNetworkWrapper {
    private final String channel;

    public SimpleNetworkWrapper(String channel) {
        this.channel = channel;
    }

    /** {@code side} is the side that receives. */
    public void registerMessage(Class<?> handler, Class<?> message, int id, Side side) {
        Net.register(channel, id, side, handler, message);
    }

    public void sendToServer(IMessage message) {
        Net.toServer(channel, message);
    }

    public void sendTo(IMessage message, ServerPlayer player) {
        Net.toPlayer(channel, message, player);
    }

    public void sendToAll(IMessage message) {
        Net.around(channel, message, null);
    }

    public void sendToAllAround(IMessage message, NetworkRegistry.TargetPoint point) {
        Net.around(channel, message, point);
    }
}
