package dev.universalcraft.api;

/** An entity is about to be added to a server's world. Cancelling keeps it out. */
public final class UEntityJoinEvent extends UEvent {
    private final UEntity entity;
    private final boolean loaded;
    private boolean cancelled;

    /** Made by the backend; mods receive it. */
    public UEntityJoinEvent(ULevel level, UEntity entity, boolean loaded) {
        super(level);
        this.entity = entity;
        this.loaded = loaded;
    }

    /** What joins. */
    public UEntity entity() {
        return entity;
    }

    /** Whether it was read back from the saved world. */
    public boolean loaded() {
        return loaded;
    }

    /** Whether it is kept out. */
    public boolean cancelled() {
        return cancelled;
    }

    /** Keeps it out, or lets it in again. */
    public void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }
}
