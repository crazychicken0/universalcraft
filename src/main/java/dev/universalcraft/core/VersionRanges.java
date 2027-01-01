package dev.universalcraft.core;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Whether a mod's version is one a dependency asks for: Maven ranges (Forge, NeoForge) and simple Fabric predicates. */
public final class VersionRanges {
    private static final Pattern INTERVAL = Pattern.compile("([\\[(])([^\\[\\]()]*)([\\])])");
    private static final Pattern NEO_VERSION = Pattern.compile("(\\d+\\.\\d+)(?:\\.\\d+)?-(.+)");

    private VersionRanges() { }

    /** A range Maven would not read, or a plain version (which Maven treats as a preference), allows anything. */
    public static boolean maven(String range, String version) {
        String r = range.replace(" ", "");
        if (r.isEmpty() || r.equals("*") || !r.startsWith("[") && !r.startsWith("(")) return true;
        Matcher m = INTERVAL.matcher(r);
        boolean any = false;
        while (m.find()) {
            any = true;
            String[] ends = m.group(2).split(",", -1);
            if (ends.length == 1) {
                if (compare(version, ends[0]) == 0) return true;
                continue;
            }
            if (ends.length != 2) return true;
            boolean low = ends[0].isEmpty() || (m.group(1).equals("[") ? compare(version, ends[0]) >= 0 : compare(version, ends[0]) > 0);
            boolean high = ends[1].isEmpty() || (m.group(3).equals("]") ? compare(version, ends[1]) <= 0 : compare(version, ends[1]) < 0);
            if (low && high) return true;
        }
        return !any;
    }

    /** NeoForge mods often publish versions as Minecraft-version-mod-version, while ranges compare only mod versions. */
    public static boolean neoForge(String range, String version) {
        if (maven(range, version)) return true;
        Matcher found = NEO_VERSION.matcher(version);
        if (!found.matches()) return false;
        String game = found.group(1), mod = found.group(2);
        Matcher interval = INTERVAL.matcher(range.replace(" ", ""));
        boolean any = false;
        while (interval.find()) {
            any = true;
            String[] ends = interval.group(2).split(",", -1);
            if (ends.length == 1) {
                String exact = neoMod(game, ends[0]);
                if (exact != null && compare(mod, exact) == 0) return true;
                continue;
            }
            if (ends.length != 2) return true;
            String lowEnd = ends[0].isEmpty() ? null : neoMod(game, ends[0]);
            String highEnd = ends[1].isEmpty() ? null : neoMod(game, ends[1]);
            if ((!ends[0].isEmpty() && lowEnd == null) || (!ends[1].isEmpty() && highEnd == null)) continue;
            boolean low = lowEnd == null || (interval.group(1).equals("[") ? compare(mod, lowEnd) >= 0 : compare(mod, lowEnd) > 0);
            boolean high = highEnd == null || (interval.group(3).equals("]") ? compare(mod, highEnd) <= 0 : compare(mod, highEnd) < 0);
            if (low && high) return true;
        }
        return !any;
    }

    private static String neoMod(String game, String endpoint) {
        Matcher m = NEO_VERSION.matcher(endpoint);
        return m.matches() && m.group(1).equals(game) ? m.group(2) : null;
    }

    /** One Fabric predicate string: space separated terms that must all hold. Anything not understood holds. */
    public static boolean fabric(String predicate, String version) {
        for (String term : predicate.trim().split("\\s+")) {
            Matcher m = Pattern.compile("(>=|<=|>|<|=)?(\\d[\\w.+-]*)").matcher(term);
            if (!m.matches()) continue;
            int c = compare(version, m.group(2));
            boolean holds = switch (m.group(1) == null ? "=" : m.group(1)) {
                case ">=" -> c >= 0;
                case "<=" -> c <= 0;
                case ">" -> c > 0;
                case "<" -> c < 0;
                default -> c == 0;
            };
            if (!holds) return false;
        }
        return true;
    }

    /** Compares as Maven does for the versions mods use: numbers by value, and a qualifier such as -beta before none. */
    public static int compare(String a, String b) {
        List<Object> x = parts(a), y = parts(b);
        for (int i = 0; i < Math.max(x.size(), y.size()); i++) {
            Object p = i < x.size() ? x.get(i) : null, q = i < y.size() ? y.get(i) : null;
            int c;
            if (p instanceof Long l && q instanceof Long k) c = l.compareTo(k);
            else if (p instanceof String s && q instanceof String t) c = s.compareTo(t);
            else if (p == null) c = q instanceof Long k ? Long.compare(0, k) : 1;
            else if (q == null) c = p instanceof Long l ? Long.compare(l, 0) : -1;
            else c = p instanceof Long ? 1 : -1;
            if (c != 0) return c;
        }
        return 0;
    }

    private static List<Object> parts(String version) {
        List<Object> out = new ArrayList<>();
        int build = version.indexOf('+');
        Matcher m = Pattern.compile("\\d+|[A-Za-z]+").matcher(build < 0 ? version : version.substring(0, build));
        while (m.find()) {
            String s = m.group();
            if (Character.isDigit(s.charAt(0))) out.add(Long.parseLong(s.length() > 18 ? s.substring(0, 18) : s));
            else out.add(s.toLowerCase(java.util.Locale.ROOT));
        }
        return out;
    }
}
