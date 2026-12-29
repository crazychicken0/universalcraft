package dev.universalcraft.legacy;

import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import java.util.Iterator;
import java.util.function.Function;

/** The old view of one of the game's registries, holding the old objects. */
public class RegistryNamespaced<G, V> implements Iterable<V> {
    private final Registry<G> game;
    private final Function<G, V> old;
    private final Function<V, Identifier> name;

    RegistryNamespaced(Registry<G> game, Function<G, V> old, Function<V, Identifier> name) {
        this.game = game;
        this.old = old;
        this.name = name;
    }

    public Object func_82594_a(Object id) {
        return game.getOptional((Identifier) id).map(old).orElse(null);
    }

    @SuppressWarnings("unchecked")
    public Object func_177774_c(Object value) {
        return name.apply((V) value);
    }

    public boolean func_148741_d(Object id) {
        return game.containsKey((Identifier) id);
    }

    @Override
    public Iterator<V> iterator() {
        return game.stream().map(old).iterator();
    }
}
