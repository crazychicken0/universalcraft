package dev.universalcraft.join;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Whether a player's game fits a server, and what to tell the player when it does not. A player needs the server's
 * UniversalCraft version and every mod the server converted or loaded as a UniversalCraft mod, in the same version.
 */
public final class JoinRules {
    /** One mod that both sides need. */
    public record Mod(String id, String version, String name) {
        String shown() {
            return name + " " + version;
        }
    }

    private static final int LISTED = 12;

    private JoinRules() {
    }

    /** For a game that cannot answer the question at all: no UniversalCraft, or one from before the check. */
    public static String noAnswer(String serverVersion, List<Mod> server) {
        return "This server needs UniversalCraft " + serverVersion + ".\n"
                + "Your game has no UniversalCraft, or an older one.\n\n"
                + "Install it, and put these mods in your mods folder:\n" + list(server.stream().map(Mod::shown).toList());
    }

    /** Null when the player may join. Extra mods of the player are no reason to refuse. */
    public static String problem(String serverVersion, List<Mod> server, String clientVersion, List<Mod> client) {
        if (!serverVersion.equals(clientVersion)) {
            return "This server runs UniversalCraft " + serverVersion + " and you have " + clientVersion + ".\n"
                    + "Install UniversalCraft " + serverVersion + ", then join again.";
        }
        Map<String, Mod> theirs = new LinkedHashMap<>();
        client.forEach(m -> theirs.put(m.id(), m));
        List<String> missing = new ArrayList<>(), different = new ArrayList<>();
        for (Mod m : server) {
            Mod has = theirs.get(m.id());
            if (has == null) {
                missing.add(m.shown());
            } else if (!has.version().equals(m.version())) {
                different.add(m.name() + ": server " + m.version() + ", you " + has.version());
            }
        }
        if (missing.isEmpty() && different.isEmpty()) {
            return null;
        }
        StringBuilder out = new StringBuilder("Your mods do not match this server's.\n");
        if (!missing.isEmpty()) {
            out.append("\nMissing:\n").append(list(missing));
        }
        if (!different.isEmpty()) {
            out.append("\nOther version:\n").append(list(different));
        }
        return out.append("\nPut the server's mod files in your mods folder.\n"
                + "If UniversalCraft asked about known problems at start, choose to load the mods.").toString();
    }

    private static String list(List<String> entries) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < Math.min(entries.size(), LISTED); i++) {
            out.append(entries.get(i)).append('\n');
        }
        if (entries.size() > LISTED) {
            out.append("and ").append(entries.size() - LISTED).append(" more\n");
        }
        return out.toString();
    }
}
