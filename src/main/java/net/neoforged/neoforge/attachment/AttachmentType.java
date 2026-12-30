package net.neoforged.neoforge.attachment;

import com.mojang.serialization.Codec;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.util.INBTSerializable;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

/** A kind of data that mods attach to entities, block entities, chunks and levels, with NeoForge 1.21.1's builder. */
public final class AttachmentType<T> {
    final Function<IAttachmentHolder, T> defaultValueSupplier;
    final @Nullable IAttachmentSerializer<?, T> serializer;
    final boolean copyOnDeath;
    final IAttachmentCopyHandler<T> copyHandler;
    final @Nullable AttachmentSyncHandler<T> syncHandler;

    private AttachmentType(Builder<T> builder) {
        this.defaultValueSupplier = builder.defaultValueSupplier;
        this.serializer = builder.serializer;
        this.copyOnDeath = builder.copyOnDeath;
        this.copyHandler = builder.copyHandler != null ? builder.copyHandler : byTag(builder.serializer);
        this.syncHandler = builder.syncHandler;
    }

    /** Without a copy handler a copy is what comes back from saving. */
    private static <S extends Tag, T> IAttachmentCopyHandler<T> byTag(@Nullable IAttachmentSerializer<S, T> serializer) {
        if (serializer == null) return (attachment, holder, registries) -> attachment;
        return (attachment, holder, registries) -> {
            S tag = serializer.write(attachment, registries);
            return tag == null ? null : serializer.read(holder, tag, registries);
        };
    }

    public static <T> Builder<T> builder(Supplier<T> defaultValue) {
        return builder(holder -> defaultValue.get());
    }

    public static <T> Builder<T> builder(Function<IAttachmentHolder, T> defaultValue) {
        return new Builder<>(defaultValue);
    }

    public static <S extends Tag, T extends INBTSerializable<S>> Builder<T> serializable(Supplier<T> defaultValue) {
        return serializable(holder -> defaultValue.get());
    }

    public static <S extends Tag, T extends INBTSerializable<S>> Builder<T> serializable(Function<IAttachmentHolder, T> defaultValue) {
        return builder(defaultValue).serialize(new IAttachmentSerializer<S, T>() {
            @Override
            public T read(IAttachmentHolder holder, S tag, HolderLookup.Provider registries) {
                T value = defaultValue.apply(holder);
                value.deserializeNBT(registries, tag);
                return value;
            }

            @Override
            public @Nullable S write(T attachment, HolderLookup.Provider registries) {
                return attachment.serializeNBT(registries);
            }
        });
    }

    public static class Builder<T> {
        private final Function<IAttachmentHolder, T> defaultValueSupplier;
        private @Nullable IAttachmentSerializer<?, T> serializer;
        private boolean copyOnDeath;
        private @Nullable IAttachmentCopyHandler<T> copyHandler;
        private @Nullable AttachmentSyncHandler<T> syncHandler;

        private Builder(Function<IAttachmentHolder, T> defaultValueSupplier) {
            this.defaultValueSupplier = Objects.requireNonNull(defaultValueSupplier);
        }

        public Builder<T> serialize(IAttachmentSerializer<?, T> serializer) {
            Objects.requireNonNull(serializer);
            if (this.serializer != null) throw new IllegalStateException("Serializer already set.");
            this.serializer = serializer;
            return this;
        }

        public Builder<T> serialize(Codec<T> codec) {
            return serialize(codec, value -> true);
        }

        public Builder<T> serialize(Codec<T> codec, Predicate<? super T> shouldSerialize) {
            Objects.requireNonNull(codec);
            Objects.requireNonNull(shouldSerialize);
            return serialize(new IAttachmentSerializer<Tag, T>() {
                @Override
                public T read(IAttachmentHolder holder, Tag tag, HolderLookup.Provider registries) {
                    return codec.parse(registries.createSerializationContext(NbtOps.INSTANCE), tag)
                            .getOrThrow(error -> new IllegalStateException("Cannot read attachment data: " + error));
                }

                @Override
                public @Nullable Tag write(T attachment, HolderLookup.Provider registries) {
                    if (!shouldSerialize.test(attachment)) return null;
                    return codec.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), attachment)
                            .getOrThrow(error -> new IllegalStateException("Cannot write attachment data: " + error));
                }
            });
        }

        public Builder<T> copyOnDeath() {
            if (serializer == null) throw new IllegalStateException("copyOnDeath requires a serializer");
            copyOnDeath = true;
            return this;
        }

        public Builder<T> copyHandler(IAttachmentCopyHandler<T> handler) {
            if (serializer == null) throw new IllegalStateException("copyHandler requires a serializer");
            copyHandler = Objects.requireNonNull(handler);
            return this;
        }

        public Builder<T> sync(AttachmentSyncHandler<T> handler) {
            syncHandler = Objects.requireNonNull(handler);
            return this;
        }

        public Builder<T> sync(StreamCodec<? super RegistryFriendlyByteBuf, T> codec) {
            return sync((holder, player) -> true, codec);
        }

        public Builder<T> sync(BiPredicate<IAttachmentHolder, ServerPlayer> sendToPlayer, StreamCodec<? super RegistryFriendlyByteBuf, T> codec) {
            Objects.requireNonNull(sendToPlayer);
            Objects.requireNonNull(codec);
            return sync(new AttachmentSyncHandler<T>() {
                @Override
                public boolean sendToPlayer(IAttachmentHolder holder, ServerPlayer to) {
                    return sendToPlayer.test(holder, to);
                }

                @Override
                public void write(RegistryFriendlyByteBuf buf, T attachment, boolean initialSync) {
                    codec.encode(buf, attachment);
                }

                @Override
                public T read(IAttachmentHolder holder, RegistryFriendlyByteBuf buf, @Nullable T previousValue) {
                    return codec.decode(buf);
                }
            });
        }

        public AttachmentType<T> build() {
            return new AttachmentType<>(this);
        }
    }
}
