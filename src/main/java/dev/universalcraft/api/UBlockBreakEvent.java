package dev.universalcraft.api;

/**
 * A player is about to break a block. It may start out cancelled (the game or the held item already refused);
 * the experience is what the block drops on top of its own.
 */
public final class UBlockBreakEvent extends UEvent {
    private final UPos pos;
    private final UBlockState state;
    private final UPlayer player;
    private boolean cancelled;
    private int experience;

    /** Made by the backend; mods receive it. */
    public UBlockBreakEvent(ULevel level, UPos pos, UBlockState state, UPlayer player) {
        super(level);
        this.pos = pos;
        this.state = state;
        this.player = player;
    }

    /** Where the block is. */
    public UPos pos() {
        return pos;
    }

    /** The block about to be broken. */
    public UBlockState state() {
        return state;
    }

    /** Who is breaking it. */
    public UPlayer player() {
        return player;
    }

    /** Whether the block stays. */
    public boolean cancelled() {
        return cancelled;
    }

    /** Keeps the block, or allows the break again. */
    public void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }

    /** Experience to drop on top of the block's own. */
    public int experience() {
        return experience;
    }

    /** Sets the extra experience a survival break drops. */
    public void setExperience(int experience) {
        this.experience = experience;
    }
}