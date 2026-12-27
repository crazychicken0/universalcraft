package dev.universalcraft.core;

import org.objectweb.asm.Type;
import org.objectweb.asm.commons.Remapper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/** A one-directional name mapping. Member maps are keyed by owner, then by {@link ClassInfo} member key. */
public final class Names {
    public final Map<String, String> classes = new HashMap<>();
    public final Map<String, Map<String, String>> methods = new HashMap<>();
    public final Map<String, Map<String, String>> fields = new HashMap<>();

    void method(String owner, String key, String to) {
        methods.computeIfAbsent(owner, k -> new HashMap<>()).put(key, to);
    }

    void field(String owner, String key, String to) {
        fields.computeIfAbsent(owner, k -> new HashMap<>()).put(key, to);
    }

    /** Parses Fabric intermediary mappings (tiny v1 or v2), official to intermediary. */
    public static Names tiny(List<String> lines) {
        Names n = new Names();
        boolean v2 = lines.get(0).startsWith("tiny\t2");
        String owner = null;
        for (String line : lines.subList(1, lines.size())) {
            String[] p = line.split("\t", -1);
            if (v2) {
                if (p[0].equals("c")) {
                    owner = p[1];
                    n.classes.put(p[1], p[2]);
                } else if (p.length >= 5 && p[0].isEmpty() && p[1].equals("m")) {
                    n.method(owner, p[3] + p[2], p[4]);
                } else if (p.length >= 5 && p[0].isEmpty() && p[1].equals("f")) {
                    n.field(owner, p[3] + ":" + p[2], p[4]);
                }
            } else {
                switch (p[0]) {
                    case "CLASS" -> n.classes.put(p[1], p[2]);
                    case "METHOD" -> n.method(p[1], p[3] + p[2], p[4]);
                    case "FIELD" -> n.field(p[1], p[3] + ":" + p[2], p[4]);
                    default -> { }
                }
            }
        }
        return n;
    }

    /** Parses Mojang's ProGuard log (named to official) and returns it inverted: official to named. */
    public static Names proguard(List<String> lines) {
        Map<String, String> toObf = new HashMap<>();
        for (String line : lines) {
            if (line.startsWith("#") || line.startsWith(" ") || line.isBlank()) continue;
            int arrow = line.indexOf(" -> ");
            toObf.put(line.substring(0, arrow), line.substring(arrow + 4, line.length() - 1).replace('.', '/'));
        }
        Names n = new Names();
        toObf.forEach((named, obf) -> n.classes.put(obf, named.replace('.', '/')));
        String owner = null;
        for (String line : lines) {
            if (line.startsWith("#") || line.isBlank()) continue;
            int arrow = line.indexOf(" -> ");
            if (!line.startsWith(" ")) {
                owner = toObf.get(line.substring(0, arrow));
                continue;
            }
            String obfName = line.substring(arrow + 4).trim();
            String left = line.substring(0, arrow).trim();
            int paren = left.indexOf('(');
            if (paren < 0) {
                int space = left.indexOf(' ');
                n.field(owner, obfName + ":" + desc(left.substring(0, space), toObf), left.substring(space + 1));
            } else {
                left = left.substring(left.lastIndexOf(':', paren) + 1);
                paren = left.indexOf('(');
                int space = left.indexOf(' ');
                StringBuilder d = new StringBuilder("(");
                String args = left.substring(paren + 1, left.indexOf(')'));
                if (!args.isEmpty()) for (String a : args.split(",")) d.append(desc(a, toObf));
                d.append(')').append(desc(left.substring(0, space), toObf));
                n.method(owner, obfName + d, left.substring(space + 1, paren));
            }
        }
        return n;
    }

    /**
     * Parses MCPConfig's tsrg2 file, official to SRG, for members only: its class names are placeholders.
     * It gives fields no descriptor, so {@code lookup} supplies them.
     */
    static Names tsrg(List<String> lines, Function<String, ClassInfo> lookup) {
        if (!lines.get(0).startsWith("tsrg2 ")) throw new IllegalArgumentException("not a tsrg2 file");
        Names n = new Names();
        String owner = null;
        Map<String, List<String>> fieldKeys = new HashMap<>();
        for (String line : lines.subList(1, lines.size())) {
            if (line.startsWith("\t\t")) continue;
            String[] p = line.strip().split(" ");
            if (!line.startsWith("\t")) {
                owner = p[0];
                fieldKeys.clear();
                ClassInfo info = lookup.apply(owner);
                if (info != null) for (String key : info.fields.keySet()) {
                    fieldKeys.computeIfAbsent(key.substring(0, key.indexOf(':')), k -> new ArrayList<>()).add(key);
                }
            } else if (p[1].startsWith("(")) {
                n.method(owner, p[0] + p[1], p[2]);
            } else {
                for (String key : fieldKeys.getOrDefault(p[0], List.of())) n.field(owner, key, p[1]);
            }
        }
        return n;
    }

    private static String desc(String type, Map<String, String> toObf) {
        int dims = 0;
        while (type.endsWith("[]")) {
            type = type.substring(0, type.length() - 2);
            dims++;
        }
        String base = switch (type) {
            case "void" -> "V";
            case "boolean" -> "Z";
            case "byte" -> "B";
            case "char" -> "C";
            case "short" -> "S";
            case "int" -> "I";
            case "long" -> "J";
            case "float" -> "F";
            case "double" -> "D";
            default -> "L" + toObf.getOrDefault(type, type).replace('.', '/') + ";";
        };
        return "[".repeat(dims) + base;
    }

    /**
     * A remapper that finds a member's mapping by walking up the class hierarchy, because mappings only
     * list a member where it is declared while bytecode may name any subclass as the owner.
     */
    public Remapper remapper(Function<String, ClassInfo> lookup) {
        return new Remapper() {
            @Override
            public String map(String internalName) {
                return classes.get(internalName);
            }

            @Override
            public String mapMethodName(String owner, String name, String desc) {
                if (name.startsWith("<") || owner.startsWith("[")) return name;
                String r = find(methods, owner, name + desc, new HashSet<>());
                return r == null ? name : r;
            }

            @Override
            public String mapFieldName(String owner, String name, String desc) {
                String r = find(fields, owner, name + ":" + desc, new HashSet<>());
                return r == null ? name : r;
            }

            @Override
            public String mapInvokeDynamicMethodName(String name, String desc) {
                Type ret = Type.getReturnType(desc);
                if (ret.getSort() != Type.OBJECT) return name;
                // The indy name is the functional interface's method; its descriptor is not known here.
                for (String owner : ancestors(ret.getInternalName(), lookup)) {
                    for (var e : methods.getOrDefault(owner, Map.of()).entrySet()) {
                        if (e.getKey().startsWith(name + "(")) {
                            ClassInfo info = lookup.apply(owner);
                            Integer acc = info == null ? null : info.methods.get(e.getKey());
                            if (acc != null && (acc & org.objectweb.asm.Opcodes.ACC_ABSTRACT) != 0) return e.getValue();
                        }
                    }
                }
                return name;
            }

            private String find(Map<String, Map<String, String>> table, String owner, String key, Set<String> seen) {
                if (owner == null || !seen.add(owner)) return null;
                String r = table.getOrDefault(owner, Map.of()).get(key);
                if (r != null) return r;
                ClassInfo info = lookup.apply(owner);
                if (info == null) return null;
                r = find(table, info.superName, key, seen);
                for (String itf : info.interfaces) {
                    if (r != null) break;
                    r = find(table, itf, key, seen);
                }
                return r;
            }
        };
    }

    /** The class itself followed by everything it extends or implements, as far as it can be resolved. */
    static List<String> ancestors(String name, Function<String, ClassInfo> lookup) {
        List<String> out = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        List<String> queue = new ArrayList<>(List.of(name));
        for (int i = 0; i < queue.size(); i++) {
            String c = queue.get(i);
            if (!seen.add(c)) continue;
            out.add(c);
            ClassInfo info = lookup.apply(c);
            if (info == null) continue;
            if (info.superName != null) queue.add(info.superName);
            queue.addAll(info.interfaces);
        }
        return out;
    }
}
