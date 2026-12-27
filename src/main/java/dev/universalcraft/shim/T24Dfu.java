package dev.universalcraft.shim;

import com.mojang.serialization.DataResult;

import java.util.function.Consumer;

/** tinkers24: members of DataFixerUpper's DataResult that the version since 1.20.5 dropped. */
public final class T24Dfu {
    private T24Dfu() {
    }

    /** The old getOrThrow(allowPartial, onError): the partial result of an error only if allowed. */
    public static Object getOrThrow(DataResult<?> result, boolean allowPartial, Consumer<String> onError) {
        if (result instanceof DataResult.Error<?> error) {
            String message = error.message();
            onError.accept(message);
            if (allowPartial && error.partialValue().isPresent()) return error.partialValue().get();
            throw new RuntimeException(message);
        }
        return result.getOrThrow();
    }

    public static DataResult<?> error(String message) {
        return DataResult.error(() -> message);
    }

    public static DataResult<?> errorPartial(String message, Object partial) {
        return DataResult.error(() -> message, partial);
    }
}