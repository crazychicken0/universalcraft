package dev.universalcraft.shim;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Old mods changed an item's stack size by looking through Item's fields with reflection for the int that held it.
 * Those fields are gone (the values are data components), so such a search gets the fields of {@link Shape} instead,
 * which stand for the two instance ints Item had up to 1.20.4, and reads and writes of them work on the item.
 */
public final class OldItemFields {
    private static final class Shape {
        private int maxStackSize;
        private int maxDamage;
    }

    private static final Map<Item, Integer> SIZES = new ConcurrentHashMap<>();

    private OldItemFields() { }

    public static Field[] declaredFields(Class<?> type) {
        return type == Item.class ? Shape.class.getDeclaredFields() : type.getDeclaredFields();
    }

    public static int getInt(Field field, Object on) throws IllegalAccessException {
        if (field.getDeclaringClass() != Shape.class) return field.getInt(on);
        Item item = (Item) on;
        return field.getName().equals("maxStackSize") ? item.getDefaultMaxStackSize()
                : item.components().getOrDefault(DataComponents.MAX_DAMAGE, 0);
    }

    public static void setInt(Field field, Object on, int value) throws IllegalAccessException {
        if (field.getDeclaringClass() != Shape.class) {
            field.setInt(on, value);
        } else if (field.getName().equals("maxStackSize")) {
            SIZES.put((Item) on, value);
        } else {
            throw new IllegalStateException("UniversalCraft cannot change an item's durability through its fields");
        }
    }

    /** A mod's write of an item's stack size by a field's old name (ObfuscationReflectionHelper). */
    public static void setStackSize(Item item, int size) {
        SIZES.put(item, size);
    }

    /** The stack size a mod gave the item, or null. Asked by the stack size mixin. */
    public static Integer stackSize(Item item) {
        return SIZES.isEmpty() ? null : SIZES.get(item);
    }
}
