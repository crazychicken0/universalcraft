package net.neoforged.neoforge.attachment;

import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * What can carry attachments: here every entity, block entity, chunk and level, through UniversalCraft's mixins, which
 * only say where theirs are kept.
 */
public interface IAttachmentHolder {
    /** Where the attachments of a game object are kept. A mod's own holder overrides the methods below instead. */
    default AttachmentHolder universalcraft$attachments() {
        throw new UnsupportedOperationException(getClass() + " keeps no attachments");
    }

    default boolean hasAttachments() {
        return universalcraft$attachments().hasAttachments();
    }

    default boolean hasData(AttachmentType<?> type) {
        return universalcraft$attachments().hasData(type);
    }

    default <T> boolean hasData(Supplier<AttachmentType<T>> type) {
        return hasData(type.get());
    }

    default <T> T getData(AttachmentType<T> type) {
        return universalcraft$attachments().getData(type);
    }

    default <T> T getData(Supplier<AttachmentType<T>> type) {
        return getData(type.get());
    }

    default <T> Optional<T> getExistingData(AttachmentType<T> type) {
        return Optional.ofNullable(getExistingDataOrNull(type));
    }

    default <T> Optional<T> getExistingData(Supplier<AttachmentType<T>> type) {
        return getExistingData(type.get());
    }

    default <T> @Nullable T getExistingDataOrNull(AttachmentType<T> type) {
        return hasData(type) ? getData(type) : null;
    }

    default <T> @Nullable T getExistingDataOrNull(Supplier<AttachmentType<T>> type) {
        return getExistingDataOrNull(type.get());
    }

    default <T> @Nullable T setData(AttachmentType<T> type, T data) {
        return universalcraft$attachments().setData(type, data);
    }

    default <T> @Nullable T setData(Supplier<AttachmentType<T>> type, T data) {
        return setData(type.get(), data);
    }

    default <T> @Nullable T removeData(AttachmentType<T> type) {
        return universalcraft$attachments().removeData(type);
    }

    default <T> @Nullable T removeData(Supplier<AttachmentType<T>> type) {
        return removeData(type.get());
    }

    default void syncData(AttachmentType<?> type) { }

    default void syncData(Supplier<? extends AttachmentType<?>> type) {
        syncData(type.get());
    }
}
