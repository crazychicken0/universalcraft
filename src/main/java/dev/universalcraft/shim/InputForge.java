package dev.universalcraft.shim;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.client.settings.IKeyConflictContext;
import net.minecraftforge.client.settings.KeyConflictContext;

/** Forge's KeyMapping additions (rules in gui.rules). */
public final class InputForge {
    private InputForge() {}

    private static final Map<KeyMapping, IKeyConflictContext> CONTEXTS = Collections.synchronizedMap(new WeakHashMap<>());

    /**
     * new KeyMapping(name, conflictContext, key, category). The key is already in this game's numbers (the mod made it
     * through InputConstants, whose calls input2.rules translates), so it is passed on as it is.
     */
    public static KeyMapping keyMapping(String name, IKeyConflictContext context, InputConstants.Key key, String category) {
        KeyMapping k = new KeyMapping(name, key.getType(), key.getValue(), InputBridge.category(category));
        rememberContext(k, context);
        return k;
    }

    static void rememberContext(KeyMapping key, IKeyConflictContext context) {
        CONTEXTS.put(key, context);
    }

    /** The mapping's current context. Forge's default is UNIVERSAL. */
    public static IKeyConflictContext contextOf(KeyMapping key) {
        IKeyConflictContext c = CONTEXTS.get(key);
        return c == null ? KeyConflictContext.UNIVERSAL : c;
    }

    /** NeoForge 1.21.1's KeyMapping(name, conflictContext, modifier, type, code, category). */
    public static KeyMapping keyMappingModified(String name, IKeyConflictContext context, Object modifier,
                                                InputConstants.Type type, int code, String category) {
        KeyMapping k = keyMapping(name, context, type.getOrCreate(InputKeys.bindingKey(type, code)), category);
        MODIFIERS.put(k, String.valueOf(modifier));
        return k;
    }

    /** KeyMapping(name, conflictContext, type, code, category) */
    public static KeyMapping keyMappingTyped(String name, IKeyConflictContext context, InputConstants.Type type, int code, String category) {
        return keyMapping(name, context, type.getOrCreate(InputKeys.bindingKey(type, code)), category);
    }

    private static final java.util.Map<KeyMapping, String> MODIFIERS = new java.util.WeakHashMap<>();

    /** Whether the key that has to be held with this one is held. One bound without a modifier needs none. */
    public static boolean modifierHeld(KeyMapping key) {
        int need = switch (MODIFIERS.getOrDefault(key, "NONE")) {
            case "SHIFT" -> 1;
            case "CONTROL" -> 2;
            case "ALT" -> 4;
            default -> 0;
        };
        return (InputKeys.currentMods() & need) == need;
    }
}
