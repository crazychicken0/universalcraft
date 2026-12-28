package dev.universalcraft.api;

import java.util.function.IntConsumer;

/**
 * A player right-clicked with an item of yours, in the air or on a block; see {@link UItemSettings#onUse}. The server
 * side only. A block with something of its own to do, such as a chest that opens, comes first: the item then does
 * nothing, unless the player sneaks.
 */
public final class UItemUse {
    private final ULevel level;
    private final UPlayer player;
    private final String itemId;
    private final UPos pos;
    private final IntConsumer shrink;

    /** Made by the backend; mods receive it. */
    public UItemUse(ULevel level, UPlayer player, String itemId, UPos pos, IntConsumer shrink) {
        this.level = level;
        this.player = player;
        this.itemId = itemId;
        this.pos = pos;
        this.shrink = shrink;
    }

    /** The world it happens in. */
    public ULevel level() {
        return level;
    }

    /** Who clicked. */
    public UPlayer player() {
        return player;
    }

    /** The full id of the item that was used, {@code modid:name}. */
    public String itemId() {
        return itemId;
    }

    /** The block that was clicked, or null for a click in the air, and always in adventure mode. */
    public UPos pos() {
        return pos;
    }

    /**
     * Uses up that many of the item from the hand that clicked, or all of them if there are fewer. A player in
     * creative mode keeps them.
     */
    public void shrink(int count) {
        if (count < 0) throw new IllegalArgumentException("count must be 0 or more, not " + count);
        shrink.accept(count);
    }
}
