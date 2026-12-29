package dev.universalcraft.core;

import java.io.IOException;
import java.util.List;

/** Lets the developer tool check the bundled rules. */
public final class RuleCheck {
    private RuleCheck() {
    }

    public static List<String> run(Game target) throws IOException {
        Rules rules = Rules.load();
        List<String> out = new java.util.ArrayList<>(rules.check(target.classes));
        // Again with the rules for old versions in place of the general ones.
        rules.source("1.0", true);
        for (String s : rules.check(target.classes)) if (!out.contains(s)) out.add(s);
        rules.sourceNeoForge("1.0");
        for (String s : rules.check(target.classes)) if (!out.contains(s)) out.add(s);
        return out;
    }
}
