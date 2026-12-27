package net.minecraftforge.common.capabilities;

import net.minecraftforge.common.util.LazyOptional;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** A kind of thing an object can offer, compared by identity. One exists per type name; see {@link CapabilityManager}. */
public class Capability<T> {
    private final String name;
    private boolean registered;
    private final List<Consumer<Capability<T>>> listeners = new ArrayList<>();

    Capability(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public <R> LazyOptional<R> orEmpty(Capability<R> toCheck, LazyOptional<T> instance) {
        return this == toCheck ? instance.cast() : LazyOptional.empty();
    }

    public boolean isRegistered() {
        return registered;
    }

    /** Runs the listener once the capability is registered; at once if it already is. */
    public synchronized Capability<T> addListener(Consumer<Capability<T>> listener) {
        if (registered) listener.accept(this);
        else listeners.add(listener);
        return this;
    }

    synchronized void markRegistered() {
        if (registered) return;
        registered = true;
        listeners.forEach(l -> l.accept(this));
        listeners.clear();
    }

    @Override
    public String toString() {
        return "Capability[" + name + "]";
    }
}
