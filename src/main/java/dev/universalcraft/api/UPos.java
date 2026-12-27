package dev.universalcraft.api;

/**
 * A block position. The host adds this interface to its own class, so the handle is the game object itself. A position
 * never changes, so it can be kept.
 */
public interface UPos {
    /** The position at these coordinates. Either side. */
    static UPos of(int x, int y, int z) {
        return UEvents.host().posOf(x, y, z);
    }

    /** East is positive. Either side. */
    default int x() {
        return UEvents.host().posX(this);
    }

    /** Up is positive. Either side. */
    default int y() {
        return UEvents.host().posY(this);
    }

    /** South is positive. Either side. */
    default int z() {
        return UEvents.host().posZ(this);
    }

    /** A new position that far from this one, which stays as it is. Either side. */
    default UPos plus(int dx, int dy, int dz) {
        return UEvents.host().posPlus(this, dx, dy, dz);
    }
}