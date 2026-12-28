package dev.universalcraft.legacy.forge.fml.common.registry;

import dev.universalcraft.legacy.Legacy;
import net.minecraft.resources.Identifier;

public class EntityRegistry {
    public static void registerModEntity(Identifier id, Class<?> type, String name, int number, Object mod, int range, int frequency, boolean velocity) {
        Legacy.unsupported("entities: " + id);
    }
}
