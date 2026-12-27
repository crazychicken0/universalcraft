package dev.universalcraft.shim;

import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;

/** Type checks for tool classes the game no longer has (delight41): the game now tells them by tag. */
public final class D41Items {
    private D41Items() {
    }

    public static boolean isPickaxe(Object item) {
        return item instanceof Item i && i.builtInRegistryHolder().is(ItemTags.PICKAXES);
    }
}