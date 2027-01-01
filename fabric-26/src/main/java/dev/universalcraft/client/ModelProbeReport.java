package dev.universalcraft.client;

import net.minecraft.resources.Identifier;

import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Predicate;

/** Keep mod and item failures separate so a missing mod cannot pass by contributing zero items. */
final class ModelProbeReport {
    private ModelProbeReport() {}

    private static void eachMod(String request, Set<String> loaded, Set<Identifier> items,
                                StringBuilder failures, BiConsumer<String, List<Identifier>> visit) {
        for (String token : request.split(",", -1)) {
            String selector = token.trim();
            boolean required = selector.endsWith("+");
            String mod = required ? selector.substring(0, selector.length() - 1) : selector;
            if (mod.isEmpty() || !loaded.contains(mod)) {
                failures.append("FAIL ").append(mod).append(" mod not loaded\n");
                continue;
            }
            var ids = items.stream().filter(id -> mod.equals(id.getNamespace())).sorted().toList();
            if (required && ids.isEmpty()) failures.append("FAIL ").append(mod).append(" no registered items\n");
            visit.accept(mod, ids);
        }
    }

    /** At the menu, component binding is diagnostic only. No model has been tested yet. */
    static String menu(String request, Set<String> loaded, Set<Identifier> items, Predicate<Identifier> bound) {
        var summary = new StringBuilder();
        var failures = new StringBuilder();
        eachMod(request, loaded, items, failures, (mod, ids) -> {
            long ready = ids.stream().filter(bound).count();
            summary.append("MOD ").append(mod).append(" loaded items=").append(ids.size())
                    .append(" componentsBound=").append(ready).append(" unbound=").append(ids.size() - ready).append('\n');
        });
        return (failures.isEmpty() ? "MENU_PASS\n" : "MENU_FAIL\n") + summary + failures;
    }

    static String run(String request, Set<String> loaded, Set<Identifier> items, Function<Identifier, String> check) {
        var summary = new StringBuilder();
        var failures = new StringBuilder();
        var successes = new StringBuilder();
        eachMod(request, loaded, items, failures, (mod, ids) -> {
            int passed = 0;
            for (Identifier id : ids) {
                String issue;
                try {
                    issue = check.apply(id);
                } catch (RuntimeException | LinkageError | AssertionError e) {
                    issue = e.toString().replace('\n', ' ').replace('\r', ' ');
                }
                if (issue == null) {
                    passed++;
                    successes.append("OK ").append(id).append('\n');
                } else failures.append("FAIL ").append(id).append(' ').append(issue).append('\n');
            }
            summary.append("MOD ").append(mod).append(" loaded items=").append(ids.size())
                    .append(" passed=").append(passed).append(" failed=").append(ids.size() - passed).append('\n');
        });
        return (failures.isEmpty() ? "MODELS_PASS\n" : "MODELS_FAIL\n") + summary + failures + successes;
    }
}
