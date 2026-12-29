package dev.universalcraft.legacy.game;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;

/** The player field of 1.12.2's server packet handler. */
public final class LNet {
    public static ServerPlayer field_147369_b(ServerGamePacketListenerImpl handler) {
        return handler.player;
    }
}