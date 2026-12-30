package net.neoforged.neoforge.attachment;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.Tag;
import org.jetbrains.annotations.Nullable;

/** Reads and writes an attachment, as in NeoForge 1.21.1. {@code write} may answer null for "nothing to save". */
public interface IAttachmentSerializer<S extends Tag, T> {
    T read(IAttachmentHolder holder, S tag, HolderLookup.Provider registries);

    @Nullable
    S write(T attachment, HolderLookup.Provider registries);
}
