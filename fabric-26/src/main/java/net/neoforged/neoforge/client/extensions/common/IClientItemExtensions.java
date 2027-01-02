package net.neoforged.neoforge.client.extensions.common;

import dev.universalcraft.shim.LegacyItemRenderer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * NeoForge's client side of an item, as far as UniversalCraft uses it: the renderer of items drawn by code. A 1.21.1
 * item names it in initializeClient, which nothing in 26.4 calls, so it is asked the first time the item is looked up.
 */
public interface IClientItemExtensions {
    IClientItemExtensions DEFAULT = new IClientItemExtensions() { };

    static IClientItemExtensions of(ItemStack stack) {
        return of(stack.getItem());
    }

    static IClientItemExtensions of(Item item) {
        return Cache.EXTENSIONS.computeIfAbsent(item, Cache::ask);
    }

    default LegacyItemRenderer getCustomRenderer() {
        return null;
    }

    final class Cache {
        private static final Map<Item, IClientItemExtensions> EXTENSIONS = new ConcurrentHashMap<>();

        private static IClientItemExtensions ask(Item item) {
            IClientItemExtensions[] given = {DEFAULT};
            for (Class<?> c = item.getClass(); c != null && c != Item.class; c = c.getSuperclass()) {
                try {
                    Method method = c.getDeclaredMethod("initializeClient", Consumer.class);
                    method.setAccessible(true);
                    Consumer<Object> take = extensions -> {
                        if (extensions instanceof IClientItemExtensions e) given[0] = e;
                    };
                    method.invoke(item, take);
                    break;
                } catch (NoSuchMethodException next) {
                    // an item further up may name it
                } catch (ReflectiveOperationException | LinkageError e) {
                    LoggerFactory.getLogger("UniversalCraft").warn("UniversalCraft: {} could not name its item renderer: {}",
                            item, e.toString());
                    break;
                }
            }
            return given[0];
        }
    }
}
