package dev.universalcraft.shim;

import java.util.function.Predicate;
import net.minecraft.resources.Identifier;

/** Root-test signature stub for the target-only NeoResourceConditions shim. */
public final class NeoResourceConditions {
    private NeoResourceConditions() { }

    public static void registerSimple(Identifier id, Predicate<String> predicate) { }
}
