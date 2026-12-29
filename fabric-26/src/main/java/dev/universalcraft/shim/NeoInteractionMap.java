package dev.universalcraft.shim;

import net.minecraft.core.cauldron.CauldronInteraction;
import net.minecraft.core.cauldron.CauldronInteractions;
import net.minecraft.world.item.Item;

import java.lang.reflect.Field;
import java.util.Map;

/** CauldronInteraction.InteractionMap of 1.21.1; map() is the game's own map of the dispatcher. */
public record NeoInteractionMap(String name, Map<Item, CauldronInteraction> map) {
    public static NeoInteractionMap empty() {
        return of("empty", CauldronInteractions.EMPTY);
    }

    public static NeoInteractionMap water() {
        return of("water", CauldronInteractions.WATER);
    }

    public static NeoInteractionMap lava() {
        return of("lava", CauldronInteractions.LAVA);
    }

    public static NeoInteractionMap powderSnow() {
        return of("powder_snow", CauldronInteractions.POWDER_SNOW);
    }

    /** DYED_ITEM, whose washing is an interaction of the dispatchers now: a map of its own, which nothing reads. */
    public static NeoInteractionMap dyedItem() {
        return new NeoInteractionMap("dyed_item", new java.util.HashMap<>());
    }

    @SuppressWarnings("unchecked")
    private static NeoInteractionMap of(String name, CauldronInteraction.Dispatcher dispatcher) {
        try {
            Field items = CauldronInteraction.Dispatcher.class.getDeclaredField("items");
            items.setAccessible(true);
            return new NeoInteractionMap(name, (Map<Item, CauldronInteraction>) items.get(dispatcher));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot reach the cauldron interactions", e);
        }
    }
}
