package dev.universalcraft.legacy.game;

import net.minecraft.resources.Identifier;

public final class LId {
    public static Identifier create(String id) {
        return Identifier.parse(id.toLowerCase(java.util.Locale.ROOT));
    }

    public static Identifier create(String namespace, String path) {
        return Identifier.fromNamespaceAndPath(namespace.toLowerCase(java.util.Locale.ROOT), path.toLowerCase(java.util.Locale.ROOT));
    }

    public static String func_110624_b(Identifier id) {
        return id.getNamespace();
    }

    public static String func_110623_a(Identifier id) {
        return id.getPath();
    }
}
