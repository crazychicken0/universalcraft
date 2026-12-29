package dev.universalcraft.forge;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Reads and writes the TOML that Forge configs use: nested tables, strings, numbers, booleans and lists. Anything else
 * (dates, inline tables, arrays of tables) is an error rather than a silent loss of the user's settings.
 */
public final class ConfigFile {
    private final String text;
    /** Whether tables may be written inline or in arrays, which only files that are never written back may do. */
    private final boolean tables;
    private int pos;

    private ConfigFile(String text, boolean tables) {
        this.text = text.replace("\r\n", "\n").replace("\uFEFF", "");
        this.tables = tables;
    }

    public static Map<String, Object> parse(String text) {
        return new ConfigFile(text, false).document();
    }

    /** Reads a file such as neoforge.mods.toml. */
    public static Map<String, Object> parseTables(String text) {
        return new ConfigFile(text, true).document();
    }

    private Map<String, Object> document() {
        Map<String, Object> root = new LinkedHashMap<>(), table = root;
        while (skipBlank(true)) {
            if (peek() == '[') {
                pos++;
                boolean array = peek() == '[';
                if (array && !tables) throw error("arrays of tables are not supported");
                if (array) pos++;
                table = root;
                List<String> path = key(']');
                if (array) {
                    for (String key : path.subList(0, path.size() - 1)) table = child(table, key);
                    table = element(table, path.get(path.size() - 1));
                    pos++;
                } else {
                    for (String key : path) table = child(table, key);
                }
                pos++;
            } else {
                List<String> path = key('=');
                pos++;
                Map<String, Object> t = table;
                for (String k : path.subList(0, path.size() - 1)) t = child(t, k);
                skipBlank(false);
                if (t.put(path.get(path.size() - 1), value()) != null) throw error("duplicate key " + path);
            }
            skipBlank(false);
            if (pos < text.length() && peek() != '\n') throw error("unexpected text");
        }
        return root;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> child(Map<String, Object> parent, String key) {
        Object c = parent.computeIfAbsent(key, k -> new LinkedHashMap<String, Object>());
        if (c instanceof List<?> l && !l.isEmpty()) c = l.get(l.size() - 1); // the table begun last
        if (!(c instanceof Map)) throw error(key + " is both a value and a table");
        return (Map<String, Object>) c;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> element(Map<String, Object> parent, String key) {
        if (!(parent.computeIfAbsent(key, k -> new ArrayList<>()) instanceof List<?> l)) throw error(key + " is not an array of tables");
        Map<String, Object> out = new LinkedHashMap<>();
        ((List<Object>) l).add(out);
        return out;
    }

    /** A dotted key, up to but not including {@code end}. */
    private List<String> key(char end) {
        List<String> out = new ArrayList<>();
        while (true) {
            skipBlank(false);
            char c = peek();
            if (c == '"' || c == '\'') {
                out.add(string());
            } else {
                int start = pos;
                while (Character.isLetterOrDigit(peek()) || peek() == '_' || peek() == '-') pos++;
                if (start == pos) throw error("expected a key");
                out.add(text.substring(start, pos));
            }
            skipBlank(false);
            if (peek() == end) return out;
            if (peek() != '.') throw error("expected '.' or '" + end + "'");
            pos++;
        }
    }

    private Object value() {
        char c = peek();
        if (c == '"' || c == '\'') return string();
        if (c == '[') {
            pos++;
            List<Object> out = new ArrayList<>();
            while (true) {
                skipBlank(true);
                if (peek() == ']') {
                    pos++;
                    return out;
                }
                out.add(value());
                skipBlank(true);
                if (peek() == ',') pos++;
                else if (peek() != ']') throw error("expected ',' or ']'");
            }
        }
        if (c == '{' && tables) {
            pos++;
            Map<String, Object> out = new LinkedHashMap<>();
            while (true) {
                skipBlank(true);
                if (peek() == '}') {
                    pos++;
                    return out;
                }
                List<String> path = key('=');
                pos++;
                Map<String, Object> t = out;
                for (String k : path.subList(0, path.size() - 1)) t = child(t, k);
                skipBlank(false);
                t.put(path.get(path.size() - 1), value());
                skipBlank(true);
                if (peek() == ',') pos++;
                else if (peek() != '}') throw error("expected ',' or '}'");
            }
        }
        int start = pos;
        while (pos < text.length() && (" \t\n,]#".indexOf(peek()) < 0 && !(tables && peek() == '}'))) pos++;
        String word = text.substring(start, pos);
        if (word.equals("true") || word.equals("false")) return word.equals("true");
        String number = word.replace("_", "");
        try {
            if (number.matches("[+-]?\\d+")) {
                long l = Long.parseLong(number);
                if (l == (int) l) return (int) l;
                return l;
            }
            if (number.startsWith("0x")) return (int) Long.parseLong(number.substring(2), 16);
            if (number.matches("[+-]?(?:inf|nan)")) {
                return number.endsWith("nan") ? Double.NaN : number.startsWith("-") ? Double.NEGATIVE_INFINITY : Double.POSITIVE_INFINITY;
            }
            if (number.matches("[+-]?\\d+(?:\\.\\d+)?(?:[eE][+-]?\\d+)?")) return Double.parseDouble(number);
        } catch (NumberFormatException e) {
            throw error("bad number " + word);
        }
        throw error("cannot read the value '" + word + "'");
    }

    private String string() {
        char quote = text.charAt(pos);
        String triple = String.valueOf(quote).repeat(3);
        boolean multi = text.startsWith(triple, pos);
        pos += multi ? 3 : 1;
        if (multi && peek() == '\n') pos++;
        StringBuilder sb = new StringBuilder();
        while (true) {
            if (pos >= text.length() || !multi && peek() == '\n') throw error("unfinished string");
            if (multi ? text.startsWith(triple, pos) : peek() == quote) {
                pos += multi ? 3 : 1;
                return sb.toString();
            }
            char c = text.charAt(pos++);
            if (c != '\\' || quote == '\'') {
                sb.append(c);
                continue;
            }
            char e = pos < text.length() ? text.charAt(pos++) : 0;
            switch (e) {
                case 'n' -> sb.append('\n');
                case 't' -> sb.append('\t');
                case 'r' -> sb.append('\r');
                case 'b' -> sb.append('\b');
                case 'f' -> sb.append('\f');
                case '"', '\\' -> sb.append(e);
                case 'u', 'U' -> {
                    int n = e == 'u' ? 4 : 8;
                    if (pos + n > text.length()) throw error("unfinished escape");
                    sb.appendCodePoint(Integer.parseInt(text.substring(pos, pos + n), 16));
                    pos += n;
                }
                case '\n' -> {
                    while (pos < text.length() && Character.isWhitespace(peek())) pos++;
                }
                default -> throw error("unknown escape \\" + e);
            }
        }
    }

    private char peek() {
        return pos < text.length() ? text.charAt(pos) : 0;
    }

    /** Skips spaces and comments, and line ends too if asked. Returns whether any text is left. */
    private boolean skipBlank(boolean lines) {
        while (pos < text.length()) {
            char c = peek();
            if (c == '#') while (pos < text.length() && peek() != '\n') pos++;
            else if (c == ' ' || c == '\t' || c == '\r' || lines && c == '\n') pos++;
            else return true;
        }
        return false;
    }

    private IllegalArgumentException error(String what) {
        return new IllegalArgumentException("line " + (text.substring(0, Math.min(pos, text.length())).chars().filter(c -> c == '\n').count() + 1) + ": " + what);
    }

    // ---- writing ----

    /** @param comment comment lines for a dotted path, or null */
    public static String write(Map<String, Object> values, Function<List<String>, String> comment) {
        StringBuilder sb = new StringBuilder();
        table(sb, values, List.of(), comment);
        return sb.toString();
    }

    @SuppressWarnings("unchecked")
    private static void table(StringBuilder sb, Map<String, Object> table, List<String> path, Function<List<String>, String> comment) {
        String indent = "\t".repeat(path.size());
        // Plain values must come before nested tables, or they would belong to the nested table.
        table.forEach((key, value) -> {
            if (value instanceof Map) return;
            comment(sb, indent, comment.apply(append(path, key)));
            sb.append(indent).append(key(key)).append(" = ").append(value(value)).append('\n');
        });
        table.forEach((key, value) -> {
            if (!(value instanceof Map)) return;
            List<String> child = append(path, key);
            sb.append('\n');
            comment(sb, indent, comment.apply(child));
            sb.append(indent).append('[').append(String.join(".", child.stream().map(ConfigFile::key).toList())).append("]\n");
            table(sb, (Map<String, Object>) value, child, comment);
        });
    }

    private static void comment(StringBuilder sb, String indent, String comment) {
        if (comment != null) for (String line : comment.split("\\R")) sb.append(indent).append('#').append(line).append('\n');
    }

    private static List<String> append(List<String> path, String key) {
        List<String> out = new ArrayList<>(path);
        out.add(key);
        return out;
    }

    private static String key(String key) {
        return key.matches("[A-Za-z0-9_-]+") ? key : quote(key);
    }

    private static String value(Object v) {
        // A table inside a list is written inline.
        if (v instanceof com.electronwill.nightconfig.core.UnmodifiableConfig c) return value(c.valueMap());
        if (v instanceof Map<?, ?> m) return "{" + String.join(", ", m.entrySet().stream().map(e -> key(String.valueOf(e.getKey())) + " = " + value(e.getValue())).toList()) + "}";
        if (v instanceof List<?> l) return "[" + String.join(", ", l.stream().map(ConfigFile::value).toList()) + "]";
        if (v instanceof Double || v instanceof Float) {
            double d = ((Number) v).doubleValue();
            return Double.isNaN(d) ? "nan" : Double.isInfinite(d) ? (d > 0 ? "inf" : "-inf") : v.toString();
        }
        if (v instanceof Number || v instanceof Boolean) return v.toString();
        if (v instanceof Enum<?> e) return quote(e.name());
        if (v instanceof String s) return quote(s);
        throw new IllegalArgumentException("Cannot store a " + v.getClass().getName() + " in a config file");
    }

    private static String quote(String s) {
        StringBuilder sb = new StringBuilder("\"");
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"', '\\' -> sb.append('\\').append(c);
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) sb.append(String.format("\\u%04x", (int) c));
                    else sb.append(c);
                }
            }
        }
        return sb.append('"').toString();
    }
}
