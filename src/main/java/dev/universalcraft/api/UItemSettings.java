package dev.universalcraft.api;

import java.util.Objects;
import java.util.function.Consumer;

/** How a new item behaves. Each setter returns this object. */
public final class UItemSettings {
    private int maxStack = 64;
    private Consumer<UItemUse> onUse;

    /** Settings for an ordinary item that stacks to 64. */
    public UItemSettings() { }

    /** How many fit in one slot, 1 to 99. */
    public UItemSettings maxStack(int count) {
        if (count < 1 || count > 99) throw new IllegalArgumentException("maxStack must be 1 to 99, not " + count);
        maxStack = count;
        return this;
    }

    /** What happens when a player right-clicks with the item, in the air or on a block; see {@link UItemUse}. */
    public UItemSettings onUse(Consumer<UItemUse> handler) {
        onUse = Objects.requireNonNull(handler, "onUse");
        return this;
    }

    /** How many fit in one slot. */
    public int maxStack() {
        return maxStack;
    }

    /** The right-click handler, or null. */
    public Consumer<UItemUse> onUse() {
        return onUse;
    }
}
