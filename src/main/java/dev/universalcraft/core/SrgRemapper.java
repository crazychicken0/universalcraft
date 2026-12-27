package dev.universalcraft.core;

import org.objectweb.asm.commons.Remapper;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Forge's names (Mojang classes, SRG members) to intermediary. Members are looked up through the class hierarchy.
 * Where part of the hierarchy is unknown, such as a mixin's shadowed members or a class below a Forge API class,
 * the SRG id alone decides, provided it only ever means one intermediary name.
 */
final class SrgRemapper extends Remapper {
    static final Pattern MEMBER = Pattern.compile("(?<![A-Za-z0-9_])[mf]_\\d+_(?![A-Za-z0-9_])");
    private static final Pattern CLASS = Pattern.compile("net([/.])minecraft\\1[\\w/.$]+");
    /** A member named with its owner and descriptor, as mixin selectors and refmaps write it: {@code Lowner;m_1_(..)V}. */
    private static final Pattern OWNED = Pattern.compile("L(net/minecraft/[\\w/$]+);(m_\\d+_)(\\([\\w/$\\[;]*\\)[\\w/$\\[;]+)");

    private final Remapper byOwner;
    private final Names names;
    private final Map<String, String> byId = new HashMap<>();
    /** SRG ids that have several intermediary names, so they need their owner. */
    final Set<String> ambiguous = new TreeSet<>();
    /** SRG names for which nothing was found. */
    final Set<String> unknown = new TreeSet<>();
    int fallbacks;

    SrgRemapper(Names names, Universe universe) {
        this.names = names;
        this.byOwner = names.remapper(universe::get);
        names.methods.values().forEach(m -> m.forEach((key, to) -> id(key.substring(0, key.indexOf('(')), to)));
        names.fields.values().forEach(m -> m.forEach((key, to) -> id(key.substring(0, key.indexOf(':')), to)));
        byId.keySet().removeAll(ambiguous);
    }

    private void id(String srg, String to) {
        if (!MEMBER.matcher(srg).matches()) return;
        String old = byId.putIfAbsent(srg, to);
        if (old != null && !old.equals(to)) ambiguous.add(srg);
    }

    private String byId(String original, String mapped) {
        if (!MEMBER.matcher(mapped).matches()) return mapped;
        String r = byId.get(original);
        if (r == null) unknown.add(original);
        else fallbacks++;
        return r == null ? original : r;
    }

    @Override
    public String map(String name) {
        return names.classes.get(name);
    }

    @Override
    public String mapMethodName(String owner, String name, String desc) {
        return byId(name, byOwner.mapMethodName(owner, name, desc));
    }

    @Override
    public String mapFieldName(String owner, String name, String desc) {
        return byId(name, byOwner.mapFieldName(owner, name, desc));
    }

    @Override
    public String mapInvokeDynamicMethodName(String name, String desc) {
        return byId(name, byOwner.mapInvokeDynamicMethodName(name, desc));
    }

    @Override
    public Object mapValue(Object value) {
        return value instanceof String s ? text(s) : super.mapValue(value);
    }

    /** Names inside reflection strings, mixin selectors and refmaps. */
    String text(String s) {
        // The owner decides first: an override of a generic method has a name of its own, which its id alone leaves open.
        if (s.contains(";m_")) {
            s = OWNED.matcher(s).replaceAll(m -> {
                String to = byOwner.mapMethodName(m.group(1), m.group(2), m.group(3));
                return Matcher.quoteReplacement("L" + m.group(1) + ";" + to + m.group(3));
            });
        }
        if (s.contains("net/minecraft/") || s.contains("net.minecraft.")) {
            s = CLASS.matcher(s).replaceAll(m -> Matcher.quoteReplacement(className(m.group(), m.group(1).equals("."))));
        }
        if (s.contains("_")) {
            s = MEMBER.matcher(s).replaceAll(m -> Matcher.quoteReplacement(byId.getOrDefault(m.group(), m.group())));
        }
        return s;
    }

    private String className(String s, boolean dots) {
        for (int end = s.length(); end > 0; end = s.lastIndexOf('.', end - 1)) {
            String to = names.classes.get(s.substring(0, end).replace('.', '/'));
            if (to != null) return (dots ? to.replace('/', '.') : to) + s.substring(end);
        }
        return s;
    }
}
