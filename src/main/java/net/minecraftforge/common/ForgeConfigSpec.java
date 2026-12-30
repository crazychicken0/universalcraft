// Parts of this file follow Minecraft Forge (LGPL-2.1-only), Copyright (c) Forge Development LLC and contributors.
// Changed for UniversalCraft; see THIRD-PARTY.md.
package net.minecraftforge.common;

import dev.universalcraft.forge.ConfigFile;
import net.minecraftforge.fml.config.IConfigSpec;
import org.apache.commons.lang3.tuple.Pair;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/** A config file's layout: its values, their defaults, limits and comments. */
public class ForgeConfigSpec implements IConfigSpec<ForgeConfigSpec> {
    private static final Logger LOG = LoggerFactory.getLogger("UniversalCraft");

    private record Entry(List<String> path, Supplier<?> def, Predicate<Object> valid, Function<Object, Object> correct, String comment,
                         String translation, boolean worldRestart) { }

    private final Map<List<String>, Entry> entries;
    private final Map<List<String>, String> levelComments;
    private final Map<List<String>, String> levelTranslations;
    private final List<ConfigValue<?>> values;
    private Map<String, Object> data;
    private Path file;
    private Runnable onSave = () -> { };
    private boolean warned;

    private ForgeConfigSpec(Builder b) {
        entries = b.entries;
        levelComments = b.levelComments;
        levelTranslations = b.levelTranslations;
        values = b.values;
        values.forEach(v -> v.spec = this);
    }

    public String getLevelComment(List<String> path) {
        return levelComments.get(path);
    }

    public String getLevelTranslationKey(List<String> path) {
        return levelTranslations.get(path);
    }

    public boolean isLoaded() {
        return data != null;
    }

    /** Commented view used by NeoForge's editable-config bridge. */
    public com.electronwill.nightconfig.core.CommentedConfig loadedConfig() {
        if (data == null) throw new IllegalStateException("Config has not been loaded");
        return table(data);
    }

    public void afterReload() {
        values.forEach(ConfigValue::clearCache);
    }

    public void save() {
        if (data == null || file == null) throw new NullPointerException("Cannot save config value without assigned Config object present");
        write();
        afterReload();
        onSave.run();
    }

    /** Not part of Forge: reads a file, filling in and correcting values, and writes it back if anything changed. */
    public void load(Path from, Runnable whenSaved) {
        Map<String, Object> read = new LinkedHashMap<>();
        boolean exists = Files.exists(from);
        if (exists) {
            try {
                read = ConfigFile.parse(Files.readString(from));
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            } catch (IllegalArgumentException e) {
                throw new IllegalStateException("Failed loading config file " + from + ": " + e.getMessage(), e);
            }
        }
        file = from;
        onSave = whenSaved;
        data = new LinkedHashMap<>();
        boolean changed = !exists;
        for (Entry e : entries.values()) {
            Object old = tables(find(read, e.path));
            Object value = old;
            if (!e.valid.test(old)) {
                value = e.correct.apply(old);
                changed = true;
                if (old != null) LOG.warn("Incorrect key {} in {} was corrected from {} to {}", String.join(".", e.path), from.getFileName(), old, value);
            }
            put(data, e.path, value);
        }
        if (changed) write();
        afterReload();
    }

    /** Tables inside a list are configs of their own to a mod, as NightConfig reads them. */
    private static Object tables(Object value) {
        if (!(value instanceof java.util.List<?> list)) return value;
        java.util.List<Object> out = new java.util.ArrayList<>(list.size());
        for (Object item : list) out.add(item instanceof Map<?, ?> map ? table(map) : tables(item));
        return out;
    }

    private static com.electronwill.nightconfig.core.CommentedConfig table(Map<?, ?> map) {
        var config = com.electronwill.nightconfig.core.CommentedConfig.inMemory();
        map.forEach((k, v) -> config.set(java.util.List.of(String.valueOf(k)), v instanceof Map<?, ?> m ? table(m) : tables(v)));
        return config;
    }

    @Override
    public void acceptConfig(com.electronwill.nightconfig.core.CommentedConfig config) {
        Map<String, Object> accepted = new LinkedHashMap<>();
        for (Entry e : entries.values()) {
            Object value = config.get(e.path);
            put(accepted, e.path, e.valid.test(value) ? value : e.correct.apply(value));
        }
        data = accepted;
        // From a file, saving goes back to it, as with Forge.
        if (config instanceof com.electronwill.nightconfig.core.file.FileConfig from) {
            file = from.getNioPath();
            onSave = () -> { };
        }
        afterReload();
    }

    /** Not part of Forge: forgets the loaded file, so values fall back to their defaults. */
    public void unload() {
        data = null;
        file = null;
        afterReload();
    }

    private void write() {
        String text = ConfigFile.write(data, path -> entries.containsKey(path) ? entries.get(path).comment : levelComments.get(path));
        try {
            Files.createDirectories(file.toAbsolutePath().getParent());
            Files.writeString(file, text);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not write config file " + file, e);
        }
    }

    private static Object find(Map<?, ?> table, List<String> path) {
        Object at = table;
        for (String key : path) {
            if (!(at instanceof Map<?, ?> m)) return null;
            at = m.get(key);
        }
        return at;
    }

    @SuppressWarnings("unchecked")
    private static void put(Map<String, Object> table, List<String> path, Object value) {
        for (String key : path.subList(0, path.size() - 1)) {
            table = (Map<String, Object>) table.computeIfAbsent(key, k -> new LinkedHashMap<String, Object>());
        }
        table.put(path.get(path.size() - 1), value);
    }

    public static class Builder {
        private final Map<List<String>, Entry> entries = new LinkedHashMap<>();
        private final Map<List<String>, String> levelComments = new HashMap<>();
        private final Map<List<String>, String> levelTranslations = new HashMap<>();
        private final List<ConfigValue<?>> values = new ArrayList<>();
        private List<String> current = List.of();
        private List<String> comment = List.of();
        private String translation;
        private boolean worldRestart;

        private static List<String> split(String path) {
            return List.of(path.split("\\."));
        }

        private <V extends ConfigValue<?>> V add(List<String> path, Supplier<?> def, Predicate<Object> valid, Function<Object, Object> correct,
                                                 String note, Function<List<String>, V> make) {
            List<String> full = new ArrayList<>(current);
            full.addAll(path);
            List<String> lines = new ArrayList<>(comment);
            if (note != null) lines.add(note);
            Entry e = new Entry(List.copyOf(full), def, valid, correct == null ? o -> def.get() : correct,
                    lines.isEmpty() ? null : String.join("\n", lines), translation, worldRestart);
            entries.put(e.path, e); // as in Forge, a path defined twice keeps the later definition
            comment = List.of();
            translation = null;
            worldRestart = false;
            V value = make.apply(e.path);
            values.add(value);
            return value;
        }

        public <T> ConfigValue<T> define(String path, T defaultValue) {
            return define(split(path), defaultValue);
        }

        public <T> ConfigValue<T> define(List<String> path, T defaultValue) {
            return define(path, defaultValue, o -> o != null && defaultValue.getClass().isAssignableFrom(o.getClass()));
        }

        public <T> ConfigValue<T> define(String path, T defaultValue, Predicate<Object> validator) {
            return define(split(path), defaultValue, validator);
        }

        public <T> ConfigValue<T> define(List<String> path, T defaultValue, Predicate<Object> validator) {
            return define(path, () -> defaultValue, validator);
        }

        public <T> ConfigValue<T> define(String path, Supplier<T> defaultSupplier, Predicate<Object> validator) {
            return define(split(path), defaultSupplier, validator);
        }

        public <T> ConfigValue<T> define(List<String> path, Supplier<T> defaultSupplier, Predicate<Object> validator) {
            return add(path, defaultSupplier, validator, null, null, p -> new ConfigValue<>(this, p, defaultSupplier));
        }

        public <T> ConfigValue<T> define(List<String> path, Supplier<T> defaultSupplier, Predicate<Object> validator, Class<?> type) {
            return define(path, defaultSupplier, validator);
        }

        private static boolean inRange(Object value, Comparable<?> min, Comparable<?> max) {
            if (min instanceof Number a && max instanceof Number b) {
                if (!(value instanceof Number n)) return false;
                return n.doubleValue() >= a.doubleValue() && n.doubleValue() <= b.doubleValue();
            }
            @SuppressWarnings("unchecked") Comparable<Object> low = (Comparable<Object>) min, high = (Comparable<Object>) max;
            return min.getClass().isInstance(value) && low.compareTo(value) <= 0 && high.compareTo(value) >= 0;
        }

        private <V extends ConfigValue<?>> V range(List<String> path, Supplier<?> def, Comparable<?> min, Comparable<?> max, String note,
                                                   Function<List<String>, V> make) {
            Function<Object, Object> clamp = o -> o instanceof Number n && min instanceof Number a && max instanceof Number b
                    ? n.doubleValue() < a.doubleValue() ? min : n.doubleValue() > b.doubleValue() ? max : def.get() : def.get();
            return add(path, def, o -> inRange(o, min, max), clamp, note, make);
        }

        public <V extends Comparable<? super V>> ConfigValue<V> defineInRange(String path, V defaultValue, V min, V max, Class<V> type) {
            return defineInRange(split(path), defaultValue, min, max, type);
        }

        public <V extends Comparable<? super V>> ConfigValue<V> defineInRange(List<String> path, V defaultValue, V min, V max, Class<V> type) {
            return defineInRange(path, (Supplier<V>) () -> defaultValue, min, max, type);
        }

        public <V extends Comparable<? super V>> ConfigValue<V> defineInRange(String path, Supplier<V> defaultSupplier, V min, V max, Class<V> type) {
            return defineInRange(split(path), defaultSupplier, min, max, type);
        }

        public <V extends Comparable<? super V>> ConfigValue<V> defineInRange(List<String> path, Supplier<V> defaultSupplier, V min, V max, Class<V> type) {
            if (min.compareTo(max) > 0) throw new IllegalArgumentException("Range min must be less than max.");
            return range(path, defaultSupplier, min, max, "Range: " + min + " ~ " + max, p -> new ConfigValue<>(this, p, defaultSupplier));
        }

        public <T> ConfigValue<T> defineInList(String path, T defaultValue, Collection<? extends T> acceptable) {
            return defineInList(split(path), defaultValue, acceptable);
        }

        public <T> ConfigValue<T> defineInList(String path, Supplier<T> defaultSupplier, Collection<? extends T> acceptable) {
            return defineInList(split(path), defaultSupplier, acceptable);
        }

        public <T> ConfigValue<T> defineInList(List<String> path, T defaultValue, Collection<? extends T> acceptable) {
            return defineInList(path, () -> defaultValue, acceptable);
        }

        public <T> ConfigValue<T> defineInList(List<String> path, Supplier<T> defaultSupplier, Collection<? extends T> acceptable) {
            return define(path, defaultSupplier, acceptable::contains);
        }

        private static boolean valid(Object o, Predicate<Object> element) {
            return o instanceof List<?> l && l.stream().allMatch(element);
        }

        private <T> ConfigValue<List<? extends T>> list(List<String> path, Supplier<List<? extends T>> def, Predicate<Object> element, boolean allowEmpty) {
            return add(path, def, o -> valid(o, element), o -> {
                if (!(o instanceof List<?> l) || l.isEmpty() && !allowEmpty) return def.get();
                List<?> kept = l.stream().filter(element).toList();
                return kept.isEmpty() ? def.get() : kept;
            }, null, p -> new ConfigValue<>(this, p, def));
        }

        public <T> ConfigValue<List<? extends T>> defineList(String path, List<? extends T> defaultValue, Predicate<Object> elementValidator) {
            return list(split(path), () -> defaultValue, elementValidator, false);
        }

        public <T> ConfigValue<List<? extends T>> defineList(String path, Supplier<List<? extends T>> defaultSupplier, Predicate<Object> elementValidator) {
            return list(split(path), defaultSupplier, elementValidator, false);
        }

        public <T> ConfigValue<List<? extends T>> defineList(List<String> path, List<? extends T> defaultValue, Predicate<Object> elementValidator) {
            return list(path, () -> defaultValue, elementValidator, false);
        }

        public <T> ConfigValue<List<? extends T>> defineList(List<String> path, Supplier<List<? extends T>> defaultSupplier, Predicate<Object> elementValidator) {
            return list(path, defaultSupplier, elementValidator, false);
        }

        public <T> ConfigValue<List<? extends T>> defineListAllowEmpty(String path, List<? extends T> defaultValue, Predicate<Object> elementValidator) {
            return list(split(path), () -> defaultValue, elementValidator, true);
        }

        public <T> ConfigValue<List<? extends T>> defineListAllowEmpty(String path, Supplier<List<? extends T>> defaultSupplier, Predicate<Object> elementValidator) {
            return list(split(path), defaultSupplier, elementValidator, true);
        }

        public <T> ConfigValue<List<? extends T>> defineListAllowEmpty(List<String> path, List<? extends T> defaultValue, Predicate<Object> elementValidator) {
            return list(path, () -> defaultValue, elementValidator, true);
        }

        public <T> ConfigValue<List<? extends T>> defineListAllowEmpty(List<String> path, Supplier<List<? extends T>> defaultSupplier, Predicate<Object> elementValidator) {
            return list(path, defaultSupplier, elementValidator, true);
        }

        private static <V extends Enum<V>> V constant(Object o, Class<V> type) {
            if (type.isInstance(o)) return type.cast(o);
            if (o instanceof String s) for (V v : type.getEnumConstants()) if (v.name().equalsIgnoreCase(s)) return v;
            return null;
        }

        @SafeVarargs
        public final <V extends Enum<V>> EnumValue<V> defineEnum(String path, V defaultValue, V... acceptable) {
            return defineEnum(split(path), defaultValue, acceptable);
        }

        @SafeVarargs
        public final <V extends Enum<V>> EnumValue<V> defineEnum(List<String> path, V defaultValue, V... acceptable) {
            return defineEnum(path, defaultValue, Arrays.asList(acceptable));
        }

        public <V extends Enum<V>> EnumValue<V> defineEnum(String path, V defaultValue) {
            return defineEnum(split(path), defaultValue);
        }

        public <V extends Enum<V>> EnumValue<V> defineEnum(List<String> path, V defaultValue) {
            return defineEnum(path, defaultValue, Arrays.asList(defaultValue.getDeclaringClass().getEnumConstants()));
        }

        public <V extends Enum<V>> EnumValue<V> defineEnum(String path, V defaultValue, Collection<V> acceptable) {
            return defineEnum(split(path), defaultValue, acceptable);
        }

        public <V extends Enum<V>> EnumValue<V> defineEnum(List<String> path, V defaultValue, Collection<V> acceptable) {
            Class<V> type = defaultValue.getDeclaringClass();
            return defineEnum(path, defaultValue, o -> o != null && acceptable.contains(constant(o, type)));
        }

        public <V extends Enum<V>> EnumValue<V> defineEnum(String path, V defaultValue, Predicate<Object> validator) {
            return defineEnum(split(path), defaultValue, validator);
        }

        public <V extends Enum<V>> EnumValue<V> defineEnum(List<String> path, V defaultValue, Predicate<Object> validator) {
            return defineEnum(path, () -> defaultValue, validator, defaultValue.getDeclaringClass());
        }

        public <V extends Enum<V>> EnumValue<V> defineEnum(String path, Supplier<V> defaultSupplier, Predicate<Object> validator, Class<V> type) {
            return defineEnum(split(path), defaultSupplier, validator, type);
        }

        public <V extends Enum<V>> EnumValue<V> defineEnum(List<String> path, Supplier<V> defaultSupplier, Predicate<Object> validator, Class<V> type) {
            String allowed = Arrays.stream(type.getEnumConstants()).filter(validator).map(Enum::name).collect(Collectors.joining(", "));
            return add(path, defaultSupplier, validator, null, "Allowed Values: " + allowed, p -> new EnumValue<>(this, p, defaultSupplier, type));
        }

        public BooleanValue define(String path, boolean defaultValue) {
            return define(split(path), defaultValue);
        }

        public BooleanValue define(List<String> path, boolean defaultValue) {
            return define(path, (Supplier<Boolean>) () -> defaultValue);
        }

        public BooleanValue define(String path, Supplier<Boolean> defaultSupplier) {
            return define(split(path), defaultSupplier);
        }

        public BooleanValue define(List<String> path, Supplier<Boolean> defaultSupplier) {
            return add(path, defaultSupplier, o -> o instanceof String s ? s.equalsIgnoreCase("true") || s.equalsIgnoreCase("false") : o instanceof Boolean,
                    null, null, p -> new BooleanValue(this, p, defaultSupplier));
        }

        public DoubleValue defineInRange(String path, double defaultValue, double min, double max) {
            return defineInRange(split(path), defaultValue, min, max);
        }

        public DoubleValue defineInRange(List<String> path, double defaultValue, double min, double max) {
            return defineInRange(path, (Supplier<Double>) () -> defaultValue, min, max);
        }

        public DoubleValue defineInRange(String path, Supplier<Double> defaultSupplier, double min, double max) {
            return defineInRange(split(path), defaultSupplier, min, max);
        }

        public DoubleValue defineInRange(List<String> path, Supplier<Double> defaultSupplier, double min, double max) {
            return range(path, defaultSupplier, min, max, "Range: " + min + " ~ " + max, p -> new DoubleValue(this, p, defaultSupplier));
        }

        public IntValue defineInRange(String path, int defaultValue, int min, int max) {
            return defineInRange(split(path), defaultValue, min, max);
        }

        public IntValue defineInRange(List<String> path, int defaultValue, int min, int max) {
            return defineInRange(path, (Supplier<Integer>) () -> defaultValue, min, max);
        }

        public IntValue defineInRange(String path, Supplier<Integer> defaultSupplier, int min, int max) {
            return defineInRange(split(path), defaultSupplier, min, max);
        }

        public IntValue defineInRange(List<String> path, Supplier<Integer> defaultSupplier, int min, int max) {
            String note = max == Integer.MAX_VALUE ? "Range: > " + min : min == Integer.MIN_VALUE ? "Range: < " + max : "Range: " + min + " ~ " + max;
            return range(path, defaultSupplier, min, max, note, p -> new IntValue(this, p, defaultSupplier));
        }

        public LongValue defineInRange(String path, long defaultValue, long min, long max) {
            return defineInRange(split(path), defaultValue, min, max);
        }

        public LongValue defineInRange(List<String> path, long defaultValue, long min, long max) {
            return defineInRange(path, (Supplier<Long>) () -> defaultValue, min, max);
        }

        public LongValue defineInRange(String path, Supplier<Long> defaultSupplier, long min, long max) {
            return defineInRange(split(path), defaultSupplier, min, max);
        }

        public LongValue defineInRange(List<String> path, Supplier<Long> defaultSupplier, long min, long max) {
            return range(path, defaultSupplier, min, max, "Range: " + min + " ~ " + max, p -> new LongValue(this, p, defaultSupplier));
        }

        public Builder comment(String text) {
            comment = List.of(text);
            return this;
        }

        public Builder comment(String... lines) {
            comment = List.of(lines);
            return this;
        }

        public Builder translation(String key) {
            translation = key;
            return this;
        }

        public Builder worldRestart() {
            worldRestart = true;
            return this;
        }

        public Builder push(String path) {
            return push(split(path));
        }

        public Builder push(List<String> path) {
            List<String> full = new ArrayList<>(current);
            full.addAll(path);
            current = List.copyOf(full);
            if (!comment.isEmpty()) levelComments.put(current, String.join("\n", comment));
            if (translation != null) levelTranslations.put(current, translation);
            comment = List.of();
            translation = null;
            worldRestart = false;
            return this;
        }

        public Builder pop() {
            return pop(1);
        }

        public Builder pop(int count) {
            if (count > current.size()) throw new IllegalArgumentException("Attempted to pop " + count + " elements when we only had: " + current);
            current = current.subList(0, current.size() - count);
            return this;
        }

        public <T> Pair<T, ForgeConfigSpec> configure(Function<Builder, T> consumer) {
            T out = consumer.apply(this);
            return Pair.of(out, build());
        }

        public ForgeConfigSpec build() {
            return new ForgeConfigSpec(this);
        }
    }

    public static class ConfigValue<T> implements Supplier<T> {
        private final Builder parent;
        private final List<String> path;
        private final Supplier<T> def;
        private ForgeConfigSpec spec;
        private T cached;

        ConfigValue(Builder parent, List<String> path, Supplier<T> def) {
            this.parent = parent;
            this.path = path;
            this.def = def;
        }

        public List<String> getPath() {
            return new ArrayList<>(path);
        }

        @Override
        public T get() {
            if (spec == null) throw new NullPointerException("Cannot get config value before spec is built");
            T value = cached;
            if (value != null) return value;
            if (spec.data == null) {
                // Released Forge does the same, without saying so.
                if (!spec.warned) LOG.warn("Config value {} was read before its file was loaded; using the default", String.join(".", path));
                spec.warned = true;
                return def.get();
            }
            Object raw = find(spec.data, path);
            return cached = raw == null ? def.get() : convert(raw);
        }

        @SuppressWarnings("unchecked")
        T convert(Object raw) {
            return (T) raw;
        }

        public T getDefault() {
            return def.get();
        }

        public Builder next() {
            return parent;
        }

        public void save() {
            if (spec == null) throw new NullPointerException("Cannot save config value before spec is built");
            spec.save();
        }

        public void set(T value) {
            if (spec == null) throw new NullPointerException("Cannot set config value before spec is built");
            if (spec.data == null) throw new NullPointerException("Cannot set config value without assigned Config object present");
            put(spec.data, path, value);
            cached = value;
        }

        public void clearCache() {
            cached = null;
        }
    }

    public static class BooleanValue extends ConfigValue<Boolean> {
        BooleanValue(Builder parent, List<String> path, Supplier<Boolean> def) {
            super(parent, path, def);
        }

        @Override
        Boolean convert(Object raw) {
            return raw instanceof Boolean b ? b : Boolean.valueOf(raw.toString().toLowerCase(Locale.ROOT));
        }
    }

    public static class IntValue extends ConfigValue<Integer> {
        IntValue(Builder parent, List<String> path, Supplier<Integer> def) {
            super(parent, path, def);
        }

        @Override
        Integer convert(Object raw) {
            return ((Number) raw).intValue();
        }
    }

    public static class LongValue extends ConfigValue<Long> {
        LongValue(Builder parent, List<String> path, Supplier<Long> def) {
            super(parent, path, def);
        }

        @Override
        Long convert(Object raw) {
            return ((Number) raw).longValue();
        }
    }

    public static class DoubleValue extends ConfigValue<Double> {
        DoubleValue(Builder parent, List<String> path, Supplier<Double> def) {
            super(parent, path, def);
        }

        @Override
        Double convert(Object raw) {
            return ((Number) raw).doubleValue();
        }
    }

    public static class EnumValue<T extends Enum<T>> extends ConfigValue<T> {
        private final Class<T> type;

        EnumValue(Builder parent, List<String> path, Supplier<T> def, Class<T> type) {
            super(parent, path, def);
            this.type = type;
        }

        @Override
        T convert(Object raw) {
            return Builder.constant(raw, type);
        }
    }
}
