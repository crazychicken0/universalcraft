package dev.universalcraft.api;

/** A plant is about to grow, or its random roll failed and it would not; a listener may decide either way. */
public final class UCropGrowPreEvent extends UEvent {
    private final UPos pos;
    private final UBlockState state;
    private final boolean vanilla;
    private Decision decision = Decision.DEFAULT;

    public UCropGrowPreEvent(ULevel level, UPos pos, UBlockState state, boolean vanilla) {
        super(level);
        this.pos = pos;
        this.state = state;
        this.vanilla = vanilla;
    }

    public UPos pos() {
        return pos;
    }

    public UBlockState state() {
        return state;
    }

    /** Whether the game would grow it on its own. */
    public boolean vanilla() {
        return vanilla;
    }

    public Decision decision() {
        return decision;
    }

    public void setDecision(Decision decision) {
        this.decision = decision;
    }

    public boolean grows() {
        return decision.apply(vanilla);
    }
}