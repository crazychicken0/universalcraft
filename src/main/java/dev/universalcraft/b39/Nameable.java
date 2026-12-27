package dev.universalcraft.b39;

import net.minecraft.resources.ResourceKey;

/** An item or block, told the key it is being registered under. */
public interface Nameable {
    void universalcraft$name(ResourceKey<?> key);
}
