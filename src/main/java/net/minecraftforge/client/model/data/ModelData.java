package net.minecraftforge.client.model.data;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Forge 1.20.1's extra data a block entity gives its block's model: properties and their values, written from its
 * signatures. Immutable; {@link #derive()} starts a builder with the same values.
 */
public final class ModelData {
    public static final ModelData EMPTY = new ModelData(Map.of());

    private final Map<ModelProperty<?>, Object> values;

    private ModelData(Map<ModelProperty<?>, Object> values) {
        this.values = values;
    }

    public Set<ModelProperty<?>> getProperties() {
        return Collections.unmodifiableSet(values.keySet());
    }

    public boolean has(ModelProperty<?> property) {
        return values.containsKey(property);
    }

    @SuppressWarnings("unchecked")
    public <T> T get(ModelProperty<T> property) {
        return (T) values.get(property);
    }

    public Builder derive() {
        return new Builder(values);
    }

    public static Builder builder() {
        return new Builder(Map.of());
    }

    public static <T> ModelData of(ModelProperty<T> property, T value) {
        return builder().with(property, value).build();
    }

    public static final class Builder {
        private final Map<ModelProperty<?>, Object> values = new IdentityHashMap<>();

        private Builder(Map<ModelProperty<?>, Object> from) {
            values.putAll(from);
        }

        /** A value the property does not accept is refused, as Forge does. */
        public <T> Builder with(ModelProperty<T> property, T value) {
            if (!property.test(value)) throw new IllegalArgumentException("Value " + value + " is not valid for property " + property);
            values.put(property, value);
            return this;
        }

        public ModelData build() {
            return values.isEmpty() ? EMPTY : new ModelData(new IdentityHashMap<>(values));
        }
    }
}

