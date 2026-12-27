package dev.universalcraft.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Reads the subset of TOML used by mods.toml: tables, arrays of tables, and scalar values kept as strings. */
record Toml(Map<String, String> root, Map<String, List<Map<String, String>>> all) {

    List<Map<String, String>> tables(String name) {
        return all.getOrDefault(name, List.of());
    }

    static Toml parse(String text) {
        Map<String, String> root = new LinkedHashMap<>();
        Map<String, List<Map<String, String>>> all = new LinkedHashMap<>();
        Map<String, String> current = root;
        String[] lines = text.split("\\R");
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].strip();
            if (line.isEmpty() || line.startsWith("#")) continue;
            if (line.startsWith("[")) {
                String name = uncomment(line).replaceAll("[\\[\\]\"'\\s]", "");
                current = new LinkedHashMap<>();
                all.computeIfAbsent(name, k -> new ArrayList<>()).add(current);
                continue;
            }
            int eq = line.indexOf('=');
            if (eq < 0) continue;
            String key = line.substring(0, eq).strip().replace("\"", "");
            String value = line.substring(eq + 1).strip();
            String fence = value.startsWith("'''") ? "'''" : value.startsWith("\"\"\"") ? "\"\"\"" : null;
            if (fence != null) {
                StringBuilder sb = new StringBuilder(value.substring(3));
                while (sb.indexOf(fence) < 0 && ++i < lines.length) sb.append('\n').append(lines[i]);
                int end = sb.indexOf(fence);
                value = end < 0 ? sb.toString() : sb.substring(0, end);
            } else {
                value = uncomment(value);
                if (value.length() >= 2 && (value.startsWith("\"") || value.startsWith("'"))) {
                    value = value.substring(1, value.length() - 1);
                }
            }
            current.put(key, value);
        }
        return new Toml(root, all);
    }

    /** Drops a trailing comment, ignoring '#' inside quotes. */
    private static String uncomment(String s) {
        char quote = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (quote != 0) {
                if (c == quote) quote = 0;
            } else if (c == '"' || c == '\'') {
                quote = c;
            } else if (c == '#') {
                return s.substring(0, i).strip();
            }
        }
        return s.strip();
    }
}
