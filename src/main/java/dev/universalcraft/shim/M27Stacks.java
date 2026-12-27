package dev.universalcraft.shim;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

/**
 * mantle27: Forge's ItemStack.getShareTag / readShareTag (rules in mantle27.rules), the tag a stack sends over the
 * network. Forge asked the item (IForgeItem.getShareTag / readShareTag), whose default is the stack's own tag; an old
 * mod's item that overrides them is asked here too, and the rest get the stack's tag (WorldStacks) as by default.
 */
public final class M27Stacks {
    private static final ClassValue<Method> GET = overrides("getShareTag", ItemStack.class);
    private static final ClassValue<Method> READ = overrides("readShareTag", ItemStack.class, CompoundTag.class);

    private M27Stacks() { }

    public static CompoundTag shareTag(ItemStack stack) {
        Method m = GET.get(stack.getItem().getClass());
        return m != null ? (CompoundTag) invoke(m, stack.getItem(), stack) : WorldStacks.getTag(stack);
    }

    public static void readShareTag(ItemStack stack, CompoundTag tag) {
        Method m = READ.get(stack.getItem().getClass());
        if (m != null) invoke(m, stack.getItem(), stack, tag);
        else WorldStacks.setTag(stack, tag);
    }

    private static ClassValue<Method> overrides(String name, Class<?>... params) {
        return new ClassValue<>() {
            @Override
            protected Method computeValue(Class<?> type) {
                for (Class<?> c = type; c != null && c != Item.class; c = c.getSuperclass()) {
                    try {
                        Method m = c.getDeclaredMethod(name, params);
                        m.setAccessible(true);
                        return m;
                    } catch (NoSuchMethodException e) {
                        // look further up
                    }
                }
                return null;
            }
        };
    }

    private static Object invoke(Method m, Object item, Object... args) {
        try {
            return m.invoke(item, args);
        } catch (InvocationTargetException e) {
            if (e.getCause() instanceof RuntimeException r) throw r;
            if (e.getCause() instanceof Error r) throw r;
            throw new IllegalStateException(e.getCause());
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }
}
