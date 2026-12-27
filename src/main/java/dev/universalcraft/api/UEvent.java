package dev.universalcraft.api;

/** A game event as every frontend sees it, including its final result. */
public abstract class UEvent {
    private final ULevel level;

    protected UEvent(ULevel level) {
        this.level = level;
    }

    public ULevel level() {
        return level;
    }
}