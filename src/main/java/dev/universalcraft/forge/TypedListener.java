package dev.universalcraft.forge;

import java.util.function.Consumer;

/** A lambda listener together with its event type. The converter wraps listeners in this; see core.ForgeAdapter. */
public record TypedListener<T>(Consumer<T> action, Class<?> type) implements Consumer<T> {
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static Consumer of(Consumer action, Class type) {
        return new TypedListener(action, type);
    }

    @Override
    public void accept(T event) {
        action.accept(event);
    }
}
