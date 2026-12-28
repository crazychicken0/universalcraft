package dev.universalcraft.legacy.forge.fml.common.network.simpleimpl;

import dev.universalcraft.legacy.Legacy;
import dev.universalcraft.legacy.forge.fml.common.network.NetworkRegistry;
import dev.universalcraft.legacy.forge.fml.relauncher.Side;
import net.minecraft.server.level.ServerPlayer;

/** Messages are not carried yet. */
public class SimpleNetworkWrapper {
    public void registerMessage(Class<?> handler, Class<?> message, int id, Side side) {
    }

    public void sendToServer(IMessage message) {
        Legacy.unsupported("network messages");
    }

    public void sendTo(IMessage message, ServerPlayer player) {
        Legacy.unsupported("network messages");
    }

    public void sendToAllAround(IMessage message, NetworkRegistry.TargetPoint point) {
        Legacy.unsupported("network messages");
    }
}
