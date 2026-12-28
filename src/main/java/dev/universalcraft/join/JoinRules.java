package dev.universalcraft.join;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Whether a player's game fits a server, and what to tell the player when it does not. A player needs the mods the
 * server converted or loaded as UniversalCraft mods, in the same version. Two games that both run the UniversalCraft
 * loader need the same loader version too; a UniversalCraft installed as a Fabric mod has versions of its own, which
 * are not compared with the loader's.
 */
public final class JoinRules {
    /** One mod that both sides need. */
    public record Mod(String id, String version, String name) {
        String shown() {
            return name + " " + version;
        }
    }

    /** One game: whether it runs the UniversalCraft loader, the UniversalCraft version it reports, and its mods. */
    public record Game(boolean loader, String version, List<Mod> mods) {
    }

    private static final int LISTED = 12;

    private JoinRules() {
    }

    /** For a game that cannot answer the question at all: no UniversalCraft, or one from before the check. */
    public static String noAnswer(Game server) {
        return "This server needs " + wanted(server) + ".\n"
                + "Your game has no UniversalCraft, or an older one.\n\n"
                + "Install it, and put these mods in your mods folder:\n" + list(server.mods().stream().map(Mod::shown).toList());
    }

    /**
     * Null when the player may join. {@code server.mods} are those both sides need; {@code client.mods} are what the
     * player has of them. A server without such mods refuses nobody.
     */
    public static String problem(Game server, Game client) {
        if (server.mods().isEmpty()) {
            return null;
        }
        if (server.loader() && client.loader() && !server.version().equals(client.version())) {
            return "This server runs " + wanted(server) + " and you have " + client.version() + ".\n"
                    + "Install " + server.version() + " with UniversalCraft-installer.jar, then join again.";
        }
        Map<String, Mod> theirs = new LinkedHashMap<>();
        client.mods().forEach(m -> theirs.put(m.id(), m));
        List<String> missing = new ArrayList<>(), different = new ArrayList<>();
        for (Mod m : server.mods()) {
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
        if (server.loader() && !client.loader()) {
            out.append("\nThe server runs ").append(wanted(server))
                    .append("; your UniversalCraft is a Fabric mod.\nInstall the loader with UniversalCraft-installer.jar.\n");
        }
        return out.append("\nPut the server's mod files in your mods folder.\n"
                + "If UniversalCraft asked about known problems at start, choose to load the mods.").toString();
    }

    private static String wanted(Game server) {
        return (server.loader() ? "the UniversalCraft loader " : "UniversalCraft ") + server.version();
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
