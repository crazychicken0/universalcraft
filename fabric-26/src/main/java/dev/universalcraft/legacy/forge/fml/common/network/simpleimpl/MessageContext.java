package dev.universalcraft.legacy.forge.fml.common.network.simpleimpl;

import dev.universalcraft.legacy.forge.fml.relauncher.Side;
import net.minecraft.server.network.ServerGamePacketListenerImpl;

public class MessageContext {
    public Side side;
    private final ServerGamePacketListenerImpl server;

    public MessageContext(Side side, ServerGamePacketListenerImpl server) {
        this.side = side;
        this.server = server;
    }

    public ServerGamePacketListenerImpl getServerHandler() {
        return server;
    }
}
