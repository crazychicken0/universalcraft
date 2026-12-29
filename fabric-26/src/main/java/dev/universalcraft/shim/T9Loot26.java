package dev.universalcraft.shim;

import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.level.ItemLike;

import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/** tinkers9's 26.4-only shims (rules in tinkers9-26.rules). */
public final class T9Loot26 {
    private T9Loot26() { }

    /** LootPoolSingletonContainer.simpleBuilder(constructor). */
    public static T9SingletonBuilder simpleBuilder(T9EntryConstructor constructor) {
        return new T9SingletonBuilder(constructor);
    }

    /** LootItem's factory now returns the game's builder; wrap it in the old class-rule stand-in type. */
    public static T9SingletonBuilder lootTableItem(ItemLike item) {
        return new T9SingletonBuilder(item);
    }

    /** ResourceManager.listResources(path, predicate): the predicate became a Selector. */
    public static Map<Identifier, Resource> listResources(ResourceManager manager, String path, Predicate<Identifier> filter) {
        return manager.listResources(path, filter::test);
    }

    /** ResourceManager.listResourceStacks(path, predicate), the same way. */
    public static Map<Identifier, List<Resource>> listResourceStacks(ResourceManager manager, String path, Predicate<Identifier> filter) {
        return manager.listResourceStacks(path, filter::test);
    }
}
