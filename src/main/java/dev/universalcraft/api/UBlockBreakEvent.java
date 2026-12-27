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

    public UBlockBreakEvent(ULevel level, UPos pos, UBlockState state, UPlayer player) {
        super(level);
        this.pos = pos;
        this.state = state;
        this.player = player;
    }

    public UPos pos() {
        return pos;
    }

    public UBlockState state() {
        return state;
    }

    public UPlayer player() {
        return player;
    }

    public boolean cancelled() {
        return cancelled;
    }

    public void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }

    public int experience() {
        return experience;
    }

    public void setExperience(int experience) {
        this.experience = experience;
    }
}