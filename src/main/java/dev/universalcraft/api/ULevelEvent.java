package dev.universalcraft.api;

/** A server's world has loaded or is about to be closed. */
public final class ULevelEvent extends UEvent {
    private final boolean loading;

    /** Made by the backend; mods receive it. */
    public ULevelEvent(ULevel level, boolean loading) {
        super(level);
        this.loading = loading;
    }

    /** True as it loads, false as it closes. */
    public boolean loading() {
        return loading;
    }
}
