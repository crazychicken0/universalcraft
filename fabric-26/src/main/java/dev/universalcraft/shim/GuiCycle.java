package dev.universalcraft.shim;

import java.util.Collection;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.gui.components.AbstractCycleButton;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.network.chat.Component;

/**
 * CycleButton's builder as it was until 1.21.11 (gui3-26.rules). Then the initial value was set after the values,
 * by withInitialValue, and was the first default value when never set; on 26.4 it is a supplier given to the builder
 * when it is made. The builder made here keeps the supplier open: it answers the value withInitialValue set, or the
 * first of the values, read when the button is created, as the old create did.
 * <p>The old withValues and withTooltip answered a CycleButton.Builder; 26.4's are inherited and answer the abstract
 * builder, so calls to them are redirected here too.
 */
public final class GuiCycle {
    private GuiCycle() {}

    /** The initial value of a builder made by {@link #builder}. */
    static final class Initial<V> implements Supplier<V> {
        private Old<V> builder;
        private boolean set;
        private V value;

        @Override
        public V get() {
            if (set) return value;
            List<V> values = builder.values().getDefaultList();
            return values.isEmpty() ? null : values.get(0);
        }
    }

    static final class Old<V> extends CycleButton.Builder<V> {
        final Initial<V> initial;

        private Old(Function<V, Component> stringifier, Initial<V> initial) {
            super(stringifier, initial);
            this.initial = initial;
            initial.builder = this;
        }

        AbstractCycleButton.ValueListSupplier<V> values() { return values; }
    }

    /** CycleButton.builder(stringifier) of 1.21.11 and before. */
    public static <V> CycleButton.Builder<V> builder(Function<V, Component> stringifier) {
        return new Old<>(stringifier, new Initial<>());
    }

    /** CycleButton.booleanBuilder(on, off) of 1.21.11 and before: the values true, false; true first. */
    public static CycleButton.Builder<Boolean> booleanBuilder(Component on, Component off) {
        CycleButton.Builder<Boolean> b = builder(value -> value ? on : off);
        b.withValues(List.of(Boolean.TRUE, Boolean.FALSE));
        return b;
    }

    public static <V> CycleButton.Builder<V> withInitialValue(CycleButton.Builder<V> b, V value) {
        if (!(b instanceof Old<V> old))
            throw new UnsupportedOperationException("UniversalCraft: withInitialValue on a CycleButton builder that already has its initial value (26.4 sets it when the builder is made)");
        old.initial.set = true;
        old.initial.value = value;
        return b;
    }

    public static <V> CycleButton.Builder<V> withValues(CycleButton.Builder<V> b, Collection<V> values) { b.withValues(values); return b; }

    @SafeVarargs
    public static <V> CycleButton.Builder<V> withValuesArray(CycleButton.Builder<V> b, V... values) { b.withValues(values); return b; }

    public static <V> CycleButton.Builder<V> withValuesLists(CycleButton.Builder<V> b, List<V> values, List<V> alt) { b.withValues(values, alt); return b; }

    public static <V> CycleButton.Builder<V> withValuesSelected(CycleButton.Builder<V> b, BooleanSupplier useAlt, List<V> values, List<V> alt) {
        b.withValues(useAlt, values, alt);
        return b;
    }

    public static <V> CycleButton.Builder<V> withTooltip(CycleButton.Builder<V> b, OptionInstance.TooltipSupplier<V> tooltip) { b.withTooltip(tooltip); return b; }
}
