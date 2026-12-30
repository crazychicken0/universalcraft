package net.neoforged.neoforge.common;

import net.minecraftforge.common.ForgeConfigSpec;
import net.neoforged.fml.config.IConfigSpec;
import net.neoforged.fml.config.ModConfig;
import org.apache.commons.lang3.tuple.Pair;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.DoubleSupplier;
import java.util.function.Function;
import java.util.function.IntSupplier;
import java.util.function.LongSupplier;
import java.util.function.Predicate;
import java.util.function.Supplier;

/** NeoForge's config layout, kept by the same engine as Forge's ForgeConfigSpec. */
public class ModConfigSpec implements IConfigSpec {
    private final ForgeConfigSpec inner;
    private final List<ConfigValue<?>> values;

    private ModConfigSpec(ForgeConfigSpec inner, List<ConfigValue<?>> values) {
        this.inner = inner;
        this.values = values;
    }

    @Override
    public boolean isEmpty() {
        return values.isEmpty();
    }

    @Override
    public void validateSpec(ModConfig config) {
    }

    public String getLevelComment(List<String> path) {
        return inner.getLevelComment(path);
    }

    public String getLevelTranslationKey(List<String> path) {
        return inner.getLevelTranslationKey(path);
    }

    public boolean isLoaded() {
        return inner.isLoaded();
    }

    public com.electronwill.nightconfig.core.CommentedConfig loadedConfig() {
        return inner.loadedConfig();
    }

    public void acceptConfig(com.electronwill.nightconfig.core.CommentedConfig config) {
        inner.acceptConfig(config);
        afterReload();
    }

    public void afterReload() {
        resetCaches(RestartType.NONE);
    }

    public void resetCaches(RestartType type) {
        inner.afterReload();
        for (ConfigValue<?> v : values) if (type == RestartType.GAME || v.restart == RestartType.NONE || v.restart == type) v.pinned = null;
    }

    public void save() {
        inner.save();
    }

    /** Not part of NeoForge. */
    public void load(Path file, Runnable whenSaved) {
        inner.load(file, whenSaved);
        for (ConfigValue<?> v : values) if (v.restart != RestartType.GAME) v.pinned = null;
    }

    /** Not part of NeoForge. */
    public void unload() {
        inner.unload();
        for (ConfigValue<?> v : values) if (v.restart != RestartType.GAME) v.pinned = null;
    }

    public enum RestartType {
        NONE, WORLD, GAME;

        public RestartType with(RestartType other) {
            return other == NONE ? this : this == GAME || other == GAME ? GAME : WORLD;
        }
    }

    public static class Builder {
        private final ForgeConfigSpec.Builder inner = new ForgeConfigSpec.Builder();
        private final List<ConfigValue<?>> values = new ArrayList<>();
        private RestartType restart = RestartType.NONE;

        private <T, V extends ConfigValue<T>> V wrap(ForgeConfigSpec.ConfigValue<T> value, V out) {
            out.inner = value;
            out.restart = restart;
            out.parent = this;
            restart = RestartType.NONE;
            values.add(out);
            return out;
        }

        private static List<String> split(String path) {
            return List.of(path.split("\\."));
        }

        public <T> ConfigValue<T> define(String path, T defaultValue) {
            return define(split(path), defaultValue);
        }

        public <T> ConfigValue<T> define(List<String> path, T defaultValue) {
            return wrap(inner.define(path, defaultValue), new ConfigValue<>());
        }

        public <T> ConfigValue<T> define(String path, T defaultValue, Predicate<Object> validator) {
            return define(split(path), defaultValue, validator);
        }

        public <T> ConfigValue<T> define(List<String> path, T defaultValue, Predicate<Object> validator) {
            return wrap(inner.define(path, defaultValue, validator), new ConfigValue<>());
        }

        public <T> ConfigValue<T> define(String path, Supplier<T> defaultSupplier, Predicate<Object> validator) {
            return define(split(path), defaultSupplier, validator);
        }

        public <T> ConfigValue<T> define(List<String> path, Supplier<T> defaultSupplier, Predicate<Object> validator) {
            return wrap(inner.define(path, defaultSupplier, validator), new ConfigValue<>());
        }

        public <T> ConfigValue<T> define(List<String> path, Supplier<T> defaultSupplier, Predicate<Object> validator, Class<?> clazz) {
            return define(path, defaultSupplier, validator);
        }

        public <V extends Comparable<? super V>> ConfigValue<V> defineInRange(String path, V defaultValue, V min, V max, Class<V> clazz) {
            return wrap(inner.defineInRange(path, defaultValue, min, max, clazz), new ConfigValue<>());
        }

        public <V extends Comparable<? super V>> ConfigValue<V> defineInRange(List<String> path, V defaultValue, V min, V max, Class<V> clazz) {
            return wrap(inner.defineInRange(path, defaultValue, min, max, clazz), new ConfigValue<>());
        }

        public <V extends Comparable<? super V>> ConfigValue<V> defineInRange(String path, Supplier<V> defaultSupplier, V min, V max, Class<V> clazz) {
            return wrap(inner.defineInRange(path, defaultSupplier, min, max, clazz), new ConfigValue<>());
        }

        public <V extends Comparable<? super V>> ConfigValue<V> defineInRange(List<String> path, Supplier<V> defaultSupplier, V min, V max, Class<V> clazz) {
            return wrap(inner.defineInRange(path, defaultSupplier, min, max, clazz), new ConfigValue<>());
        }

        public <T> ConfigValue<T> defineInList(String path, T defaultValue, Collection<? extends T> acceptable) {
            return wrap(inner.defineInList(path, defaultValue, acceptable), new ConfigValue<>());
        }

        public <T> ConfigValue<T> defineInList(String path, Supplier<T> defaultSupplier, Collection<? extends T> acceptable) {
            return wrap(inner.defineInList(path, defaultSupplier, acceptable), new ConfigValue<>());
        }

        public <T> ConfigValue<T> defineInList(List<String> path, T defaultValue, Collection<? extends T> acceptable) {
            return wrap(inner.defineInList(path, defaultValue, acceptable), new ConfigValue<>());
        }

        public <T> ConfigValue<T> defineInList(List<String> path, Supplier<T> defaultSupplier, Collection<? extends T> acceptable) {
            return wrap(inner.defineInList(path, defaultSupplier, acceptable), new ConfigValue<>());
        }

        public <T> ConfigValue<List<? extends T>> defineList(String path, List<? extends T> defaultValue, Predicate<Object> elementValidator) {
            return wrap(inner.defineList(path, defaultValue, elementValidator), new ConfigValue<>());
        }

        /** The supplier of new elements is for NeoForge's config screen, which there is none of here. */
        public <T> ConfigValue<List<? extends T>> defineList(String path, List<? extends T> defaultValue, Supplier<T> newElement, Predicate<Object> elementValidator) {
            return defineList(path, defaultValue, elementValidator);
        }

        public <T> ConfigValue<List<? extends T>> defineList(String path, Supplier<List<? extends T>> defaultSupplier, Predicate<Object> elementValidator) {
            return wrap(inner.defineList(path, defaultSupplier, elementValidator), new ConfigValue<>());
        }

        public <T> ConfigValue<List<? extends T>> defineList(String path, Supplier<List<? extends T>> defaultSupplier, Supplier<T> newElement, Predicate<Object> elementValidator) {
            return defineList(path, defaultSupplier, elementValidator);
        }

        public <T> ConfigValue<List<? extends T>> defineList(List<String> path, List<? extends T> defaultValue, Predicate<Object> elementValidator) {
            return wrap(inner.defineList(path, defaultValue, elementValidator), new ConfigValue<>());
        }

        public <T> ConfigValue<List<? extends T>> defineList(List<String> path, List<? extends T> defaultValue, Supplier<T> newElement, Predicate<Object> elementValidator) {
            return defineList(path, defaultValue, elementValidator);
        }

        public <T> ConfigValue<List<? extends T>> defineList(List<String> path, Supplier<List<? extends T>> defaultSupplier, Predicate<Object> elementValidator) {
            return wrap(inner.defineList(path, defaultSupplier, elementValidator), new ConfigValue<>());
        }

        public <T> ConfigValue<List<? extends T>> defineList(List<String> path, Supplier<List<? extends T>> defaultSupplier, Supplier<T> newElement, Predicate<Object> elementValidator) {
            return defineList(path, defaultSupplier, elementValidator);
        }

        public <T> ConfigValue<List<? extends T>> defineListAllowEmpty(String path, List<? extends T> defaultValue, Predicate<Object> elementValidator) {
            return wrap(inner.defineListAllowEmpty(path, defaultValue, elementValidator), new ConfigValue<>());
        }

        public <T> ConfigValue<List<? extends T>> defineListAllowEmpty(String path, List<? extends T> defaultValue, Supplier<T> newElement, Predicate<Object> elementValidator) {
            return defineListAllowEmpty(path, defaultValue, elementValidator);
        }

        public <T> ConfigValue<List<? extends T>> defineListAllowEmpty(String path, Supplier<List<? extends T>> defaultSupplier, Predicate<Object> elementValidator) {
            return wrap(inner.defineListAllowEmpty(path, defaultSupplier, elementValidator), new ConfigValue<>());
        }

        public <T> ConfigValue<List<? extends T>> defineListAllowEmpty(String path, Supplier<List<? extends T>> defaultSupplier, Supplier<T> newElement, Predicate<Object> elementValidator) {
            return defineListAllowEmpty(path, defaultSupplier, elementValidator);
        }

        public <T> ConfigValue<List<? extends T>> defineListAllowEmpty(List<String> path, List<? extends T> defaultValue, Predicate<Object> elementValidator) {
            return wrap(inner.defineListAllowEmpty(path, defaultValue, elementValidator), new ConfigValue<>());
        }

        public <T> ConfigValue<List<? extends T>> defineListAllowEmpty(List<String> path, List<? extends T> defaultValue, Supplier<T> newElement, Predicate<Object> elementValidator) {
            return defineListAllowEmpty(path, defaultValue, elementValidator);
        }

        public <T> ConfigValue<List<? extends T>> defineListAllowEmpty(List<String> path, Supplier<List<? extends T>> defaultSupplier, Predicate<Object> elementValidator) {
            return wrap(inner.defineListAllowEmpty(path, defaultSupplier, elementValidator), new ConfigValue<>());
        }

        public <T> ConfigValue<List<? extends T>> defineListAllowEmpty(List<String> path, Supplier<List<? extends T>> defaultSupplier, Supplier<T> newElement, Predicate<Object> elementValidator) {
            return defineListAllowEmpty(path, defaultSupplier, elementValidator);
        }

        public <V extends Enum<V>> EnumValue<V> defineEnum(String path, V defaultValue) {
            return wrap(inner.defineEnum(path, defaultValue), new EnumValue<>());
        }

        public <V extends Enum<V>> EnumValue<V> defineEnum(List<String> path, V defaultValue) {
            return wrap(inner.defineEnum(path, defaultValue), new EnumValue<>());
        }

        @SafeVarargs
        public final <V extends Enum<V>> EnumValue<V> defineEnum(String path, V defaultValue, V... acceptable) {
            return wrap(inner.defineEnum(path, defaultValue, acceptable), new EnumValue<>());
        }

        @SafeVarargs
        public final <V extends Enum<V>> EnumValue<V> defineEnum(List<String> path, V defaultValue, V... acceptable) {
            return wrap(inner.defineEnum(path, defaultValue, acceptable), new EnumValue<>());
        }

        public <V extends Enum<V>> EnumValue<V> defineEnum(String path, V defaultValue, Collection<V> acceptable) {
            return wrap(inner.defineEnum(path, defaultValue, acceptable), new EnumValue<>());
        }

        public <V extends Enum<V>> EnumValue<V> defineEnum(List<String> path, V defaultValue, Collection<V> acceptable) {
            return wrap(inner.defineEnum(path, defaultValue, acceptable), new EnumValue<>());
        }

        public <V extends Enum<V>> EnumValue<V> defineEnum(String path, V defaultValue, Predicate<Object> validator) {
            return wrap(inner.defineEnum(path, defaultValue, validator), new EnumValue<>());
        }

        public <V extends Enum<V>> EnumValue<V> defineEnum(List<String> path, V defaultValue, Predicate<Object> validator) {
            return wrap(inner.defineEnum(path, defaultValue, validator), new EnumValue<>());
        }

        public <V extends Enum<V>> EnumValue<V> defineEnum(String path, Supplier<V> defaultSupplier, Predicate<Object> validator, Class<V> clazz) {
            return wrap(inner.defineEnum(path, defaultSupplier, validator, clazz), new EnumValue<>());
        }

        public <V extends Enum<V>> EnumValue<V> defineEnum(List<String> path, Supplier<V> defaultSupplier, Predicate<Object> validator, Class<V> clazz) {
            return wrap(inner.defineEnum(path, defaultSupplier, validator, clazz), new EnumValue<>());
        }

        public BooleanValue define(String path, boolean defaultValue) {
            return wrap(inner.define(path, defaultValue), new BooleanValue());
        }

        public BooleanValue define(List<String> path, boolean defaultValue) {
            return wrap(inner.define(path, defaultValue), new BooleanValue());
        }

        public BooleanValue define(String path, Supplier<Boolean> defaultSupplier) {
            return wrap(inner.define(path, defaultSupplier), new BooleanValue());
        }

        public BooleanValue define(List<String> path, Supplier<Boolean> defaultSupplier) {
            return wrap(inner.define(path, defaultSupplier), new BooleanValue());
        }

        public DoubleValue defineInRange(String path, double defaultValue, double min, double max) {
            return wrap(inner.defineInRange(path, defaultValue, min, max), new DoubleValue());
        }

        public DoubleValue defineInRange(List<String> path, double defaultValue, double min, double max) {
            return wrap(inner.defineInRange(path, defaultValue, min, max), new DoubleValue());
        }

        public DoubleValue defineInRange(String path, Supplier<Double> defaultSupplier, double min, double max) {
            return wrap(inner.defineInRange(path, defaultSupplier, min, max), new DoubleValue());
        }

        public DoubleValue defineInRange(List<String> path, Supplier<Double> defaultSupplier, double min, double max) {
            return wrap(inner.defineInRange(path, defaultSupplier, min, max), new DoubleValue());
        }

        public IntValue defineInRange(String path, int defaultValue, int min, int max) {
            return wrap(inner.defineInRange(path, defaultValue, min, max), new IntValue());
        }

        public IntValue defineInRange(List<String> path, int defaultValue, int min, int max) {
            return wrap(inner.defineInRange(path, defaultValue, min, max), new IntValue());
        }

        public IntValue defineInRange(String path, Supplier<Integer> defaultSupplier, int min, int max) {
            return wrap(inner.defineInRange(path, defaultSupplier, min, max), new IntValue());
        }

        public IntValue defineInRange(List<String> path, Supplier<Integer> defaultSupplier, int min, int max) {
            return wrap(inner.defineInRange(path, defaultSupplier, min, max), new IntValue());
        }

        public LongValue defineInRange(String path, long defaultValue, long min, long max) {
            return wrap(inner.defineInRange(path, defaultValue, min, max), new LongValue());
        }

        public LongValue defineInRange(List<String> path, long defaultValue, long min, long max) {
            return wrap(inner.defineInRange(path, defaultValue, min, max), new LongValue());
        }

        public LongValue defineInRange(String path, Supplier<Long> defaultSupplier, long min, long max) {
            return wrap(inner.defineInRange(path, defaultSupplier, min, max), new LongValue());
        }

        public LongValue defineInRange(List<String> path, Supplier<Long> defaultSupplier, long min, long max) {
            return wrap(inner.defineInRange(path, defaultSupplier, min, max), new LongValue());
        }

        public Builder comment(String comment) {
            inner.comment(comment);
            return this;
        }

        public Builder comment(String... comment) {
            inner.comment(comment);
            return this;
        }

        public Builder translation(String key) {
            inner.translation(key);
            return this;
        }

        public Builder worldRestart() {
            inner.worldRestart();
            restart = restart.with(RestartType.WORLD);
            return this;
        }

        public Builder gameRestart() {
            restart = RestartType.GAME;
            return this;
        }

        public Builder push(String path) {
            inner.push(path);
            return this;
        }

        public Builder push(List<String> path) {
            inner.push(path);
            return this;
        }

        public Builder pop() {
            inner.pop();
            return this;
        }

        public Builder pop(int count) {
            inner.pop(count);
            return this;
        }

        public <T> Pair<T, ModConfigSpec> configure(Function<Builder, T> consumer) {
            T out = consumer.apply(this);
            return Pair.of(out, build());
        }

        public ModConfigSpec build() {
            ModConfigSpec spec = new ModConfigSpec(inner.build(), List.copyOf(values));
            values.forEach(v -> v.spec = spec);
            return spec;
        }
    }

    public static class ConfigValue<T> implements Supplier<T> {
        ForgeConfigSpec.ConfigValue<T> inner;
        RestartType restart;
        Builder parent;
        ModConfigSpec spec;
        /** For values that only take effect on a restart: the value read first. */
        T pinned;

        public List<String> getPath() {
            return inner.getPath();
        }

        @Override
        public T get() {
            if (restart == RestartType.NONE || spec == null || !spec.isLoaded()) return inner.get();
            T at = pinned;
            return at != null ? at : (pinned = inner.get());
        }

        public T getRaw() {
            return inner.get();
        }

        public T getDefault() {
            return inner.getDefault();
        }

        public Builder next() {
            return parent;
        }

        public void save() {
            inner.save();
        }

        public void set(T value) {
            inner.set(value);
            if (restart == RestartType.NONE) pinned = null;
        }

        public void clearCache() {
            inner.clearCache();
            pinned = null;
        }
    }

    public static class BooleanValue extends ConfigValue<Boolean> implements BooleanSupplier {
        @Override
        public boolean getAsBoolean() {
            return get();
        }

        public boolean isTrue() {
            return getAsBoolean();
        }

        public boolean isFalse() {
            return !getAsBoolean();
        }
    }

    public static class IntValue extends ConfigValue<Integer> implements IntSupplier {
        @Override
        public int getAsInt() {
            return get();
        }
    }

    public static class LongValue extends ConfigValue<Long> implements LongSupplier {
        @Override
        public long getAsLong() {
            return get();
        }
    }

    public static class DoubleValue extends ConfigValue<Double> implements DoubleSupplier {
        @Override
        public double getAsDouble() {
            return get();
        }
    }

    public static class EnumValue<T extends Enum<T>> extends ConfigValue<T> {
    }
}
