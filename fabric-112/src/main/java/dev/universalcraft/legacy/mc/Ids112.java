package dev.universalcraft.legacy.mc;

import net.minecraft.util.Identifier;

/** Identifier factories that 1.12.2's ResourceLocation lacks. */
public final class Ids112 {
    private Ids112() { }

    public static Identifier of(String namespace, String path) {
        return new Identifier(namespace, path);
    }
}