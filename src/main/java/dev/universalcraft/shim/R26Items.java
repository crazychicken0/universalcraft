package dev.universalcraft.shim;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;

/** recipes26: calls to Item.verifyTagAfterLoad (super calls of old overrides) get 1.20.1's Item's, which did nothing. */
public final class R26Items {
    private R26Items() { }

    public static void verifyTagAfterLoad(Item item, CompoundTag tag) {
    }
}
