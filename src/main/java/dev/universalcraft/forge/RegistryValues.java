package dev.universalcraft.forge;

import net.minecraft.core.Registry;

/**
 * tinkers15: turns a registry entry as a mod has it into the one the game keeps, and back, where they are not the same
 * object. On 1.21.10 they always are; the 26.4 copy (fabric-26) turns old recipe serializers, which can no longer be
 * the game's RecipeSerializer, into RecipeSerializers and back. The Forge layer's registries ask it.
 */
public final class RegistryValues {
    private RegistryValues() { }

    /** The entry to put into the game's registry for the one a mod registers. */
    public static Object toGame(Registry<?> registry, Object value) {
        return value;
    }

    /** The entry a mod expects for one the game's registry holds. */
    public static Object toMod(Registry<?> registry, Object value) {
        return value;
    }
}
