package dev.universalcraft.join;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JoinRulesTest {
    private static final JoinRules.Mod ONE = new JoinRules.Mod("one", "1.0", "One");
    private static final JoinRules.Mod TWO = new JoinRules.Mod("two", "2.0", "Two");

    @Test
    void theSameVersionAndModsMayJoinAndExtraModsDoNotMatter() {
        assertNull(JoinRules.problem("0.5.2", List.of(ONE), "0.5.2", List.of(TWO, ONE)));
        assertNull(JoinRules.problem("0.5.2", List.of(), "0.5.2", List.of()));
    }

    @Test
    void anotherVersionOfUniversalCraftIsNamed() {
        String said = JoinRules.problem("0.5.3", List.of(ONE), "0.5.2", List.of(ONE));
        assertTrue(said.contains("0.5.3") && said.contains("you have 0.5.2"), said);
    }

    @Test
    void missingAndDifferentModsAreListed() {
        String said = JoinRules.problem("0.5.2", List.of(ONE, TWO), "0.5.2", List.of(new JoinRules.Mod("two", "1.9", "Two")));
        assertTrue(said.contains("Missing:\nOne 1.0"), said);
        assertTrue(said.contains("Two: server 2.0, you 1.9"), said);
    }

    @Test
    void aLongListIsCutShort() {
        List<JoinRules.Mod> many = IntStream.range(0, 30).mapToObj(i -> new JoinRules.Mod("m" + i, "1", "Mod" + i)).toList();
        String said = JoinRules.noAnswer("0.5.2", many);
        assertTrue(said.contains("Mod11 1") && !said.contains("Mod12 1") && said.contains("and 18 more"), said);
    }
}
