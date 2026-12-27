package dev.universalcraft.shim;

import net.minecraft.client.Minecraft;

/** Client calls of old code that have no method now (delight41). Client only. */
public final class D41Client {
    private D41Client() {
    }

    /** Minecraft.getFrameTime: how far the frame is between two ticks. */
    public static float frameTime(Minecraft game) {
        return game.getDeltaTracker().getGameTimeDeltaPartialTick(true);
    }
}