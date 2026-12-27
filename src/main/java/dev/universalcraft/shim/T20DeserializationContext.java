package dev.universalcraft.shim;

import net.minecraft.resources.ResourceLocation;

/**
 * 1.20.1's DeserializationContext (class_5257), as far as a mod only passes it on. The game's codec does not say which
 * advancement is being read, so asking for that is an error rather than a made-up id.
 */
public class T20DeserializationContext {
    T20DeserializationContext() {
    }

    public ResourceLocation getAdvancementId() {
        return method_27795();
    }

    /** getAdvancementId */
    public ResourceLocation method_27795() {
        throw new UnsupportedOperationException("UniversalCraft: the advancement id is not known while its trigger is read");
    }
}
