package dev.universalcraft.api;

/** What a frontend needs from the running game; each backend implements it. */
public interface UHost {
    /** The mobGriefing rule; false on a client. */
    boolean mobGriefingRule(ULevel level);

    /**
     * Fires the block break event for a player as the game would, keeping the client in step. {@code refused} is
     * whether the held item or the game mode already forbids it.
     */
    UBlockBreakEvent breakBlock(ULevel level, UPos pos, UPlayer player, boolean refused);
}