package net.neoforged.fml.util;

import net.minecraftforge.fml.util.ObfuscationReflectionHelper.UnableToFindFieldException;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Constructor;

/** NeoForge's access to private members by name. Only a member that has the same name here can be found. */
public final class ObfuscationReflectionHelper {
    private ObfuscationReflectionHelper() {
    }

    public static Method findMethod(Class<?> type, String name, Class<?>... parameters) {
        return net.minecraftforge.fml.util.ObfuscationReflectionHelper.findMethod(type, name, parameters);
    }

    public static <T> Constructor<T> findConstructor(Class<T> type, Class<?>... parameters) {
        try {
            Constructor<T> constructor = type.getDeclaredConstructor(parameters);
            constructor.setAccessible(true);
            return constructor;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not find constructor of " + type.getName(), e);
        }
    }

    public static <T> Field findField(Class<? super T> type, String name) {
        return net.minecraftforge.fml.util.ObfuscationReflectionHelper.findField(type, name);
    }

    @SuppressWarnings("unchecked")
    public static <T, E> T getPrivateValue(Class<? super E> type, E instance, String name) {
        try {
            return (T) findField(type, name).get(instance);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("Could not read " + type.getName() + "." + name, e);
        } catch (UnableToFindFieldException e) {
            throw e;
        }
    }

    public static <T> void setPrivateValue(Class<? super T> type, T instance, Object value, String name) {
        // The loot table of a block's properties was a key, null for "the block's own"; it is now something worked out from
        // the block's id (Registrate clears it this way).
        if (name.equals("drops") && instance instanceof net.minecraft.world.level.block.state.BlockBehaviour.Properties properties) {
            setDrops(properties, value);
            return;
        }
        net.minecraftforge.fml.util.ObfuscationReflectionHelper.setPrivateValue(type, instance, value, name);
    }

    @SuppressWarnings("unchecked")
    private static void setDrops(net.minecraft.world.level.block.state.BlockBehaviour.Properties properties, Object value) {
        if (value == null) {
            net.minecraftforge.fml.util.ObfuscationReflectionHelper.setPrivateValue(net.minecraft.world.level.block.state.BlockBehaviour.Properties.class,
                    properties, findDefault(), "drops");
        } else {
            properties.overrideLootTable(java.util.Optional.of((net.minecraft.resources.ResourceKey<net.minecraft.world.level.storage.loot.LootTable>) value));
        }
    }

    private static Object findDefault() {
        try {
            return findField(net.minecraft.world.level.block.state.BlockBehaviour.Properties.class, "drops")
                    .get(net.minecraft.world.level.block.state.BlockBehaviour.Properties.of());
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("Could not read the default loot table", e);
        }
    }
}
