package dev.universalcraft.shim;

import net.minecraft.resources.Identifier;

import java.util.List;
import java.util.stream.Stream;

/** The model and property thresholds used when an old resource generator writes an item override. */
public record ModelsItemOverride(Identifier model, List<Predicate> predicates) {
    public ModelsItemOverride {
        predicates = List.copyOf(predicates);
    }

    public Identifier getModel() {
        return model;
    }

    public Stream<Predicate> getPredicates() {
        return predicates.stream();
    }

    public record Predicate(Identifier property, float value) {
        public Identifier getProperty() {
            return property;
        }

        public float getValue() {
            return value;
        }
    }
}
