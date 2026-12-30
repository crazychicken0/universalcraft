package dev.universalcraft.forge;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Registers entries. Since 1.21.2 items and blocks must know their id when they are constructed, which older mods
 * cannot tell them, so the id being registered is kept here for the mixins on their property classes.
 */
public final class ForgeRegistration {
    private static final ThreadLocal<ResourceKey<?>> CURRENT = new ThreadLocal<>();
    private static final ThreadLocal<Boolean> BLOCK_ITEM = ThreadLocal.withInitial(() -> false);
    private static final ThreadLocal<Boolean> ITEM_NAMED = ThreadLocal.withInitial(() -> false);
    private static final List<Runnable> CHECKS = new ArrayList<>();

    private ForgeRegistration() {
    }

    /** The id of the entry being constructed, if it is of this kind. */
    @SuppressWarnings("unchecked")
    public static <T> ResourceKey<T> current(ResourceKey<? extends Registry<T>> registry) {
        ResourceKey<?> key = CURRENT.get();
        return key != null && key.isFor(registry) ? (ResourceKey<T>) key : null;
    }

    /** Notes that the item under construction is a block item, which is named after its block. */
    public static void blockItem() {
        BLOCK_ITEM.set(!ITEM_NAMED.get());
        ITEM_NAMED.set(false);
    }

    /** A block item about to be made that keeps the name of an item, as ItemNameBlockItem's seeds do. */
    public static <T> T itemNamed(T properties) {
        if (current(net.minecraft.core.registries.Registries.ITEM) != null) ITEM_NAMED.set(true);
        return properties;
    }

    public static boolean takeBlockItem() {
        boolean was = BLOCK_ITEM.get();
        BLOCK_ITEM.set(false);
        return was;
    }

    public static <T> T register(Registry<T> registry, ResourceLocation id, Supplier<? extends T> value) {
        return register(registry, id, value, true);
    }

    /** @param named whether to tell the entry its id, which only mods from before 1.21.2 need */
    @SuppressWarnings("unchecked")
    public static <T> T register(Registry<T> registry, ResourceLocation id, Supplier<? extends T> value, boolean named) {
        removeDanglingAlias(registry, id);
        ResourceKey<T> key = ResourceKey.create(registry.key(), id);
        // Forge lets a mod replace a vanilla entry by registering its name again; this game does not.
        if (id.getNamespace().equals("minecraft") && registry.containsKey(id)) {
            org.slf4j.LoggerFactory.getLogger("universalcraft").warn("A mod's replacement of {} is left out: the vanilla one stays", key);
            return registry.getValue(id);
        }
        ResourceKey<?> outer = CURRENT.get();
        if (named) CURRENT.set(key);
        T made;
        try {
            made = value.get();
        } finally {
            CURRENT.set(outer);
        }
        if (made == null) throw new NullPointerException("Null value registered as " + key);
        Registry.register(registry, key, (T) RegistryValues.toGame(registry, made)); // tinkers15: 26.4's recipe serializers
        // The game does this for its own blocks and items only.
        if (made instanceof Block block) {
            for (BlockState state : block.getStateDefinition().getPossibleStates()) {
                if (Block.BLOCK_STATE_REGISTRY.getId(state) < 0) Block.BLOCK_STATE_REGISTRY.add(state);
                state.initCache();
            }
        }
        if (made instanceof BlockItem item) {
            // A mod's own registerBlocks may ask for other mods' blocks, which are not all there yet.
            if (ownRegisterBlocks(item.getClass())) onComplete(() -> item.registerBlocks(Item.BY_BLOCK, item));
            else item.registerBlocks(Item.BY_BLOCK, item);
        }
        return made;
    }

    /** An alias to a removed vanilla entry must not reserve the mod id that replaces that entry. */
    private static void removeDanglingAlias(Registry<?> registry, ResourceLocation id) {
        for (Class<?> type = registry.getClass(); type != null; type = type.getSuperclass()) {
            for (java.lang.reflect.Field field : type.getDeclaredFields()) {
                if (!java.util.Map.class.isAssignableFrom(field.getType())) continue;
                try {
                    field.setAccessible(true);
                    Object value = field.get(registry);
                    if (!(value instanceof java.util.Map<?, ?> map)) continue;
                    Object target = map.get(id);
                    ResourceLocation targetId = target instanceof ResourceLocation location ? location
                            : target instanceof ResourceKey<?> key ? key.location() : null;
                    if (targetId != null && !registry.containsKey(targetId)) map.remove(id);
                } catch (ReflectiveOperationException | RuntimeException ignored) {
                    // Only a dangling alias map is changed; inaccessible unrelated registry state is ignored.
                }
            }
        }
    }

    private static boolean ownRegisterBlocks(Class<?> type) {
        for (Class<?> c = type; c != null && !c.getName().startsWith("net.minecraft."); c = c.getSuperclass()) {
            for (java.lang.reflect.Method m : c.getDeclaredMethods()) {
                if (m.getName().equals("registerBlocks") && m.getParameterCount() == 2) return true;
            }
        }
        return false;
    }

    /** Adds a check to run once every registry has had its turn. */
    public static void onComplete(Runnable check) {
        CHECKS.add(check);
    }

    static void checkComplete() {
        CHECKS.forEach(Runnable::run);
        CHECKS.clear();
    }
}
