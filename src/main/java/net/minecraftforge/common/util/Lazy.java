package net.minecraftforge.common.util;

import java.util.function.Supplier;

/** A value made on first use and then kept. */
public interface Lazy<T> extends Supplier<T> {
    static <T> Lazy<T> of(Supplier<T> supplier) {
        return new Lazy<>() {
            private Supplier<T> source = supplier;
            private T value;

            @Override
            public T get() {
                if (source != null) {
                    value = source.get();
                    source = null;
                }
                return value;
            }
        };
    }

    static <T> Lazy<T> concurrentOf(Supplier<T> supplier) {
        return new Lazy<>() {
            private volatile Supplier<T> source = supplier;
            private volatile T value;

            @Override
            public T get() {
                if (source != null) {
                    synchronized (this) {
                        if (source != null) {
                            value = source.get();
                            source = null;
                        }
                    }
                }
                return value;
            }
        };
    }
}
