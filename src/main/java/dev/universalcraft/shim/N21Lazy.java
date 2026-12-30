package dev.universalcraft.shim;

import java.util.function.Supplier;

/** Cached supplier used by NeoForge 1.21.1's Lazy API, retained for runtime mods on 26.4. */
public final class N21Lazy<T> implements Supplier<T> {
    private final Supplier<T> delegate;
    private volatile T cachedValue;

    private N21Lazy(Supplier<T> delegate) {
        this.delegate = delegate;
    }

    public static <T> N21Lazy<T> of(Supplier<T> delegate) {
        return new N21Lazy<>(delegate);
    }

    public synchronized void invalidate() {
        cachedValue = null;
    }

    @Override
    public T get() {
        T value = cachedValue;
        if (value != null) return value;
        synchronized (this) {
            value = cachedValue;
            if (value == null) {
                value = delegate.get();
                if (value == null) throw new IllegalStateException("Supplier returned null: " + delegate);
                cachedValue = value;
            }
        }
        return value;
    }
}
