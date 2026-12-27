package org.apache.maven.artifact.versioning;

import java.math.BigInteger;
import java.util.ArrayList;
import java.math.BigInteger;
import java.util.List;
import java.math.BigInteger;
import java.util.Locale;
import java.math.BigInteger;
import java.util.regex.Matcher;
import java.math.BigInteger;
import java.util.regex.Pattern;

/** Written for UniversalCraft from Maven's documentation of version order. */
public class DefaultArtifactVersion implements ArtifactVersion {
    private static final Pattern PARTS = Pattern.compile("(\\d{1,9})(?:\\.(\\d{1,9}))?(?:\\.(\\d{1,9}))?(?:-(.*))?");
    private static final List<String> QUALIFIERS = List.of("alpha", "beta", "milestone", "rc", "snapshot", "", "sp");

    private String text;
    private Integer major, minor, incremental, build;
    private String qualifier;
    private List<Object> items;

    public DefaultArtifactVersion(String version) {
        parseVersion(version);
    }

    @Override
    public final void parseVersion(String version) {
        text = version;
        items = items(version.toLowerCase(Locale.ROOT));
        major = minor = incremental = build = null;
        qualifier = null;
        Matcher m = PARTS.matcher(version);
        if (!m.matches()) {
            qualifier = version;
            return;
        }
        major = Integer.valueOf(m.group(1));
        if (m.group(2) != null) minor = Integer.valueOf(m.group(2));
        if (m.group(3) != null) incremental = Integer.valueOf(m.group(3));
        String rest = m.group(4);
        if (rest == null) return;
        if (rest.matches("0|[1-9]\\d{0,8}")) build = Integer.valueOf(rest);
        else qualifier = rest;
    }

    private static int or0(Integer i) {
        return i == null ? 0 : i;
    }

    @Override
    public int getMajorVersion() {
        return or0(major);
    }

    @Override
    public int getMinorVersion() {
        return or0(minor);
    }

    @Override
    public int getIncrementalVersion() {
        return or0(incremental);
    }

    @Override
    public int getBuildNumber() {
        return or0(build);
    }

    @Override
    public String getQualifier() {
        return qualifier;
    }

    /** Numbers, words, and a nested list for what follows each dash. Trailing zeros and release words are dropped. */
    private static List<Object> items(String s) {
        List<Object> root = new ArrayList<>(), at = root;
        List<List<Object>> all = new ArrayList<>(List.of(root));
        int i = 0;
        while (i < s.length()) {
            char c = s.charAt(i);
            if (c == '.' || c == '-') {
                if (i == 0 || ".-".indexOf(s.charAt(i - 1)) >= 0) at.add(BigInteger.ZERO);
                i++;
                if (c == '-') {
                    List<Object> next = new ArrayList<>();
                    at.add(next);
                    all.add(at = next);
                }
                continue;
            }
            int start = i;
            boolean digit = Character.isDigit(c);
            while (i < s.length() && ".-".indexOf(s.charAt(i)) < 0 && Character.isDigit(s.charAt(i)) == digit) i++;
            String word = s.substring(start, i);
            if (digit) {
                at.add(new BigInteger(word));
            } else {
                boolean beforeNumber = i < s.length() && Character.isDigit(s.charAt(i));
                at.add(switch (word) {
                    case "a" -> beforeNumber ? "alpha" : word;
                    case "b" -> beforeNumber ? "beta" : word;
                    case "m" -> beforeNumber ? "milestone" : word;
                    case "ga", "final", "release" -> "";
                    case "cr" -> "rc";
                    default -> word;
                });
            }
            // A change between digits and letters counts as a dash.
            if (i < s.length() && ".-".indexOf(s.charAt(i)) < 0) {
                List<Object> next = new ArrayList<>();
                at.add(next);
                all.add(at = next);
            }
        }
        for (int l = all.size() - 1; l >= 0; l--) {
            List<Object> list = all.get(l);
            for (int k = list.size() - 1; k >= 0; k--) {
                Object o = list.get(k);
                if (o.equals(BigInteger.ZERO) || o.equals("") || o instanceof List<?> n && n.isEmpty()) list.remove(k);
                else if (!(o instanceof List)) break;
            }
        }
        return root;
    }

    private static int rank(Object o) {
        return o instanceof BigInteger ? 2 : o instanceof List ? 1 : 0;
    }

    private static String word(String s) {
        int i = QUALIFIERS.indexOf(s);
        return i < 0 ? QUALIFIERS.size() + "-" + s : String.valueOf(i);
    }

    private static int compare(Object a, Object b) {
        if (a == null && b == null) return 0;
        if (a == null) return -compare(b, null);
        if (b == null) {
            if (a instanceof BigInteger n) return n.signum();
            if (a instanceof String s) return word(s).compareTo(word(""));
            for (Object o : (List<?>) a) {
                int c = compare(o, null);
                if (c != 0) return c;
            }
            return 0;
        }
        if (rank(a) != rank(b)) return Integer.compare(rank(a), rank(b));
        if (a instanceof BigInteger n) return n.compareTo((BigInteger) b);
        if (a instanceof String s) return word(s).compareTo(word((String) b));
        List<?> x = (List<?>) a, y = (List<?>) b;
        for (int i = 0; i < Math.max(x.size(), y.size()); i++) {
            int c = compare(i < x.size() ? x.get(i) : null, i < y.size() ? y.get(i) : null);
            if (c != 0) return c;
        }
        return 0;
    }

    @Override
    public int compareTo(ArtifactVersion other) {
        return compare(items, other instanceof DefaultArtifactVersion d ? d.items : new DefaultArtifactVersion(other.toString()).items);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof ArtifactVersion v && compareTo(v) == 0;
    }

    @Override
    public int hashCode() {
        return items.hashCode();
    }

    @Override
    public String toString() {
        return text;
    }
}
