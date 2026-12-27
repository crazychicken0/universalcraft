package dev.universalcraft.api;

/** A plant has grown. */
public final class UCropGrowPostEvent extends UEvent {
    private final UPos pos;
    private final UBlockState originalState;
    private final UBlockState state;

    public UCropGrowPostEvent(ULevel level, UPos pos, UBlockState originalState, UBlockState state) {
        super(level);
        this.pos = pos;
        this.originalState = originalState;
        this.state = state;
    }

    public UPos pos() {
        return pos;
    }

    public UBlockState originalState() {
        return originalState;
    }

    /** The state at the position now. */
    public UBlockState state() {
        return state;
    }
}