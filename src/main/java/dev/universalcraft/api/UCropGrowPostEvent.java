package dev.universalcraft.api;

/** A plant has grown. */
public final class UCropGrowPostEvent extends UEvent {
    private final UPos pos;
    private final UBlockState originalState;
    private final UBlockState state;

    /** Made by the backend; mods receive it. */
    public UCropGrowPostEvent(ULevel level, UPos pos, UBlockState originalState, UBlockState state) {
        super(level);
        this.pos = pos;
        this.originalState = originalState;
        this.state = state;
    }

    /** Where the plant is. */
    public UPos pos() {
        return pos;
    }

    /** The state before it grew. */
    public UBlockState originalState() {
        return originalState;
    }

    /** The state at the position now. */
    public UBlockState state() {
        return state;
    }
}