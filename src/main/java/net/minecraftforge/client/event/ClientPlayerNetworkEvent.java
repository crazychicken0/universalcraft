package net.minecraftforge.client.event;

import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.Connection;
import net.minecraftforge.eventbus.api.Event;

/**
 * Forge's client connection events, on MinecraftForge.EVENT_BUS. Only LoggingOut is offered: posted by
 * Client27LogoutMixin where Forge posted it, as the client leaves a world, after the game renderer is reset and before
 * the game mode is dropped; the player and the game mode may be null, as with Forge. LoggingIn and Clone are not posted
 * here, so they are left out and still show as missing.
 */
public abstract class ClientPlayerNetworkEvent extends Event {
    private final MultiPlayerGameMode multiPlayerGameMode;
    private final LocalPlayer player;
    private final Connection connection;

    protected ClientPlayerNetworkEvent(MultiPlayerGameMode multiPlayerGameMode, LocalPlayer player, Connection connection) {
        this.multiPlayerGameMode = multiPlayerGameMode;
        this.player = player;
        this.connection = connection;
    }

    public MultiPlayerGameMode getMultiPlayerGameMode() {
        return multiPlayerGameMode;
    }

    public LocalPlayer getPlayer() {
        return player;
    }

    public Connection getConnection() {
        return connection;
    }

    public static class LoggingOut extends ClientPlayerNetworkEvent {
        public LoggingOut(MultiPlayerGameMode multiPlayerGameMode, LocalPlayer player, Connection connection) {
            super(multiPlayerGameMode, player, connection);
        }
    }
}
