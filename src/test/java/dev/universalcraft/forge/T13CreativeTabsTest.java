package dev.universalcraft.forge;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** tinkers13: Forge's creative tab order (CreativeModeTabRegistry.sortTabs as read from its bytecode). */
class T13CreativeTabsTest {
    private static final List<String> GAME = List.of("g0", "g1", "g2", "g3", "g4", "g5", "g6", "g7", "g8", "g9");

    private static List<String> sort(List<String> mods, Map<String, List<String>> before, Map<String, List<String>> after) {
        List<String> all = new ArrayList<>(GAME);
        all.addAll(mods);
        return T13CreativeTabs.sort(all, 10, t -> before.getOrDefault(t, List.of()), t -> after.getOrDefault(t, List.of()), Comparator.naturalOrder());
    }

    @Test
    void unconstrainedModTabsFollowTheGameAndSortById() {
        assertEquals(List.of("g0", "g1", "g2", "g3", "g4", "g5", "g6", "g7", "g8", "g9", "a", "b", "c"),
                sort(List.of("c", "a", "b"), Map.of(), Map.of()));
    }

    @Test
    void tabsBeforeAndAfterOrderModTabs() {
        // z comes after y (withTabsBefore(y)), y after x; w comes before x (withTabsAfter(x)).
        List<String> out = sort(List.of("z", "y", "x", "w"), Map.of("z", List.of("y"), "y", List.of("x")), Map.of("w", List.of("x")));
        assertEquals(List.of("w", "x", "y", "z"), out.subList(10, 14));
        assertEquals(GAME, out.subList(0, 10));
    }

    @Test
    void aConstrainedTabFollowsOnlyItsConstraints() {
        // b0 only has to follow g3, and wins the tie against g4 by id; m too, but loses every tie to the game's tabs.
        assertEquals(List.of("g0", "g1", "g2", "g3", "b0", "g4", "g5", "g6", "g7", "g8", "g9", "a"),
                sort(List.of("a", "b0"), Map.of("b0", List.of("g3")), Map.of()));
        assertEquals(List.of("a", "m"), sort(List.of("a", "m"), Map.of("m", List.of("g3")), Map.of()).subList(10, 12));
        // As in Forge, the game's last tab also precedes the first mod tab, so that tab cannot go before a game tab.
        assertThrows(IllegalStateException.class, () -> sort(List.of("m"), Map.of(), Map.of("m", List.of("g4"))));
    }

    @Test
    void unknownTabsAreIgnoredAndCyclesThrow() {
        assertEquals(List.of("a"), sort(List.of("a"), Map.of("a", List.of("missing:tab")), Map.of()).subList(10, 11));
        assertThrows(IllegalStateException.class, () -> sort(List.of("a", "b"), Map.of("a", List.of("b"), "b", List.of("a")), Map.of()));
    }
}
