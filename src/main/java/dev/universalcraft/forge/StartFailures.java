package dev.universalcraft.forge;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A converted mod's start-up step that failed. With "Load Anyway" ({@code uc.skipBroken}, set by the loader) the steps
 * that can be left out safely are logged and skipped; the deep dry run ({@code uc.dryRun=deep}) records every failure
 * and goes on, so that one run shows as many as possible. The list is kept in the system properties, which the loader
 * reads across class loaders.
 */
public final class StartFailures {
    public static final String LIST = "uc.startFailures";
    private static final Logger LOG = LoggerFactory.getLogger("UniversalCraft");
    private static final Set<String> SEEN = ConcurrentHashMap.newKeySet();

    private StartFailures() { }

    public static boolean deep() {
        return "deep".equals(System.getProperty("uc.dryRun"));
    }

    public static boolean skipping() {
        return deep() || Boolean.getBoolean("uc.skipBroken");
    }

    /** Logs a failure, once for each cause. */
    public static void report(String mod, String step, Throwable e) {
        Throwable root = e;
        while (root.getCause() != null && root.getCause() != root) root = root.getCause();
        if (!SEEN.add(mod + "|" + step + "|" + root)) return;
        LOG.error("Mod {}: {} failed, so it was skipped. The mod may not work fully.", mod, step, e);
        StringBuilder chain = new StringBuilder(mod + ": " + step);
        for (Throwable t = e; t != null; t = t.getCause() == t ? null : t.getCause()) chain.append("\n    ").append(t);
        for (StackTraceElement at : root.getStackTrace().length > 6 ? java.util.Arrays.copyOf(root.getStackTrace(), 6) : root.getStackTrace()) {
            chain.append("\n      at ").append(at);
        }
        synchronized (StartFailures.class) {
            @SuppressWarnings("unchecked")
            List<String> list = (List<String>) System.getProperties().computeIfAbsent(LIST, k -> new ArrayList<String>());
            list.add(chain.toString());
        }
    }

    /** Runs a step; when the deep dry run is on, its failure is recorded instead of thrown. */
    static void step(String mod, String step, Runnable action) {
        try {
            action.run();
        } catch (RuntimeException | Error e) {
            if (!deep()) throw e;
            report(mod, step, e);
        }
    }
}
