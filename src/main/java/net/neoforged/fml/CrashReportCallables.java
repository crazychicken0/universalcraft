package net.neoforged.fml;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/** Lines mods add to crash reports; a mixin on the game's system report prints them. */
public class CrashReportCallables {
    private static final List<ISystemReportExtender> CALLABLES = new CopyOnWriteArrayList<>();

    private record Callable(String getLabel, Supplier<String> text, BooleanSupplier active) implements ISystemReportExtender {
        @Override
        public boolean isActive() {
            return active.getAsBoolean();
        }

        @Override
        public String get() {
            return text.get();
        }
    }

    public static void registerCrashCallable(ISystemReportExtender callable) {
        CALLABLES.add(callable);
    }

    public static void registerCrashCallable(String label, Supplier<String> text) {
        registerCrashCallable(label, text, () -> true);
    }

    public static void registerCrashCallable(String label, Supplier<String> text, BooleanSupplier active) {
        registerCrashCallable(new Callable(label, text, active));
    }

    /** Listed with the other lines: the game's report has no heading of its own to add to. */
    public static void registerHeader(ICrashReportHeader header) {
        registerCrashCallable("Header", header::getHeader);
    }

    public static List<ISystemReportExtender> allCrashCallables() {
        return List.copyOf(CALLABLES);
    }
}
