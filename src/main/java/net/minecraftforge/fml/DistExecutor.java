package net.minecraftforge.fml;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.loading.FMLEnvironment;

import java.io.Serializable;
import java.util.concurrent.Callable;
import java.util.function.Supplier;

/** Runs code on one side only. Double suppliers keep the other side's classes from loading. */
public final class DistExecutor {
    public interface SafeReferent extends Serializable {
    }

    public interface SafeCallable<T> extends SafeReferent, Callable<T> {
    }

    public interface SafeRunnable extends SafeReferent, Runnable {
    }

    public interface SafeSupplier<T> extends SafeReferent, Supplier<T> {
    }

    private DistExecutor() {
    }

    public static <T> T callWhenOn(Dist dist, Supplier<Callable<T>> toRun) {
        return unsafeCallWhenOn(dist, toRun);
    }

    public static <T> T unsafeCallWhenOn(Dist dist, Supplier<Callable<T>> toRun) {
        if (dist != FMLEnvironment.dist) return null;
        try {
            return toRun.get().call();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public static <T> T safeCallWhenOn(Dist dist, Supplier<SafeCallable<T>> toRun) {
        return unsafeCallWhenOn(dist, () -> toRun.get());
    }

    public static void runWhenOn(Dist dist, Supplier<Runnable> toRun) {
        unsafeRunWhenOn(dist, toRun);
    }

    public static void unsafeRunWhenOn(Dist dist, Supplier<Runnable> toRun) {
        if (dist == FMLEnvironment.dist) toRun.get().run();
    }

    public static void safeRunWhenOn(Dist dist, Supplier<SafeRunnable> toRun) {
        if (dist == FMLEnvironment.dist) toRun.get().run();
    }

    public static <T> T runForDist(Supplier<Supplier<T>> client, Supplier<Supplier<T>> server) {
        return unsafeRunForDist(client, server);
    }

    public static <T> T unsafeRunForDist(Supplier<Supplier<T>> client, Supplier<Supplier<T>> server) {
        return (FMLEnvironment.dist.isClient() ? client : server).get().get();
    }

    public static <T> T safeRunForDist(Supplier<SafeSupplier<T>> client, Supplier<SafeSupplier<T>> server) {
        return (FMLEnvironment.dist.isClient() ? client : server).get().get();
    }
}
