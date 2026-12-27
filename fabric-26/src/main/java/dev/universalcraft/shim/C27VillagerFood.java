package dev.universalcraft.shim;

import net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.food.VillagerFood;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Villager.FOOD_POINTS, which mods replace to add food: an item component (VILLAGER_FOOD) since 26.1, set for what a
 * mod's map has beyond the game's own four foods.
 */
public final class C27VillagerFood {
    private static final Map<Object, Object> GAME = new HashMap<>(Map.of(Items.BREAD, 4, Items.POTATO, 1, Items.CARROT, 1, Items.BEETROOT, 1));
    private static final Map<Item, Integer> ADDED = new LinkedHashMap<>();
    private static Map<?, ?> points;
    private static boolean listening;

    private C27VillagerFood() {
    }

    public static Map<?, ?> points() {
        return points != null ? points : Map.copyOf(GAME);
    }

    public static synchronized void set(Map<?, ?> all) {
        points = all;
        all.forEach((item, value) -> {
            if (item instanceof Item i && value instanceof Integer n && !GAME.containsKey(i)) ADDED.put(i, n);
        });
        if (!listening) {
            listening = true;
            DefaultItemComponentEvents.MODIFY.register(context -> ADDED.forEach((item, value) ->
                    context.modify(item, builder -> builder.set(DataComponents.VILLAGER_FOOD, new VillagerFood(value)))));
        }
    }
}