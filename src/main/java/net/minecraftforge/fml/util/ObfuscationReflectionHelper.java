package net.minecraftforge.fml.util;

import java.lang.reflect.Field;

/**
 * Forge's access to private fields by their 1.20.1 names. Only a field that has the same name here can be found; any
 * other is left alone and said so (item properties, for one, are components now).
 */
public final class ObfuscationReflectionHelper {
    private ObfuscationReflectionHelper() {
    }

    public static <T> void setPrivateValue(Class<? super T> type, T instance, Object value, String name) {
        // Item.maxStackSize, f_41370_ to 1.20.1: a component now, which the stack size mixin lets a mod change.
        if (type == net.minecraft.world.item.Item.class && instance instanceof net.minecraft.world.item.Item item
                && value instanceof Integer size && (name.equals("f_41370_") || name.equals("maxStackSize"))) {
            dev.universalcraft.shim.OldItemFields.setStackSize(item, size);
            return;
        }
        try {
            Field field = type.getDeclaredField(name);
            field.setAccessible(true);
            field.set(instance, value);
        } catch (ReflectiveOperationException | RuntimeException e) {
            org.slf4j.LoggerFactory.getLogger("UniversalCraft").warn("A mod's change of {}.{} is not made: there is no such field here",
                    type.getSimpleName(), name);
        }
    }
}