package dev.universalcraft.api;

/**
 * A player right-clicked a block of yours; see {@link UBlockSettings#onUse}. The server side only. It does not happen
 * for a player who sneaks with something in a hand, who places or uses that instead. The click is used up: the held
 * item does nothing.
 */
public final class UBlockUse {
    private final ULevel level;
    private final UPos pos;
    private final UBlockState state;
    private final UPlayer player;

    /** Made by the backend; mods receive it. */
    public UBlockUse(ULevel level, UPos pos, UBlockState state, UPlayer player) {
        this.level = level;
        this.pos = pos;
        this.state = state;
        this.player = player;
    }

    /** The world it happens in. */
    public ULevel level() {
        return level;
    }

    /** Where the block is. */
    public UPos pos() {
        return pos;
    }

    /** The block that was clicked, as it was then. */
    public UBlockState state() {
        return state;
    }

    /** Who clicked. */
    public UPlayer player() {
        return player;
    }
}