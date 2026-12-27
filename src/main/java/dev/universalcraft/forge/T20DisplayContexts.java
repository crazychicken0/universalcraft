package dev.universalcraft.forge;

import com.mojang.serialization.Lifecycle;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Forge's forge:display_contexts: the game's contexts, under their own names. A context a mod made with
 * ItemDisplayContext.create is its fallback (T18Displays), so the mod's id looks up the fallback too.
 */
public final class T20DisplayContexts extends T20Registry<ItemDisplayContext> {
    private static final ResourceKey<Registry<ItemDisplayContext>> KEY =
            ResourceKey.createRegistryKey(ResourceLocation.fromNamespaceAndPath("forge", "display_contexts"));
    private static final Map<ResourceLocation, ItemDisplayContext> MADE = new ConcurrentHashMap<>();
    private static Registry<ItemDisplayContext> registry;

    public static final T20DisplayContexts INSTANCE = new T20DisplayContexts();

    private T20DisplayContexts() {
        super(T20DisplayContexts::registry);
    }

    private static synchronized Registry<ItemDisplayContext> registry() {
        if (registry == null) {
            MappedRegistry<ItemDisplayContext> made = new MappedRegistry<>(KEY, Lifecycle.stable());
            for (ItemDisplayContext context : ItemDisplayContext.values()) {
                Registry.register(made, ResourceLocation.withDefaultNamespace(context.getSerializedName()), context);
            }
            registry = made;
        }
        return registry;
    }

    public static void made(ResourceLocation id, ItemDisplayContext fallback) {
        MADE.put(id, fallback);
    }

    @Override
    public ItemDisplayContext getValue(ResourceLocation key) {
        ItemDisplayContext context = MADE.get(key);
        return context != null ? context : super.getValue(key);
    }

    @Override
    public boolean containsKey(ResourceLocation key) {
        return MADE.containsKey(key) || super.containsKey(key);
    }
}
