package dev.universalcraft.shim;

import dev.universalcraft.forge.mixin18.T18DispatcherAccess;
import net.minecraft.core.cauldron.CauldronInteraction;
import net.minecraft.core.cauldron.CauldronInteractions;
import net.minecraft.world.item.Item;

import java.util.Map;

/** tinkers18: 1.20.1's CauldronInteraction.EMPTY and WATER maps, the item maps of 26.4's dispatchers. */
public final class T18Cauldron {
    private T18Cauldron() {
    }

    public static Map<Item, CauldronInteraction> empty() {
        return ((T18DispatcherAccess) (Object) CauldronInteractions.EMPTY).universalcraft$items();
    }

    public static Map<Item, CauldronInteraction> water() {
        return ((T18DispatcherAccess) (Object) CauldronInteractions.WATER).universalcraft$items();
    }
}
