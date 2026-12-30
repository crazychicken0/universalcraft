package dev.universalcraft.core;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Carries UniversalCraft's own compiled shims and NeoForge layer to a target with other names, the way a mod is
 * carried. A method that does not link there is removed, along with whatever calls it, so that nothing can fail
 * halfway at runtime: rules that need it switch off and the converter reports a blocker instead.
 *
 * <p>Runs twice in the build. Without an overlay, everything is carried over unchecked, for the target's own sources
 * to compile against. With the folder of those compiled classes, they take precedence and the rest is checked.
 */
public final class Port {
    private static final List<String> GAME_FACING = List.of("dev/universalcraft/shim/", "dev/universalcraft/neo/", "dev/universalcraft/forge/",
            "dev/universalcraft/world/", "dev/universalcraft/client/", "dev/universalcraft/gui2/", "dev/universalcraft/input/", "dev/universalcraft/gui/", "dev/universalcraft/render/", "net/neoforged/", "net/minecraftforge/",
            "dev/universalcraft/client27/", "dev/universalcraft/client28/", "dev/universalcraft/backend/", "dev/universalcraft/screens33/hooks/", "dev/universalcraft/b39/");

    private final Map<String, ClassInfo> origin, target;
    private final Map<String, ClassInfo> overlay = new HashMap<>();
    private final Map<String, ClassNode> own = new TreeMap<>();
    private final Map<String, String> lost = new TreeMap<>();

    /**
     * The game classes that the target's rules files move by hand ({@code class OLD NEW} lines without a version), and
     * the library methods they rename ({@code name OWNER.OLD(DESC) NEW}), as mods get them: the rename detection leaves
     * these alone, so without them our classes would keep names that do not exist there. The files are separated by the
     * platform's path separator. Null without a file.
     */
    private static Remapper moved(String rules) throws IOException {
        if (rules == null) return null;
        Map<String, String> classes = new HashMap<>();
        for (String file : rules.split(java.io.File.pathSeparator)) {
            for (String line : Files.readAllLines(Path.of(file))) {
                String[] p = line.trim().split("\\s+");
                if (p.length != 3) continue;
                if (p[0].equals("class") && p[1].matches("(net/minecraft|com/mojang)/.*")) classes.put(p[1], p[2]);
                if (p[0].equals("name") && p[1].startsWith("net/fabricmc/") && p[1].contains("(")) classes.put(p[1], p[2]);
            }
        }
        return new org.objectweb.asm.commons.SimpleRemapper(classes);
    }

    private Port(Map<String, ClassInfo> origin, Game target) {
        this.origin = origin;
        this.target = target.classes;
    }

    public static void main(String[] args) throws IOException {
        Path cache = Path.of(args[1]);
        Map<String, Game> games = new HashMap<>();
        Bridge.Games get = v -> {
            Game g = games.get(v);
            if (g == null) games.put(v, g = new Game(v, cache));
            return g;
        };
        Game from = get.get(args[2]), to = get.get(args[3]);
        Map<String, byte[]> files = Game.unzip(Files.readAllBytes(Path.of(args[4])));
        Bridge bridge = new Bridge(from, to, get);

        Map<String, ClassInfo> infos = new HashMap<>();
        List<byte[]> classes = new ArrayList<>();
        files.forEach((name, data) -> {
            if (!gameFacing(name)) return;
            ClassInfo c = ClassInfo.read(data);
            infos.put(c.name, c);
            classes.add(data);
        });
        Clashes clashes = new Clashes(infos, classes, new Universe(List.of(infos, from.classes)), new Universe(List.of(to.classes)), bridge);
        Map<String, ClassInfo> origin = new HashMap<>();
        for (String c : from.classes.keySet()) origin.put(bridge.map(c), null);
        Port port = new Port(origin, to);
        if (args.length > 6) port.overlay(Path.of(args[6]));
        Remapper moved = moved(System.getProperty("universalcraft.port.rules"));
        files.forEach((name, data) -> {
            if (!gameFacing(name)) return;
            ClassNode n = new ClassNode();
            byte[] bytes = bridge.apply(clashes.apply(data));
            if (moved != null) {
                ClassWriter w = new ClassWriter(0);
                new ClassReader(bytes).accept(new ClassRemapper(w, moved), 0);
                bytes = w.toByteArray();
            }
            new ClassReader(bytes).accept(n, 0);
            // The anonymous and local classes of a class the target replaces belong to the replaced code alone.
            String host = n.name.replaceFirst("\\$\\d+.*$", "");
            if (!port.overlay.containsKey(n.name) && (host.equals(n.name) || !port.overlay.containsKey(host))) port.own.put(n.name, n);
        });
        if (args.length > 6) {
            Set<String> handwritten = port.own.values().stream().filter(n -> Mixins.mixin(n) != null).map(n -> n.name)
                    .collect(java.util.stream.Collectors.toSet());
            while (port.prune()) { }
            droppedHooks(handwritten, port.lost, System.getProperty("universalcraft.port.dropped"), args[3]);
            // A mixin that does not apply stops the game, and cannot simply be left out: it has to be written anew.
            Report mixins = new Report();
            MixinVerifier check = new MixinVerifier(to, null, new MixinGames(from, to, bridge), false, mixins);
            port.own.values().stream().filter(n -> Mixins.mixin(n) != null).forEach(check::verify);
            if (!mixins.ok()) throw new IOException("Mixins that need a version of their own for " + args[3] + ":\n" + String.join("\n", mixins.blockers));
        }

        Map<String, byte[]> out = new LinkedHashMap<>();
        files.forEach((name, data) -> {
            if (name.equals("universalcraft/rules/index.txt")) {
                // These rules were written for the other target; see Rules.
                String index = new String(data, StandardCharsets.UTF_8).lines().map(l -> l + " ported\n").collect(java.util.stream.Collectors.joining());
                out.put(name, index.getBytes(StandardCharsets.UTF_8));
            } else if (!gameFacing(name)) out.put(name, data);
        });
        port.own.values().forEach(n -> {
            ClassWriter w = new ClassWriter(0);
            n.accept(w);
            out.put(n.name + ".class", w.toByteArray());
        });
        StringBuilder report = new StringBuilder();
        port.lost.forEach((what, why) -> report.append(what).append("  needs  ").append(why).append('\n'));
        out.put("universalcraft/not-ported.txt", report.toString().getBytes(StandardCharsets.UTF_8));
        Files.write(Path.of(args[5]), Converter.zip(out));
        System.out.println("ported " + port.own.size() + " classes from " + args[2] + " to " + args[3] + "; left out " + port.lost.size() + ":\n" + report);
    }

    /**
     * A method left out of a mixin is a hook that silently does nothing, so it fails the build. A class of the same name
     * among the target's own sources replaces the whole mixin and never gets here; anything else has to be listed in the
     * exceptions file, one {@code CLASS[.METHOD(DESC)] reason} a line ({@code #} comments). A line that matches nothing
     * fails too, so the list stays true.
     *
     * @param mixins the names of our mixin classes, {@code lost} the classes and methods the target lacks
     */
    static void droppedHooks(Set<String> mixins, Map<String, String> lost, String exceptions, String target) throws IOException {
        Map<String, String> listed = new LinkedHashMap<>();
        if (exceptions != null && Files.exists(Path.of(exceptions))) {
            for (String line : Files.readAllLines(Path.of(exceptions))) {
                String[] p = line.strip().split("\\s+", 2);
                if (p[0].isEmpty() || p[0].startsWith("#")) continue;
                if (p.length < 2) throw new IOException(exceptions + ": " + p[0] + " is listed without its reason");
                listed.put(p[0], p[1]);
            }
        }
        List<String> problems = new ArrayList<>();
        Set<String> used = new HashSet<>();
        lost.forEach((what, why) -> {
            int dot = what.indexOf('.');
            if (!mixins.contains(dot < 0 ? what : what.substring(0, dot))) return;
            if (listed.containsKey(what)) used.add(what);
            else {
                // That may be ours and lost itself: the reason is at the end of the chain.
                StringBuilder chain = new StringBuilder(why);
                Set<String> seen = new HashSet<>();
                for (String next = why; next != null && seen.add(next); ) {
                    String cause = lost.get(next);
                    if (cause == null) cause = lost.get(next.replaceFirst("\\..*", ""));
                    if (cause != null) chain.append("  needs  ").append(cause);
                    next = cause;
                }
                problems.add(what + "  needs  " + chain);
            }
        });
        for (String key : listed.keySet()) if (!used.contains(key)) problems.add(key + " is listed as dropped, but is not");
        if (!problems.isEmpty()) {
            throw new IOException("Mixin code that " + target + " would lose (write a copy among its own sources, or list it in "
                    + "port-dropped.txt with the reason):\n" + String.join("\n", problems));
        }
    }

    private void overlay(Path folder) throws IOException {
        try (var files = Files.walk(folder)) {
            for (Path p : files.filter(f -> f.toString().endsWith(".class")).toList()) {
                ClassInfo c = ClassInfo.read(Files.readAllBytes(p));
                overlay.put(c.name, c);
            }
        }
    }

    /** Whether the port is responsible for this class: ours, or the game's. Libraries are taken on trust. */
    private boolean known(String c) {
        return gameFacing(c + ".class") || c.startsWith("net/minecraft/") || origin.containsKey(c) || target.containsKey(c);
    }

    private static boolean gameFacing(String name) {
        return name.endsWith(".class") && GAME_FACING.stream().anyMatch(name::startsWith);
    }

    /** Removes what does not link; returns whether anything was removed. */
    private boolean prune() {
        Map<String, ClassInfo> mine = new HashMap<>(overlay);
        own.values().forEach(n -> {
            ClassWriter w = new ClassWriter(0);
            n.accept(w);
            mine.put(n.name, ClassInfo.read(w.toByteArray()));
        });
        Universe now = new Universe(List.of(mine, target)) {
            @Override
            ClassInfo get(String name) {
                // The classpath holds the unported originals of these.
                return gameFacing(name + ".class") ? mine.get(name) : super.get(name);
            }
        };
        int before = lost.size();
        for (ClassNode n : List.copyOf(own.values())) {
            String why = shape(n, now);
            for (MethodNode m : List.copyOf(n.methods)) {
                String problem = problem(m, now);
                if (problem == null) continue;
                // Without its initialiser or a constructor nothing about the class can be trusted.
                if (m.name.startsWith("<") || (m.access & Opcodes.ACC_SYNTHETIC) != 0 && !m.name.startsWith("lambda$")) why = problem;
                else {
                    n.methods.remove(m);
                    lost.put(n.name + "." + m.name + m.desc, problem);
                }
            }
            if (why != null) {
                own.remove(n.name);
                lost.put(n.name, why);
            }
        }
        return lost.size() > before;
    }

    private String shape(ClassNode n, Universe now) {
        List<String> above = new ArrayList<>(n.interfaces);
        above.add(n.superName);
        for (String s : above) {
            ClassInfo c = now.get(s);
            if (c == null && !known(s)) continue;
            if (c == null) return s;
            if (c.isInterface() == s.equals(n.superName) || (c.access & Opcodes.ACC_FINAL) != 0
                    || !c.permitted.isEmpty() && !c.permitted.contains(n.name)) return s + " in its old form";
        }
        for (FieldNode f : n.fields) {
            String missing = types(now, f.desc);
            if (missing != null) return missing;
        }
        if ((n.access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_INTERFACE)) == 0) {
            for (String a : now.ancestors(n.name)) {
                ClassInfo c = now.get(a);
                if (c == null) continue;
                for (var e : c.methods.entrySet()) {
                    if ((e.getValue() & Opcodes.ACC_ABSTRACT) == 0) continue;
                    Universe.Found f = now.method(n.name, e.getKey());
                    if (f.complete() && (f.member() == null || f.member().is(Opcodes.ACC_ABSTRACT))) return "an implementation of " + a + "." + e.getKey();
                }
            }
        }
        return null;
    }

    private String problem(MethodNode m, Universe now) {
        String[] missing = {types(now, m.desc)};
        if (missing[0] != null) return missing[0];
        // Given the method's shape, so that copying parameter annotations works.
        MethodNode scratch = new MethodNode(Opcodes.ASM9, m.access, m.name, m.desc, m.signature, null);
        m.accept(new org.objectweb.asm.commons.MethodRemapper(scratch, collector(now, missing)));
        if (missing[0] != null) return missing[0];
        for (AbstractInsnNode insn : m.instructions) {
            String problem = null;
            if (insn instanceof MethodInsnNode i) {
                problem = member(now, i.owner, i.name + i.desc, true, i.getOpcode() == Opcodes.INVOKESTATIC, i.itf);
            } else if (insn instanceof FieldInsnNode i) {
                problem = member(now, i.owner, i.name + ":" + i.desc, false, i.getOpcode() == Opcodes.GETSTATIC || i.getOpcode() == Opcodes.PUTSTATIC, false);
            } else if (insn instanceof InvokeDynamicInsnNode i) {
                for (Object arg : i.bsmArgs) {
                    if (!(arg instanceof Handle h) || problem != null) continue;
                    boolean method = h.getTag() > Opcodes.H_PUTSTATIC;
                    problem = member(now, h.getOwner(), h.getName() + (method ? "" : ":") + h.getDesc(), method,
                            h.getTag() == Opcodes.H_INVOKESTATIC || h.getTag() == Opcodes.H_GETSTATIC, h.isInterface());
                }
            }
            if (problem != null) return problem;
        }
        return null;
    }

    private String member(Universe now, String owner, String key, boolean method, boolean isStatic, boolean itf) {
        if (owner.startsWith("[")) return null;
        ClassInfo c = now.get(owner);
        if (c == null) return known(owner) ? owner : null;
        if (!known(owner)) return null;
        if (method && c.isInterface() != itf) return owner + " in its old form";
        Universe.Found f = method ? now.method(owner, key) : now.field(owner, key);
        if (f.member() == null) return f.complete() ? owner + "." + key : null;
        // A shim's access was granted by nobody, so only what is visible to everyone, or inherited, counts.
        boolean foreign = !gameFacing(f.member().owner().name + ".class");
        if (foreign && !f.member().is(Opcodes.ACC_PUBLIC | Opcodes.ACC_PROTECTED)) return owner + "." + key + " to be visible";
        return f.member().is(Opcodes.ACC_STATIC) == isStatic ? null : owner + "." + key + " in its old form";
    }

    private String types(Universe now, String desc) {
        String[] missing = {null};
        Remapper r = collector(now, missing);
        if (desc.startsWith("(")) r.mapMethodDesc(desc);
        else r.mapDesc(desc);
        return missing[0];
    }

    private Remapper collector(Universe now, String[] missing) {
        return new Remapper() {
            @Override
            public String map(String name) {
                if (known(name) && now.get(name) == null) missing[0] = name;
                return name;
            }
        };
    }
}
