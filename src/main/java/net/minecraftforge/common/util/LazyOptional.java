// Parts of this file follow Minecraft Forge (LGPL-2.1-only), Copyright (c) Forge Development LLC and contributors.
// Changed for UniversalCraft; see THIRD-PARTY.md.
package net.minecraftforge.common.util;

import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;

/**
 * A value made on first use that its owner can withdraw. Once invalidated it is empty for good and its listeners have
 * been told, so holders of capabilities can drop references to block entities that are gone.
 */
public class LazyOptional<T> {
    private static final LazyOptional<Void> EMPTY = new LazyOptional<>(null);

    private final NonNullSupplier<T> supplier;
    private final Object lock = new Object();
    private volatile T resolved;
    private volatile boolean valid = true;
    private final Set<NonNullConsumer<LazyOptional<T>>> listeners = new CopyOnWriteArraySet<>();

    private LazyOptional(NonNullSupplier<T> supplier) {
        this.supplier = supplier;
    }

    public static <T> LazyOptional<T> of(NonNullSupplier<T> supplier) {
        return supplier == null ? empty() : new LazyOptional<>(supplier);
    }

    @SuppressWarnings("unchecked")
    public static <T> LazyOptional<T> empty() {
        return (LazyOptional<T>) EMPTY;
    }

    @SuppressWarnings("unchecked")
    public <X> LazyOptional<X> cast() {
        return (LazyOptional<X>) this;
    }

    private T value() {
        if (!valid || supplier == null) return null;
        T v = resolved;
        if (v != null) return v;
        synchronized (lock) {
            if (resolved == null) {
                T made = supplier.get();
                if (made == null) throw new IllegalStateException("Supplier should not return null value");
                resolved = made;
            }
            return resolved;
        }
    }

    public boolean isPresent() {
        return value() != null;
    }

    public void ifPresent(NonNullConsumer<? super T> consumer) {
        Objects.requireNonNull(consumer);
        T v = value();
        if (v != null) consumer.accept(v);
    }

    public <U> LazyOptional<U> lazyMap(NonNullFunction<? super T, ? extends U> mapper) {
        Objects.requireNonNull(mapper);
        return isPresent() ? of(() -> mapper.apply(value())) : empty();
    }

    public <U> Optional<U> map(NonNullFunction<? super T, ? extends U> mapper) {
        Objects.requireNonNull(mapper);
        T v = value();
        return v == null ? Optional.empty() : Optional.of(mapper.apply(v));
    }

    public Optional<T> filter(NonNullPredicate<? super T> predicate) {
        Objects.requireNonNull(predicate);
        T v = value();
        return v != null && predicate.test(v) ? Optional.of(v) : Optional.empty();
    }

    public Optional<T> resolve() {
        return Optional.ofNullable(value());
    }

    public T orElse(T other) {
        T v = value();
        return v != null ? v : other;
    }

    public T orElseGet(NonNullSupplier<? extends T> other) {
        T v = value();
        return v != null ? v : other.get();
    }

    public <X extends Throwable> T orElseThrow(NonNullSupplier<? extends X> exception) throws X {
        T v = value();
        if (v != null) return v;
        throw exception.get();
    }

    /** Runs the listener when this is invalidated; at once if it already holds nothing. */
    public void addListener(NonNullConsumer<LazyOptional<T>> listener) {
        if (isPresent()) listeners.add(listener);
        else listener.accept(this);
    }

    public void removeListener(NonNullConsumer<LazyOptional<T>> listener) {
        listeners.remove(listener);
    }

    public void invalidate() {
        if (!valid || this == EMPTY) return;
        valid = false;
        for (NonNullConsumer<LazyOptional<T>> l : listeners) l.accept(this);
        listeners.clear();
    }
}
