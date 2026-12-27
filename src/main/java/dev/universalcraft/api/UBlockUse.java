package dev.universalcraft.api;

/** Called when a player right-clicks a block. */
@FunctionalInterface
public interface UBlockUse {
    /**
     * Server side only. It is not called for a player who sneaks with something in a hand, who places or uses that
     * instead. The click is used up: the held item does nothing.
     */
    void used(ULevel level, UPos pos, UPlayer player);
}