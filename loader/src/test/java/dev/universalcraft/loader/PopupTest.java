package dev.universalcraft.loader;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertTrue;

class PopupTest {

    private static void check(boolean ok, String what) {
        assertTrue(ok, what);
    }

    private static Popup.Mod mod(String file, String id, String... facts) {
        List<String> lines = new java.util.ArrayList<>(List.of("mod\t" + id + "\t" + id.toUpperCase()));
        for (String f : facts) lines.add(f.replace('|', '\t'));
        return new Popup.Mod(file, Set.of(id), Verdict.parse(lines));
    }

    @Test
    void theWindowsTextAndAnswers() {
        Popup.Mod good = mod("good.jar", "good", "problems|0", "canLoad|true");
        Popup.Mod bad = mod("bad.jar", "bad", "problems|3", "canLoad|true", "leftout|AMixin", "optional|BMixin.go", "range|good|[2,)|1.0", "report|r.txt");
        Popup.Mod needsBad = mod("child.jar", "child", "problems|0", "canLoad|true", "requires|bad");
        Popup.Mod orphan = mod("orphan.jar", "orphan", "problems|1", "canLoad|false", "missing|mantle", "missing|nothere");
        Popup.Mod needsOrphan = mod("o2.jar", "o2", "problems|0", "canLoad|true", "requires|orphan");
        List<Popup.Mod> all = List.of(good, bad, needsBad, orphan, needsOrphan);

        check(Popup.loaded(all, Popup.Choice.LOAD_ANYWAY).equals(Set.of("good.jar", "bad.jar", "child.jar")), "load anyway");
        check(Popup.loaded(all, Popup.Choice.WITHOUT).equals(Set.of("good.jar")), "without, and what needs them");
        check(Popup.loaded(all, Popup.Choice.QUIT).isEmpty(), "quit");

        Popup.Model model = Popup.model(all, List.of(new ModJar("Mantle-1.21.1.jar", Set.of("mantle"), "NeoForge", "1.21.1")));
        String text = String.join("\n", model.lines());
        check(model.sections().size() == 3 && model.canLoadAnyway(), "two troubled mods and one dragged along");
        check(text.contains("It needs a mod that cannot be loaded, so it is left out too."), "dependents");
        check(text.contains("BAD (bad.jar)") && text.contains("3 known problems"), "count");
        check(text.contains("Needs the mod 'mantle'. Mantle-1.21.1.jar is installed, but it is built for NeoForge for Minecraft 1.21.1."), "wrong loader");
        check(text.contains("Needs the mod 'nothere', which is not installed."), "absent");
        check(text.contains("in a version of [2,), but version 1.0 is installed"), "range");
        check(text.contains("AMixin") && text.contains("BMixin.go") && text.contains("cannot be loaded anyway"), "mixins");
        check(Popup.Model.of(model.lines()).equals(model), "the text file keeps everything");
        check(!Popup.model(List.of(orphan), List.of()).canLoadAnyway(), "nothing to load anyway");

        check(Popup.choice(10) == Popup.Choice.LOAD_ANYWAY && Popup.choice(21) == Popup.Choice.WITHOUT && Popup.choice(12) == Popup.Choice.QUIT, "exits");
        check(Popup.choice(1) == null && Popup.choice(3) == null, "no window");
        check(Popup.remember(20) && !Popup.remember(10), "tick box");
        check(Popup.remembered("k\tLOAD_ANYWAY\n", "k") == Popup.Choice.LOAD_ANYWAY, "remembered");
        check(Popup.remembered("k\tLOAD_ANYWAY", "other") == null && Popup.remembered("k\tQUIT", "k") == null, "forgotten");

        Popup.Mod warned = mod("neo.jar", "neo", "problems|1", "canLoad|true");
        warned.verdict().warnings.add("optional neoforge.jar not found for NeoForge mod(s) neo.jar; they may be missing parts.");
        String warnedText = String.join("\n", Popup.model(List.of(warned), List.of()).lines());
        check(warnedText.contains("optional neoforge.jar not found") && warnedText.contains("may be missing parts"), "loader warning shown in popup");
    }
}
