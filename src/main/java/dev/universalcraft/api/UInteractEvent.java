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
        USE_ENTITY,
        /** Right-clicked a certain point of an entity; on a game with one call for both, this comes before {@link #USE_ENTITY}. */
        USE_ENTITY_AT
    }

    /** What a cancelled click answers in place of the game. */
    public enum Result {
        /** Stopped, with nothing said; the same as {@link #FAIL}. */
        PASS,
        /** Done, with the hand swinging. A client then still tells the server of the click. */
        SUCCESS,
        /** Done, without a swing. */
        CONSUME,
        /** Refused. */
        FAIL
    }

    private final Kind kind;
    private final UPlayer player;
    private final boolean offHand;
    private final UPos pos;
    private final int face;
    private final UEntity target;
    private final double hitX, hitY, hitZ;
    private final boolean inside;
    private boolean cancelled;
    private Result result = Result.FAIL;

    /** Made by the backend; mods receive it. */
    public UInteractEvent(ULevel level, Kind kind, UPlayer player, boolean offHand, UPos pos, int face, UEntity target,
            double hitX, double hitY, double hitZ, boolean inside) {
        super(level);
        this.kind = kind;
        this.player = player;
        this.offHand = offHand;
        this.pos = pos;
        this.face = face;
        this.target = target;
        this.hitX = hitX;
        this.hitY = hitY;
        this.hitZ = hitZ;
        this.inside = inside;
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

    /** Where on the block or entity the click landed, in the world; 0 where no point was clicked. */
    public double hitX() {
        return hitX;
    }

    /** See {@link #hitX()}. */
    public double hitY() {
        return hitY;
    }

    /** See {@link #hitX()}. */
    public double hitZ() {
        return hitZ;
    }

    /** Whether the player's eyes were inside the clicked block. */
    public boolean inside() {
        return inside;
    }

    /** What the click answers if it is cancelled. */
    public Result result() {
        return result;
    }

    /** Sets what a cancelled click answers. */
    public void setResult(Result result) {
        this.result = result;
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
