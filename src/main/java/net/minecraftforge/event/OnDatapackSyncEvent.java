package net.minecraftforge.event;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraftforge.eventbus.api.Event;
import org.jetbrains.annotations.Nullable;

/**
 * Forge's event for sending data pack contents to clients. As in Forge it is posted on the Forge bus when a player
 * joins, just before the recipes are sent (with that player), and after /reload, just before the tags are sent to
 * everyone (with no player). UniversalCraft's ForgeDatapackSyncMixin posts it at those places.
 */
public class OnDatapackSyncEvent extends Event {
    private final PlayerList playerList;
    @Nullable
    private final ServerPlayer player;

    public OnDatapackSyncEvent(PlayerList playerList, @Nullable ServerPlayer player) {
        this.playerList = playerList;
        this.player = player;
    }

    public PlayerList getPlayerList() {
        return playerList;
    }

    /** The player joining, or null when the data was reloaded for all players. */
    @Nullable
    public ServerPlayer getPlayer() {
        return player;
    }
}
