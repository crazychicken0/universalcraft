package net.neoforged.neoforge.attachment;

import dev.universalcraft.neo.NeoAttachments;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import org.jetbrains.annotations.Nullable;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Keeps attachments. Saved ones are read when first asked for, because a block entity or chunk is loaded before it has a
 * level; whatever cannot be read (its mod is gone, or fails) stays as it was saved and is written back.
 */
public abstract class AttachmentHolder implements IAttachmentHolder {
    public static final String ATTACHMENTS_NBT_KEY = "neoforge:attachments";

    @Nullable Map<AttachmentType<?>, Object> attachments;
    private @Nullable CompoundTag unread;
    private boolean pending;

    @Override
    public AttachmentHolder universalcraft$attachments() {
        return this;
    }

    IAttachmentHolder getExposedHolder() {
        return this;
    }

    private Map<AttachmentType<?>, Object> map() {
        if (attachments == null) attachments = new IdentityHashMap<>(4);
        return attachments;
    }

    /** A copy without one key: CompoundTag.remove(String) has another shape in 26.4. */
    private static CompoundTag without(CompoundTag tag, String id) {
        CompoundTag out = new CompoundTag();
        for (String key : tag.keySet()) if (!key.equals(id)) out.put(key, tag.get(key));
        return out;
    }

    private void readPending() {
        if (!pending) return;
        pending = false;
        if (unread != null) deserializeAttachments(NeoAttachments.registries(getExposedHolder()), unread);
    }

    @Override
    public final boolean hasAttachments() {
        readPending();
        return attachments != null && !attachments.isEmpty();
    }

    @Override
    public final boolean hasData(AttachmentType<?> type) {
        Objects.requireNonNull(type);
        readPending();
        return attachments != null && attachments.containsKey(type);
    }

    @Override
    @SuppressWarnings("unchecked")
    public final <T> T getData(AttachmentType<T> type) {
        T value = getExistingDataOrNull(type);
        if (value == null) {
            value = Objects.requireNonNull(type.defaultValueSupplier.apply(getExposedHolder()), "default value of an attachment");
            map().put(type, value);
            NeoAttachments.used(getExposedHolder(), type, type.serializer != null, type.syncHandler != null);
        }
        return value;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> @Nullable T getExistingDataOrNull(AttachmentType<T> type) {
        Objects.requireNonNull(type);
        readPending();
        return attachments == null ? null : (T) attachments.get(type);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> @Nullable T setData(AttachmentType<T> type, T data) {
        Objects.requireNonNull(type);
        Objects.requireNonNull(data);
        readPending();
        T old = (T) map().put(type, data);
        NeoAttachments.used(getExposedHolder(), type, type.serializer != null, type.syncHandler != null);
        NeoAttachments.changed(getExposedHolder());
        return old;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> @Nullable T removeData(AttachmentType<T> type) {
        Objects.requireNonNull(type);
        readPending();
        if (unread != null) {
            String id = NeoAttachments.id(type);
            if (id != null) unread = without(unread, id);
        }
        if (attachments == null) return null;
        T old = (T) attachments.remove(type);
        if (old != null) NeoAttachments.changed(getExposedHolder());
        return old;
    }

    @SuppressWarnings("unchecked")
    public final @Nullable CompoundTag serializeAttachments(HolderLookup.Provider registries) {
        CompoundTag out = unread == null ? new CompoundTag() : unread.copy();
        if (attachments != null) {
            for (Map.Entry<AttachmentType<?>, Object> e : attachments.entrySet()) {
                IAttachmentSerializer<?, Object> serializer = (IAttachmentSerializer<?, Object>) e.getKey().serializer;
                String id = serializer == null ? null : NeoAttachments.id(e.getKey());
                if (id == null) continue;
                try {
                    Tag tag = serializer.write(e.getValue(), registries);
                    if (tag == null) out = without(out, id);
                    else out.put(id, tag);
                } catch (RuntimeException | LinkageError error) {
                    NeoAttachments.failed("save", id, error);
                }
            }
        }
        return out.isEmpty() ? null : out;
    }

    protected final void deserializeAttachments(HolderLookup.Provider registries, CompoundTag tag) {
        CompoundTag left = tag.copy();
        for (String id : List.copyOf(tag.keySet())) {
            AttachmentType<?> type = NeoAttachments.type(id);
            if (type != null && type.serializer != null && read(type, id, tag.get(id), registries)) left = without(left, id);
        }
        unread = left.isEmpty() ? null : left;
    }

    @SuppressWarnings("unchecked")
    private boolean read(AttachmentType<?> type, String id, Tag tag, HolderLookup.Provider registries) {
        try {
            Object value = ((IAttachmentSerializer<Tag, Object>) type.serializer).read(getExposedHolder(), tag, registries);
            if (value == null) return false;
            map().put(type, value);
            return true;
        } catch (RuntimeException | LinkageError error) {
            NeoAttachments.failed("read", id, error);
            return false;
        }
    }

    /** Takes what was saved, to be read when it is first asked for. */
    public final void universalcraft$load(@Nullable CompoundTag saved) {
        attachments = null;
        unread = saved == null || saved.isEmpty() ? null : saved.copy();
        pending = unread != null;
    }

    /** Copies what lives on when a player respawns: all that can be saved, or after a death only what asks for it. */
    @SuppressWarnings("unchecked")
    public final void universalcraft$copyFrom(AttachmentHolder from, HolderLookup.Provider registries, boolean death) {
        from.readPending();
        readPending();
        if (!death && from.unread != null) unread = from.unread.copy();
        if (from.attachments == null) return;
        from.attachments.forEach((type, value) -> {
            if (type.serializer == null || death && !type.copyOnDeath) return;
            Object copy = ((AttachmentType<Object>) type).copyHandler.copy(value, getExposedHolder(), registries);
            if (copy != null) map().put(type, copy);
        });
    }

    /** Moves everything over, for a chunk that turns from the one being generated or loaded into the one in the level. */
    public final void universalcraft$moveFrom(AttachmentHolder from) {
        attachments = from.attachments;
        unread = from.unread;
        pending = from.pending;
    }

    /** The attachments of an object that is a holder itself and is what attachments are told they belong to. */
    public static class AsField extends AttachmentHolder {
        private final IAttachmentHolder exposedHolder;

        public AsField(IAttachmentHolder exposedHolder) {
            this.exposedHolder = exposedHolder;
        }

        @Override
        IAttachmentHolder getExposedHolder() {
            return exposedHolder;
        }

        public void deserializeInternal(HolderLookup.Provider registries, CompoundTag tag) {
            deserializeAttachments(registries, tag);
        }
    }
}
