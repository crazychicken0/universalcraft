package dev.universalcraft.shim;

import net.minecraft.world.item.Item;

import java.util.Map;
import java.util.WeakHashMap;

/** Carry the old constructor colours to the client item renderer without storing data on a stack. */
public record LegacyEggColors(int background, int highlight) {
    private static final Map<Item.Properties, LegacyEggColors> PENDING = new WeakHashMap<>();

    public static synchronized Item.Properties remember(Item.Properties properties, int background, int highlight) {
        PENDING.put(properties, new LegacyEggColors(background, highlight));
        return properties;
    }

    public static synchronized LegacyEggColors take(Item.Properties properties) {
        return PENDING.remove(properties);
    }
}
