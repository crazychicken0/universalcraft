package dev.universalcraft.legacy;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import java.util.HashMap;
import java.util.Map;

/**
 * One of 1.12.2's items that told its kinds apart by number (dye, fish, skull) and that the game has since split: every one
 * of today's items answers as this one, with the old number.
 */
public class ItemFlattened extends Item {
    private static final Map<String, ItemFlattened> MADE = new HashMap<>();
    private static final Map<net.minecraft.world.item.Item, ItemFlattened> OF = new HashMap<>();
    private final net.minecraft.world.item.Item[] kinds;

    private ItemFlattened(String... ids) {
        kinds = new net.minecraft.world.item.Item[ids.length];
        for (int i = 0; i < ids.length; i++) {
            kinds[i] = BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(ids[i]));
            OF.put(kinds[i], this);
        }
        peer = kinds[0];
    }

    public static ItemFlattened shared(net.minecraft.world.item.Item item) {
        all();
        return OF.get(item);
    }

    public static Item named(String old) {
        all();
        return MADE.get(old);
    }

    private static void all() {
        if (!MADE.isEmpty()) return;
        MADE.put("dye", new ItemFlattened("ink_sac", "red_dye", "green_dye", "cocoa_beans", "lapis_lazuli", "purple_dye", "cyan_dye",
                "light_gray_dye", "gray_dye", "pink_dye", "lime_dye", "yellow_dye", "light_blue_dye", "magenta_dye", "orange_dye", "bone_meal"));
        MADE.put("fish", new ItemFlattened("cod", "salmon", "tropical_fish", "pufferfish"));
        MADE.put("cooked_fish", new ItemFlattened("cooked_cod", "cooked_salmon"));
        MADE.put("skull", new ItemFlattened("skeleton_skull", "wither_skeleton_skull", "zombie_head", "player_head", "creeper_head", "dragon_head"));
    }

    public net.minecraft.world.item.Item kind(int number) {
        return number >= 0 && number < kinds.length ? kinds[number] : kinds[0];
    }

    public int number(net.minecraft.world.item.Item item) {
        for (int i = 0; i < kinds.length; i++) if (kinds[i] == item) return i;
        return 0;
    }
}
