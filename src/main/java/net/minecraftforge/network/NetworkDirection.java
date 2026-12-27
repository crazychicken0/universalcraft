package net.minecraftforge.network;

import net.minecraftforge.fml.LogicalSide;

/** Which way a message travels. Login messages are not carried; their directions exist for code that names them. */
public enum NetworkDirection {
    PLAY_TO_SERVER(LogicalSide.CLIENT, LogicalSide.SERVER),
    PLAY_TO_CLIENT(LogicalSide.SERVER, LogicalSide.CLIENT),
    LOGIN_TO_SERVER(LogicalSide.CLIENT, LogicalSide.SERVER),
    LOGIN_TO_CLIENT(LogicalSide.SERVER, LogicalSide.CLIENT);

    private final LogicalSide from;
    private final LogicalSide to;

    NetworkDirection(LogicalSide from, LogicalSide to) {
        this.from = from;
        this.to = to;
    }

    public NetworkDirection reply() {
        return switch (this) {
            case PLAY_TO_SERVER -> PLAY_TO_CLIENT;
            case PLAY_TO_CLIENT -> PLAY_TO_SERVER;
            case LOGIN_TO_SERVER -> LOGIN_TO_CLIENT;
            case LOGIN_TO_CLIENT -> LOGIN_TO_SERVER;
        };
    }

    public LogicalSide getOriginationSide() {
        return from;
    }

    public LogicalSide getReceptionSide() {
        return to;
    }
}
