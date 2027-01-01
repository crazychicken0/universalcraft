package dev.universalcraft.shim;

import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The item colours mods register the old way (ItemColor, gone since 1.21.4). The game now tints an item's quads by the
 * tint layers its item model resolves; ClientTintsMixin fills those layers from these colours for items that have one,
 * as ItemColors.getColor answered the item renderer for each tinted quad.
 */
public final class ClientColors {
    private ClientColors() {}

    private static final Map<Item, ClientItemColor> ITEMS = new ConcurrentHashMap<>();

    /** ItemColors.register(color, items): the last colour registered for an item wins, as in ItemColors. */
    public static void registerItem(ClientItemColor color, ItemLike... items) {
        for (ItemLike item : items) ITEMS.put(item.asItem(), color);
    }

    public static boolean hasItemColor(Item item) {
        return ITEMS.containsKey(item);
    }

    /** Expose the old item-color lookup to transformed accessors. */
    public static Map<Item, ClientItemColor> itemColorRegistry(ClientItemColors colors) {
        return Map.copyOf(ITEMS);
    }

    /** ItemColors.getColor(stack, tintIndex): -1 (no tint) for an item without a colour. */
    public static int itemColor(ItemStack stack, int tintIndex) {
        ClientItemColor color = ITEMS.get(stack.getItem());
        if (color == null) return -1;
        int c = color.getColor(stack, tintIndex);
        // old colours are plain RGB, which Forge drew opaque; a tint without alpha would be invisible now
        return c >>> 24 == 0 ? c | 0xFF000000 : c;
    }

    /** Minecraft.getItemColors() */
    public static ClientItemColors itemColors(Minecraft minecraft) {
        return ClientItemColors.INSTANCE;
    }
}
