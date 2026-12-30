package dev.universalcraft.shim;

import com.mojang.datafixers.util.Either;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;

import java.util.Optional;

/** 1.21.1's EitherHolder wrapper, retained for JukeboxPlayable constructors after the wrapper class was removed. */
public final class OldEitherHolder<T> {
    private final Optional<Holder<T>> holder;
    private final ResourceKey<T> key;

    public OldEitherHolder(Holder<T> holder) {
        this(Optional.of(holder), holder.unwrapKey().orElseThrow());
    }

    public OldEitherHolder(ResourceKey<T> key) {
        this(Optional.empty(), key);
    }

    public OldEitherHolder(Optional<Holder<T>> holder, ResourceKey<T> key) {
        this.holder = holder;
        this.key = key;
    }

    public static <T> OldEitherHolder<T> fromEither(Either<Holder<T>, ResourceKey<T>> either) {
        return either.map(OldEitherHolder::new, OldEitherHolder::new);
    }

    public Optional<Holder<T>> holder() { return holder; }
    public ResourceKey<T> key() { return key; }
}
