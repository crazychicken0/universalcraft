package dev.universalcraft.neo;

import net.neoforged.neoforgespi.language.IConfigurable;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/** A table of a neoforge.mods.toml, as mods are shown it. */
record NeoTable(Map<String, Object> values) implements IConfigurable {
    @Override
    @SuppressWarnings("unchecked")
    public <T> Optional<T> getConfigElement(String... key) {
        Object at = values;
        for (String k : key) at = at instanceof Map<?, ?> m ? m.get(k) : null;
        return Optional.ofNullable((T) at);
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<? extends IConfigurable> getConfigList(String... key) {
        return this.<Object>getConfigElement(key).map(o -> o instanceof List<?> l
                ? l.stream().filter(Map.class::isInstance).map(m -> new NeoTable((Map<String, Object>) m)).toList() : List.<NeoTable>of()).orElse(List.of());
    }
}
