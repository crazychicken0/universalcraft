package dev.universalcraft.shim;

import net.minecraft.core.cauldron.CauldronInteraction;
import net.minecraft.world.item.Item;

import java.util.Map;

/** tinkers18: 1.20.1's CauldronInteraction.EMPTY and WATER maps. 26.4 has its own copy. */
public final class T18Cauldron {
    private T18Cauldron() {
    }

    public static Map<Item, CauldronInteraction> empty() {
        return CauldronInteraction.EMPTY.map();
    }

    public static Map<Item, CauldronInteraction> water() {
        return CauldronInteraction.WATER.map();
    }
}
