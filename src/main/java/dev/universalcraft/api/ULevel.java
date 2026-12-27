package dev.universalcraft.api;

/** A world. The host adds this interface to its own class, so the handle is the game object itself. */
public interface ULevel {
    /** Whether this is a player's copy of the world. The world that decides is the server's, where this is false. */
    default boolean isClient() {
        return UEvents.host().isClient(this);
    }

    /** The block at a position. Either side; a client only knows the blocks around its player. */
    default UBlockState block(UPos pos) {
        return UEvents.host().block(this, pos);
    }

    /**
     * Puts a block in its plain state. Server side: on a client nothing changes and the answer is false.
     *
     * @param blockId such as {@code mymod:lamp}; a name without a colon is a block of the game
     * @return whether the world changed
     * @throws IllegalArgumentException if there is no block of that id
     */
    default boolean setBlock(UPos pos, String blockId) {
        return UEvents.host().setBlock(this, pos, blockId);
    }

    /**
     * Puts a block state read before. Server side: on a client nothing changes and the answer is false.
     *
     * @return whether the world changed
     */
    default boolean setBlock(UPos pos, UBlockState state) {
        return UEvents.host().setBlock(this, pos, state);
    }

    /**
     * Drops items on the ground at a position. Server side: on a client nothing happens and the answer is false.
     *
     * @param itemId such as {@code mymod:gem}; a name without a colon is an item of the game
     * @param count  1 or more; more than one stack's worth is dropped as several stacks
     * @return whether the items are in the world
     * @throws IllegalArgumentException if there is no item of that id or the count is below 1
     */
    default boolean dropItem(UPos pos, String itemId, int count) {
        return UEvents.host().dropItem(this, pos, itemId, count);
    }
}