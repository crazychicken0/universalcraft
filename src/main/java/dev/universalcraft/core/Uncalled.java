package dev.universalcraft.core;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Game methods that the old game itself called only on instances of a few of its own classes (in
 * {@code /universalcraft/uncalled.txt}). A mod's override of such a method in a class that descends from none of them
 * was never called by the game, only by the mod, so the game losing the method changes nothing for it: the verifier
 * does not report it as an override no longer called. Each line: {@code OWNER name(desc)ret CALLER...}, where the
 * callers are the classes whose own code called the method on themselves. Names are listed under every naming the
 * verifier may see them in.
 */
final class Uncalled {
    private static final Map<String, List<String>> CALLERS = read();

    private Uncalled() {}

    /**
     * Whether the game never called {@code owner.key} on the mod class whose old ancestors are {@code ancestors}.
     */
    static boolean onlyByTheMod(String owner, String key, List<String> ancestors) {
        List<String> callers = CALLERS.get(owner + "." + key);
        return callers != null && ancestors != null && ancestors.stream().noneMatch(callers::contains);
    }

    private static Map<String, List<String>> read() {
        Map<String, List<String>> out = new HashMap<>();
        try (InputStream in = Uncalled.class.getResourceAsStream("/universalcraft/uncalled.txt")) {
            if (in == null) return out;
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (String line; (line = r.readLine()) != null; ) {
                line = line.strip();
                if (line.isEmpty() || line.startsWith("#")) continue;
                String[] p = line.split("\\s+");
                out.put(p[0] + "." + p[1], new ArrayList<>(List.of(p).subList(2, p.length)));
            }
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        return out;
    }
}
