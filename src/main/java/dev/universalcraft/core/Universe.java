package dev.universalcraft.core;

import org.objectweb.asm.Opcodes;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Everything a mod can link against: its own classes, the game, other supplied jars, then the classpath. */
class Universe {
    private final List<Map<String, ClassInfo>> layers;
    private final Map<String, Optional<ClassInfo>> classpath = new HashMap<>();

    Universe(List<Map<String, ClassInfo>> layers) {
        this.layers = layers;
    }

    ClassInfo get(String name) {
        for (Map<String, ClassInfo> layer : layers) {
            ClassInfo c = layer.get(name);
            if (c != null) return c;
        }
        // Never let a running game's classes stand in for the version being checked.
        if (name.startsWith("net/minecraft/")) return null;
        return classpath.computeIfAbsent(name, n -> {
            try (InputStream in = Universe.class.getClassLoader().getResourceAsStream(n + ".class")) {
                return in == null ? Optional.empty() : Optional.of(ClassInfo.read(in.readAllBytes()));
            } catch (IOException e) {
                return Optional.empty();
            }
        }).orElse(null);
    }

    record Member(ClassInfo owner, int access) {
        boolean is(int flag) {
            return (access & flag) != 0;
        }
    }

    /** {@code member} is null when nothing matched; {@code complete} says whether every ancestor was visible. */
    record Found(Member member, boolean complete) {
        boolean missing() {
            return member == null && complete;
        }
    }

    Found method(String owner, String key) {
        return find(owner, key, true, true);
    }

    Found field(String owner, String key) {
        return find(owner, key, false, true);
    }

    /** Like {@link #method} but ignores {@code owner} itself: what a declaration there would override. */
    Found inherited(String owner, String key) {
        return find(owner, key, true, false);
    }

    private Found find(String owner, String key, boolean method, boolean self) {
        Deque<String> queue = new ArrayDeque<>();
        Set<String> seen = new HashSet<>();
        List<String> interfaces = new java.util.ArrayList<>();
        boolean complete = true;
        Member abstractHit = null;
        // The game's libraries may be absent, but they never declare members with intermediary names.
        boolean intermediary = key.matches("(?:method|field|comp)_\\d+.*");
        String child = null;
        Set<String> supers = new HashSet<>();
        // Superclasses first, as the JVM does, then all superinterfaces. A cycle can only come from broken input.
        for (String c = owner; c != null && supers.add(c); ) {
            ClassInfo info = get(c);
            if (info == null) {
                complete = intermediary && library(c, child);
                break;
            }
            child = c;
            for (String i : info.interfaces) if (get(i) == null && intermediary && library(i, c)) seen.add(i);
            Integer acc = (method ? info.methods : info.fields).get(key);
            boolean skip = !self && c.equals(owner);
            if (acc != null && !skip && !(!self && (acc & (Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC)) != 0)) {
                Member m = new Member(info, acc);
                if (!m.is(Opcodes.ACC_ABSTRACT)) return new Found(m, true);
                if (abstractHit == null) abstractHit = m;
            }
            if (method && key.startsWith("<init>")) break; // constructors are not inherited
            interfaces.addAll(info.interfaces);
            c = info.superName;
        }
        queue.addAll(interfaces);
        while (!queue.isEmpty()) {
            String c = queue.poll();
            if (!seen.add(c)) continue;
            ClassInfo info = get(c);
            if (info == null) {
                complete = false;
                continue;
            }
            Integer acc = (method ? info.methods : info.fields).get(key);
            if (acc != null) {
                Member m = new Member(info, acc);
                if (!m.is(Opcodes.ACC_ABSTRACT)) return new Found(m, true);
                if (abstractHit == null) abstractHit = m;
            }
            for (String i : info.interfaces) if (get(i) != null || !intermediary || !library(i, c)) queue.add(i);
        }
        return new Found(abstractHit, complete);
    }

    /** Whether a class that could not be found is a library class that a game class extends. */
    private static boolean library(String name, String child) {
        return child != null && child.startsWith("net/minecraft/") && !name.startsWith("net/minecraft/");
    }

    List<String> ancestors(String name) {
        return Names.ancestors(name, this::get);
    }
}
