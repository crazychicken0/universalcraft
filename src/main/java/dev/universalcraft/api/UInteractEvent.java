package dev.universalcraft.api;

/**
 * A player is about to use or attack something: a block, the held item on its own, or an entity. Cancelling keeps the
 * game from doing what it would have done. It happens on both sides where the game asks on both.
 */
public final class UInteractEvent extends UEvent {
    /** What the player did. */
    public enum Kind {
        /** Right-clicked a block. */
        USE_BLOCK,
        /** Started to break a block. */
        ATTACK_BLOCK,
        /** Right-clicked with the held item. */
        USE_ITEM,
        /** Right-clicked an entity. */
        USE_ENTITY
    }

    private final Kind kind;
    private final UPlayer player;
    private final boolean offHand;
    private final UPos pos;
    private final int face;
    private final UEntity target;
    private final Object hit;
    private boolean cancelled;

    /** Made by the backend; mods receive it. */
    public UInteractEvent(ULevel level, Kind kind, UPlayer player, boolean offHand, UPos pos, int face, UEntity target, Object hit) {
        super(level);
        this.kind = kind;
        this.player = player;
        this.offHand = offHand;
        this.pos = pos;
        this.face = face;
        this.target = target;
        this.hit = hit;
    }

    /** What the player did. */
    public Kind kind() {
        return kind;
    }

    /** Who did it. */
    public UPlayer player() {
        return player;
    }

    /** Whether it was the off hand. */
    public boolean offHand() {
        return offHand;
    }

    /** The block, or null where none was clicked. */
    public UPos pos() {
        return pos;
    }

    /** The side of the block as the game numbers directions (down, up, north, south, west, east), or -1. */
    public int face() {
        return face;
    }

    /** The entity, or null where none was clicked. */
    public UEntity target() {
        return target;
    }

    /** The game's own hit result, for a frontend that hands it on; null where there is none. */
    public Object hit() {
        return hit;
    }

    /** Whether it is stopped. */
    public boolean cancelled() {
        return cancelled;
    }

    /** Stops it, or allows it again. */
    public void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }
}
