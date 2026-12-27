package dev.universalcraft.forge;

import dev.universalcraft.forge.mixin13.T13TabAccess;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraftforge.fml.javafmlmod.FMLModContainer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.function.Function;

/**
 * tinkers13: Forge's creative tab order. CreativeModeTab.Builder.withTabsBefore / withTabsAfter record which tabs a tab
 * comes after and before (T13TabBuilderMixin); {@link #sort} orders all tabs the way Forge's CreativeModeTabRegistry
 * does (read from its bytecode): the special tabs (hotbar, search, operator blocks, inventory) are left out; each of the
 * game's tabs without constraints follows the one registered before it and precedes the next, a mod's tab without
 * constraints follows the game's last tab, a constrained tab only follows its constraints; edges naming unknown tabs are
 * dropped; the graph is sorted topologically, ties going to the smaller id (ResourceLocation order).
 *
 * <p>On Fabric the game's own tabs keep the first page and Fabric API puts every other tab on the further pages in its
 * own order. Here the tabs of converted Forge mods are then given the places Fabric gave them in Forge's order, so
 * their order relative to each other is Forge's; Fabric mods' tabs keep their places. Client only (the layout is all a
 * server has no use for). Forge's search bar (withSearchBar) is not translated: Fabric's creative screen has none for
 * mod tabs, so it stays reported.
 */
public final class T13CreativeTabs {
    private static final Logger LOG = LoggerFactory.getLogger("UniversalCraft");
    /** Forge's CreativeModeTabRegistry assumed the game's first ten tabs (after the special ones) are its own. */
    static final int GAME_TABS = 10;
    private static final Map<CreativeModeTab, List<ResourceLocation>[]> CONSTRAINTS = new IdentityHashMap<>();
    private static Method getPage, setPage;
    private static boolean reflectionFailed;

    private T13CreativeTabs() { }

    /** From the builder: the tabs this one comes after (before[]) and before (after[]), as Forge named them. */
    @SuppressWarnings("unchecked")
    public static synchronized void record(CreativeModeTab tab, List<ResourceLocation> before, List<ResourceLocation> after) {
        if (before.isEmpty() && after.isEmpty()) return;
        CONSTRAINTS.put(tab, new List[] {List.copyOf(before), List.copyOf(after)});
    }

    public static synchronized List<ResourceLocation> tabsBefore(CreativeModeTab tab) {
        List<ResourceLocation>[] c = CONSTRAINTS.get(tab);
        return c == null ? List.of() : c[0];
    }

    public static synchronized List<ResourceLocation> tabsAfter(CreativeModeTab tab) {
        List<ResourceLocation>[] c = CONSTRAINTS.get(tab);
        return c == null ? List.of() : c[1];
    }

    /**
     * Forge's order of the tabs given in registry order (without the special tabs), {@code gameTabs} of them the
     * game's own. {@code before} and {@code after} give each tab's constraints by id.
     */
    public static <K> List<K> sort(List<K> tabs, int gameTabs, Function<K, List<K>> before, Function<K, List<K>> after, Comparator<? super K> order) {
        Map<K, Set<K>> edges = new LinkedHashMap<>();
        int game = Math.min(gameTabs, tabs.size());
        for (int i = 0; i < game; i++) {
            K tab = tabs.get(i);
            if (!before.apply(tab).isEmpty() || !after.apply(tab).isEmpty()) {
                constrain(edges, tab, before.apply(tab), after.apply(tab));
            } else {
                if (i != 0) edge(edges, tabs.get(i - 1), tab);
                if (i + 1 < tabs.size()) edge(edges, tab, tabs.get(i + 1));
            }
        }
        K last = game == 0 ? null : tabs.get(game - 1);
        for (int i = game; i < tabs.size(); i++) {
            K tab = tabs.get(i);
            if (!before.apply(tab).isEmpty() || !after.apply(tab).isEmpty()) constrain(edges, tab, before.apply(tab), after.apply(tab));
            else if (last != null) edge(edges, last, tab);
        }
        // The graph holds only tabs that exist; edges to other ids are dropped, as Forge's were.
        Set<K> nodes = new LinkedHashSet<>(tabs);
        Map<K, Set<K>> successors = new LinkedHashMap<>();
        Map<K, Integer> degree = new HashMap<>();
        for (K n : nodes) successors.put(n, new LinkedHashSet<>());
        edges.forEach((from, tos) -> {
            if (!nodes.contains(from)) return;
            for (K to : tos) {
                if (!nodes.contains(to)) continue;
                if (from.equals(to)) throw new IllegalStateException("Creative tab " + from + " is ordered against itself");
                if (successors.get(from).add(to)) degree.merge(to, 1, Integer::sum);
            }
        });
        PriorityQueue<K> ready = new PriorityQueue<>(order);
        for (K n : nodes) if (!degree.containsKey(n)) ready.add(n);
        List<K> out = new ArrayList<>();
        while (!ready.isEmpty()) {
            K n = ready.remove();
            out.add(n);
            for (K s : successors.get(n)) if (degree.merge(s, -1, Integer::sum) == 0) {
                degree.remove(s);
                ready.add(s);
            }
        }
        if (!degree.isEmpty()) throw new IllegalStateException("Creative tab order has a cycle among " + degree.keySet());
        return out;
    }

    private static <K> void constrain(Map<K, Set<K>> edges, K tab, List<K> before, List<K> after) {
        for (K a : after) edge(edges, tab, a);
        for (K b : before) edge(edges, b, tab);
    }

    private static <K> void edge(Map<K, Set<K>> edges, K from, K to) {
        edges.computeIfAbsent(from, k -> new LinkedHashSet<>()).add(to);
    }

    /** After Fabric API has laid out the tabs (T13TabsMixin): converted Forge mods' tabs take their places in Forge's order. */
    public static synchronized void layOut() {
        if (CONSTRAINTS.isEmpty() && !anyForgeTab()) return;
        // The game's special tabs (CreativeModeTabs.HOTBAR, SEARCH, OP_BLOCKS, INVENTORY, which are private).
        Set<ResourceLocation> special = Set.of(ResourceLocation.withDefaultNamespace("hotbar"), ResourceLocation.withDefaultNamespace("search"),
                ResourceLocation.withDefaultNamespace("op_blocks"), ResourceLocation.withDefaultNamespace("inventory"));
        List<ResourceLocation> ids = new ArrayList<>();
        Map<ResourceLocation, CreativeModeTab> byId = new HashMap<>();
        BuiltInRegistries.CREATIVE_MODE_TAB.listElements().forEach((Holder.Reference<CreativeModeTab> h) -> {
            if (special.contains(h.key().location())) return;
            ids.add(h.key().location());
            byId.put(h.key().location(), h.value());
        });
        List<ResourceLocation> order = sort(ids, GAME_TABS, id -> tabsBefore(byId.get(id)), id -> tabsAfter(byId.get(id)), Comparator.naturalOrder());
        List<CreativeModeTab> forge = new ArrayList<>();
        for (ResourceLocation id : order) {
            CreativeModeTab tab = byId.get(id);
            if (isForge(id) && page(tab) > 0) forge.add(tab);
        }
        if (forge.size() < 2) return;
        List<int[]> slots = new ArrayList<>();
        for (CreativeModeTab tab : forge) slots.add(new int[] {page(tab), tab.row().ordinal(), tab.column()});
        slots.sort(Comparator.<int[]>comparingInt(s -> s[0]).thenComparingInt(s -> s[1]).thenComparingInt(s -> s[2]));
        CreativeModeTab.Row[] rows = CreativeModeTab.Row.values();
        for (int i = 0; i < forge.size(); i++) {
            CreativeModeTab tab = forge.get(i);
            int[] s = slots.get(i);
            setPage(tab, s[0]);
            ((T13TabAccess) tab).universalcraft$setRow(rows[s[1]]);
            ((T13TabAccess) tab).universalcraft$setColumn(s[2]);
        }
    }

    private static boolean anyForgeTab() {
        for (ResourceLocation id : BuiltInRegistries.CREATIVE_MODE_TAB.keySet()) if (isForge(id)) return true;
        return false;
    }

    private static boolean isForge(ResourceLocation id) {
        return ForgeMods.all().get(id.getNamespace()) instanceof FMLModContainer;
    }

    /** Fabric API's page of a tab (FabricItemGroupImpl, which it mixes into every tab); 0 without Fabric API. */
    private static int page(CreativeModeTab tab) {
        if (!reflect(tab)) return 0;
        try {
            return (int) getPage.invoke(tab);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Fabric API's creative tab pages changed", e);
        }
    }

    private static void setPage(CreativeModeTab tab, int page) {
        try {
            setPage.invoke(tab, page);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Fabric API's creative tab pages changed", e);
        }
    }

    private static boolean reflect(CreativeModeTab tab) {
        if (getPage != null) return true;
        if (reflectionFailed) return false;
        try {
            getPage = tab.getClass().getMethod("fabric_getPage");
            setPage = tab.getClass().getMethod("fabric_setPage", int.class);
            return true;
        } catch (NoSuchMethodException e) {
            reflectionFailed = true;
            LOG.warn("Fabric API's creative tab pages not found; converted Forge mods' tabs keep Fabric's order");
            return false;
        }
    }
}
