package dev.universalcraft.api;

/** A player. The host adds this interface to its own class, so the handle is the game object itself. */
public interface UPlayer extends UEntity {
    /** The player's account name. Either side. */
    default String name() {
        return UEvents.host().playerName(this);
    }

    /** Shows a line of plain text in this player's chat. From the server it is sent to the player; on a client it is shown there. */
    default void sendMessage(String text) {
        UEvents.host().sendMessage(this, text);
    }
}