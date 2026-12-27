package dev.universalcraft.shim;

import net.minecraft.commands.synchronization.ArgumentTypeInfo;
import net.minecraft.commands.synchronization.ArgumentTypeInfos;

/**
 * mantle27 (1.21.10): Forge's ArgumentTypeInfos.registerByClass (rule in mantle27.rules). Forge made the game's
 * by-class map reachable so that a mod's argument class finds the info that serializes it in the command packet; the
 * mod registers the info itself. 26.4 has no such classes: there M27ArgumentTypeInfos takes this call.
 */
public final class M27Commands {
    private M27Commands() { }

    public static ArgumentTypeInfo<?, ?> registerByClass(Class<?> infoClass, ArgumentTypeInfo<?, ?> info) {
        synchronized (ArgumentTypeInfos.class) {
            @SuppressWarnings("unchecked")
            java.util.Map<Class<?>, ArgumentTypeInfo<?, ?>> byClass = (java.util.Map<Class<?>, ArgumentTypeInfo<?, ?>>) (Object) ArgumentTypeInfos.BY_CLASS;
            byClass.put(infoClass, info);
        }
        return info;
    }
}
