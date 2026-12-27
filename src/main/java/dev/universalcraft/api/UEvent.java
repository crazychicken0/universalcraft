package dev.universalcraft.api;

/** A game event as every frontend sees it, including its final result. */
public abstract class UEvent {
    private final ULevel level;

    /** An event in this world. */
    protected UEvent(ULevel level) {
        this.level = level;
    }

    /** The world it happens in. */
    public ULevel level() {
        return level;
    }
}