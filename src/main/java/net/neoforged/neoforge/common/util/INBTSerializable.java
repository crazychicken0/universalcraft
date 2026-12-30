package net.neoforged.neoforge.common.util;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.Tag;

/** Something that saves itself to a tag, as in NeoForge 1.21.1. */
public interface INBTSerializable<T extends Tag> {
    T serializeNBT(HolderLookup.Provider registries);

    void deserializeNBT(HolderLookup.Provider registries, T tag);
}
