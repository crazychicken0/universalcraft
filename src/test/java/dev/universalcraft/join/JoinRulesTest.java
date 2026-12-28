package dev.universalcraft.join;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JoinRulesTest {
    private static final JoinRules.Mod ONE = new JoinRules.Mod("one", "1.0", "One");
    private static final JoinRules.Mod TWO = new JoinRules.Mod("two", "2.0", "Two");

    private static JoinRules.Game loader(String version, JoinRules.Mod... mods) {
        return new JoinRules.Game(true, version, List.of(mods));
    }

    private static JoinRules.Game fabricMod(JoinRules.Mod... mods) {
        return new JoinRules.Game(false, "0.1.0", List.of(mods));
    }

    @Test
    void theSameVersionAndModsMayJoin() {
        assertNull(JoinRules.problem(loader("0.5.2", ONE), loader("0.5.2", ONE)));
    }

    @Test
    void anotherLoaderVersionIsNamedWhenTheServerHasMods() {
        String said = JoinRules.problem(loader("0.5.3", ONE), loader("0.5.2", ONE));
        assertTrue(said.contains("loader 0.5.3") && said.contains("you have 0.5.2"), said);
    }

    @Test
    void aServerWithoutModsRefusesNobodyForTheVersion() {
        assertNull(JoinRules.problem(loader("0.5.3"), loader("0.5.2")));
        assertNull(JoinRules.problem(loader("0.5.3"), fabricMod()));
        assertNull(JoinRules.problem(fabricMod(), loader("0.5.2")));
    }

    @Test
    void acrossTheTwoRoutesOnlyTheModsAreCompared() {
        assertNull(JoinRules.problem(loader("0.5.2", ONE), fabricMod(ONE)));
        assertNull(JoinRules.problem(fabricMod(ONE), loader("0.5.2", ONE)));
        String said = JoinRules.problem(loader("0.5.2", ONE), fabricMod());
        assertTrue(said.contains("One 1.0") && said.contains("loader 0.5.2") && !said.contains("0.1.0"), said);
    }

    @Test
    void missingAndDifferentModsAreListed() {
        String said = JoinRules.problem(loader("0.5.2", ONE, TWO), loader("0.5.2", new JoinRules.Mod("two", "1.9", "Two")));
        assertTrue(said.contains("Missing:\nOne 1.0"), said);
        assertTrue(said.contains("Two: server 2.0, you 1.9"), said);
    }

    @Test
    void aGameWithoutTheCheckIsToldWhatToInstall() {
        String said = JoinRules.noAnswer(loader("0.5.3", ONE));
        assertTrue(said.contains("UniversalCraft loader 0.5.3") && said.contains("One 1.0"), said);
    }

    @Test
    void aLongListIsCutShort() {
        JoinRules.Mod[] many = IntStream.range(0, 30).mapToObj(i -> new JoinRules.Mod("m" + i, "1", "Mod" + i)).toArray(JoinRules.Mod[]::new);
        String said = JoinRules.noAnswer(loader("0.5.2", many));
        assertTrue(said.contains("Mod11 1") && !said.contains("Mod12 1") && said.contains("and 18 more"), said);
    }
}
