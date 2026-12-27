package dev.universalcraft.core;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;

import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Carries a mod from the runtime names of one version to those of another. Intermediary ids are unique across the
 * whole game, so members need no owner to be looked up.
 *
 * <ul>
 * <li>To a version with intermediary names: redirects ids that disappeared although Mojang kept the same class, name
 *     and signature.
 * <li>To a version with Mojang's names (26.1 on): every id becomes a Mojang name. Ids are first followed as far as
 *     1.21.11, the last version that has them, because they survive most renames; renames after that are detected
 *     by {@link Renames}. What no longer exists keeps its old Mojang name, so rules and reports can refer to it.
 * </ul>
 */
final class Bridge extends Remapper {
    /** The last version with intermediary names, and the first without. */
    static final String LAST_INTERMEDIARY = "1.21.11", FIRST_NAMED = "26.1";

    private static final Pattern MEMBER = Pattern.compile("(?:method|field|comp)_\\d+");
    private static final Pattern TOKEN = Pattern.compile("(?<![a-z_/.$])(?:net|com)([/.])(?:minecraft|mojang)(?:\\1[a-z]\\w*)*\\1(?:class_\\d+|[A-Z]\\w*)(?:\\$\\w+)*"
            + "|(?:\\b|(?<=\\$))(?:method|field|comp)_\\d+");
    private static final Pattern HEADER = Pattern.compile("\\A((?:accessWidener|classTweaker)\\s+v\\d+\\s+)intermediary\\b");

    interface Games {
        Game get(String version) throws IOException;
    }

    private final Map<String, String> classes = new HashMap<>();
    private final Map<String, String> members = new HashMap<>();
    /** From a version without ids, members are looked up by owner instead, through the mod's own classes too. */
    private final Names owned = new Names();
    private Remapper byOwner;
    Map<String, ClassInfo> own = Map.of();
    /** Whether names leave the intermediary namespace. */
    private final boolean toNamed;
    /** Old names actually rewritten so far. */
    final Set<String> used = new HashSet<>();

    Bridge(Game from, Game to, Games games) throws IOException {
        toNamed = to.named && !from.named;
        if (from == to) return;
        if (to.named) {
            Game last = from.named ? from : games.get(LAST_INTERMEDIARY);
            Renames.Found found = Renames.load(last, to, games);
            Map<String, String> renames = found.classes();
            if (from.named) {
                classes.putAll(renames);
                found.members().forEach((old, now) -> {
                    int dot = old.indexOf('.');
                    String key = old.substring(dot + 1);
                    (key.indexOf('(') < 0 ? owned.fields : owned.methods)
                            .computeIfAbsent(old.substring(0, dot), k -> new HashMap<>()).put(key, MemberRenames.name(now));
                });
                byOwner = owned.remapper(n -> own.containsKey(n) ? own.get(n) : from.classes.get(n));
                return;
            }
            renamed(last, to, found);
            Map<String, String> lastClasses = new HashMap<>();
            last.mojang().toIntermediary().classes.forEach((named, id) -> lastClasses.put(id, named));
            from.mojang().toIntermediary().classes.forEach((named, id) -> {
                String now = lastClasses.getOrDefault(id, named);
                classes.put(id, renames.getOrDefault(now, now));
            });
            ids(last);
            ids(from);
            return;
        }
        if (from.named) throw new IOException("mods for Minecraft " + from.version + " cannot be converted back to " + to.version);
        Names a = from.mojang().toIntermediary(), b = to.mojang().toIntermediary();
        a.classes.forEach((named, old) -> {
            String now = b.classes.get(named);
            if (now != null && !now.equals(old) && !to.classes.containsKey(old)) classes.put(old, now);
        });
        members(a.methods, b.methods);
        members(a.fields, b.fields);
    }

    /**
     * An id covers a method and everything overriding it, so it is renamed only if all its owners that lost the old
     * name agree on the new one, and no owner kept the old one.
     */
    private void renamed(Game last, Game to, Renames.Found found) throws IOException {
        Names n = last.mojang().toIntermediary();
        Map<String, String> votes = new HashMap<>();
        Set<String> rejected = new HashSet<>();
        for (boolean method : new boolean[] {true, false}) {
            (method ? n.methods : n.fields).forEach((owner, m) -> m.forEach((key, id) -> {
                if (!MEMBER.matcher(id).matches()) return;
                String now = found.members().get(owner + "." + key);
                if (now != null) {
                    String previous = votes.putIfAbsent(id, MemberRenames.name(now));
                    if (previous != null && !previous.equals(MemberRenames.name(now))) rejected.add(id);
                    return;
                }
                String same = MemberRenames.moved(owner + "." + key, found.classes());
                ClassInfo c = to.classes.get(same.substring(0, same.indexOf('.')));
                if (c != null && (method ? c.methods : c.fields).containsKey(same.substring(same.indexOf('.') + 1))) rejected.add(id);
            }));
        }
        votes.keySet().removeAll(rejected);
        members.putAll(votes);
    }

    /** Learns Mojang's name for each id; names learned earlier win. */
    private void ids(Game g) throws IOException {
        Names n = g.mojang().toIntermediary();
        Map<String, String> found = new HashMap<>();
        for (var table : java.util.List.of(n.methods, n.fields)) {
            table.values().forEach(m -> m.forEach((key, id) -> {
                if (MEMBER.matcher(id).matches()) found.merge(id, key.split("[(:]", 2)[0], (x, y) -> x.compareTo(y) <= 0 ? x : y);
            }));
        }
        found.forEach(members::putIfAbsent);
    }

    private void members(Map<String, Map<String, String>> from, Map<String, Map<String, String>> to) {
        Set<String> surviving = new HashSet<>();
        to.values().forEach(m -> surviving.addAll(m.values()));
        Set<String> ambiguous = new HashSet<>();
        from.forEach((owner, map) -> map.forEach((key, old) -> {
            if (surviving.contains(old) || !MEMBER.matcher(old).matches()) return;
            String now = to.getOrDefault(owner, Map.of()).get(key);
            if (now == null || !MEMBER.matcher(now).matches()) return;
            String previous = members.putIfAbsent(old, now);
            if (previous != null && !previous.equals(now)) ambiguous.add(old);
        }));
        members.keySet().removeAll(ambiguous);
    }

    /** What to tell the user about the names changed since {@link #used} was cleared, or null. */
    String note() {
        if (used.isEmpty()) return null;
        return toNamed ? "translated " + used.size() + " names from Fabric's intermediary to Mojang's"
                : "redirected " + used.size() + " names that Minecraft kept but Fabric renumbered, or that Mojang renamed";
    }

    byte[] apply(byte[] bytes) {
        int before = used.size();
        ClassWriter w = new ClassWriter(0);
        new ClassReader(bytes).accept(new ClassRemapper(w, this), 0);
        return !toNamed && used.size() == before && !mentionsUsed(bytes) ? bytes : w.toByteArray();
    }

    private boolean mentionsUsed(byte[] bytes) {
        String text = new String(bytes, java.nio.charset.StandardCharsets.ISO_8859_1);
        return used.stream().anyMatch(text::contains);
    }

    /** Rewrites names inside mixin selectors, refmaps and access wideners. */
    String text(String s) {
        return text(s, null);
    }

    /**
     * Like {@link #text(String)}, but a name this bridge's source version lacks goes through {@code fallback}, whose
     * source has it. Mapping such a name here would rename only its outer class: half old names, half new.
     */
    String text(String s, Bridge fallback) {
        if (toNamed) {
            // Code asks Fabric Loader's mapping resolver for this namespace; Loader calls Mojang's names "official".
            if (s.equals("intermediary")) return "official";
            s = HEADER.matcher(s).replaceFirst("$1official");
        }
        if (s.indexOf('_') < 0 && !s.contains("minecraft") && !s.contains("mojang")) return s;
        return TOKEN.matcher(s).replaceAll(m -> {
            String t = m.group();
            if (m.group(1) == null) {
                Bridge b = fallback != null && !members.containsKey(t) && fallback.members.containsKey(t) ? fallback : this;
                return Matcher.quoteReplacement(b.use(b.members, t));
            }
            String slashed = t.replace('.', '/');
            Bridge b = fallback != null && !knows(slashed) && fallback.knows(slashed) ? fallback : this;
            String c = b.map(slashed);
            return Matcher.quoteReplacement(m.group(1).equals(".") ? c.replace('/', '.') : c);
        });
    }

    /** Whether the source version has this class, or the outer class of an anonymous one. */
    private boolean knows(String name) {
        if (classes.containsKey(name)) return true;
        int nested = name.lastIndexOf('$');
        return nested >= 0 && name.substring(nested + 1).matches("\\d+") && knows(name.substring(0, nested));
    }

    private String use(Map<String, String> table, String old) {
        String now = table.get(old);
        if (now == null || now.equals(old)) return old;
        used.add(old);
        return now;
    }

    @Override
    public String map(String name) {
        int nested = classes.containsKey(name) ? -1 : name.lastIndexOf('$');
        // An unlisted nested class, such as an anonymous one, follows its outer class.
        return nested < 0 ? use(classes, name) : map(name.substring(0, nested)) + name.substring(nested);
    }

    private String note(String old, String now) {
        if (!old.equals(now)) used.add(old);
        return now;
    }

    private String member(String name) {
        if (byOwner != null) return name;
        // Mixin members may carry a prefix: shadow$method_123.
        int prefix = name.lastIndexOf('$') + 1;
        return prefix == 0 ? use(members, name) : name.substring(0, prefix) + use(members, name.substring(prefix));
    }

    @Override
    public String mapMethodName(String owner, String name, String desc) {
        return byOwner == null ? member(name) : note(name, byOwner.mapMethodName(owner, name, desc));
    }

    @Override
    public String mapInvokeDynamicMethodName(String name, String desc) {
        return byOwner == null ? member(name) : note(name, byOwner.mapInvokeDynamicMethodName(name, desc));
    }

    @Override
    public String mapFieldName(String owner, String name, String desc) {
        return byOwner == null ? member(name) : note(name, byOwner.mapFieldName(owner, name, desc));
    }

    @Override
    public String mapRecordComponentName(String owner, String name, String desc) {
        return member(name);
    }

    @Override
    public Object mapValue(Object value) {
        return value instanceof String s ? text(s) : super.mapValue(value);
    }
}
