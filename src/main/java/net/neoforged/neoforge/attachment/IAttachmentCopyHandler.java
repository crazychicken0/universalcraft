package net.neoforged.neoforge.attachment;

import net.minecraft.core.HolderLookup;
import org.jetbrains.annotations.Nullable;

/** Copies an attachment to another holder; null copies nothing. */
@FunctionalInterface
public interface IAttachmentCopyHandler<T> {
    @Nullable
    T copy(T attachment, IAttachmentHolder holder, HolderLookup.Provider registries);
}
