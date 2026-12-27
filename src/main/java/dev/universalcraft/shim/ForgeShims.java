package dev.universalcraft.shim;

import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;

/** Small methods Forge itself added to the game's classes. */
public final class ForgeShims {
    public static ResourceLocation id(String namespace, String path) {
        return ResourceLocation.fromNamespaceAndPath(namespace, path);
    }

    public static ResourceLocation gameId(String path) {
        return ResourceLocation.withDefaultNamespace(path);
    }

    public static ResourceLocation parseId(String id) {
        return ResourceLocation.parse(id);
    }

    public static Object value(Holder<?> holder) {
        return holder.value();
    }
}
