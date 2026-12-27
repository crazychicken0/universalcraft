package dev.universalcraft.api;

/** A block state. The host adds this interface to its own class, so the handle is the game object itself. */
public interface UBlockState {
    /** The block's full id, such as {@code minecraft:stone}. Either side. */
    default String blockId() {
        return UEvents.host().blockId(this);
    }

    /** Whether this is that block, in any of its states. A name without a colon is a block of the game. Either side. */
    default boolean isBlock(String id) {
        return blockId().equals(id.indexOf(':') < 0 ? "minecraft:" + id : id);
    }
}