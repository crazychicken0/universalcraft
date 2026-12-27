package dev.universalcraft.api;

/** A plant is about to grow, or its random roll failed and it would not; a listener may decide either way. */
public final class UCropGrowPreEvent extends UEvent {
    private final UPos pos;
    private final UBlockState state;
    private final boolean vanilla;
    private Decision decision = Decision.DEFAULT;

    /** Made by the backend; mods receive it. */
    public UCropGrowPreEvent(ULevel level, UPos pos, UBlockState state, boolean vanilla) {
        super(level);
        this.pos = pos;
        this.state = state;
        this.vanilla = vanilla;
    }

    /** Where the plant is. */
    public UPos pos() {
        return pos;
    }

    /** The plant before it grows. */
    public UBlockState state() {
        return state;
    }

    /** Whether the game would grow it on its own. */
    public boolean vanilla() {
        return vanilla;
    }

    /** The listeners' answer so far. */
    public Decision decision() {
        return decision;
    }

    /** Sets the answer. */
    public void setDecision(Decision decision) {
        this.decision = decision;
    }

    /** Whether it will grow, all things considered. */
    public boolean grows() {
        return decision.apply(vanilla);
    }
}