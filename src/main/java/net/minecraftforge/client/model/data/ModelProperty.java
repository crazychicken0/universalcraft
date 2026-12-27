package net.minecraftforge.client.model.data;

import java.util.function.Predicate;

/** A key of {@link ModelData}, compared by identity, with the values it accepts. Forge 1.20.1's, from its signatures. */
public class ModelProperty<T> implements Predicate<T> {
    private final Predicate<T> predicate;

    public ModelProperty() {
        this(v -> true);
    }

    public ModelProperty(Predicate<T> predicate) {
        this.predicate = predicate;
    }

    @Override
    public boolean test(T value) {
        return predicate.test(value);
    }
}

