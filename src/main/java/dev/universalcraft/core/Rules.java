package dev.universalcraft.core;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.SimpleRemapper;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.regex.Matcher;

/**
 * Hand-written translations from what old mods expect to what the target game has. A rule only fires when the
 * old member is missing in the target, cannot be reached from the calling class, or changed between static and
 * instance, so rules need no version ranges.
 *
 * <p>Rule files are {@code /universalcraft/rules/<name>.rules}, listed in {@code index.txt}. All names are
 * intermediary; for a target that runs under Mojang's names they are translated on loading, and a rule may then also
 * be written with Mojang's names (those the target uses, where a class was renamed). A file marked {@code ported} in
 * the index was written for another target: its rules whose shim did not survive the port are left out, so what they
 * covered is reported as a blocker. {@code Shim} means a class in {@code dev/universalcraft/shim/}; its methods are static and must not
 * be overloaded. One rule per line, '#' starts a comment:
 * <pre>
 * class OLD NEW
 *     Every use of class OLD becomes NEW (a game class or a full shim class name). Class rules run first, so member
 *     rules must spell descriptors with the NEW names. A shim class standing in for a removed game class has to
 *     declare its members under their intermediary names.
 * name OWNER.name(desc)ret NEWNAME        name OWNER.field:desc NEWNAME
 *     The member only changed its name. Covers every use, including overrides and lambdas. Class names in it are
 *     those after the class rules.
 * call OWNER.name(desc)ret Shim.method
 *     Calls become a static call. For instance methods the receiver is the first parameter.
 * new OWNER(desc) Shim.method
 *     {@code new OWNER(...)} becomes a static factory call. Does not cover {@code super(...)}; use adapt for that.
 * get OWNER.field:desc Shim.method        put OWNER.field:desc Shim.method
 *     Field reads and writes become static calls (receiver first, unless the field was static).
 * field OWNER.old:desc NEWOWNER.new:newdesc get=Shim.method put=Shim.method
 *     The field was renamed, moved (static fields only) or changed type. get= turns the new value into the old one,
 *     put= the old value into the new one; both are optional, and without put= writes are left alone if the type changed.
 * adapt OWNER.name(desc)ret NEWNAME(newdesc)newret up=A,B down=C,D ret=E back=F
 *     The method lives on with other parameters. Covers calls, super calls, constructors, overrides and lambdas.
 *     up:   one entry per NEW parameter, computed from the OLD arguments. Without up= only overrides and lambdas are
 *           covered; add a call rule for the callers, super calls included.
 *     down: one entry per OLD parameter, computed from the NEW arguments; needed only if mods override the method
 *           or implement it with a lambda.
 *     An entry is one of
 *       $0, $1...               the argument itself; $this is the receiver
 *       null, 0, 1, -1...       a constant, for a parameter of a reference or int/boolean type
 *       Shim.method($1;$this)   a static method given these arguments (constants work too; no spaces)
 *       Shim.method             the same given all the arguments, receiver first if it has one parameter more
 *     Constructors and lambdas have no receiver to give.
 *     ret:  Shim.method turning the NEW result into the OLD one, for callers. back: the reverse, for overrides.
 *     The method is given the result, and also all the arguments of the side it runs on, receiver first, if it has the
 *     parameters for them. If there is no result to convert because that side returns void, ret= and back= are entries
 *     like those of up= instead. They are needed when the return type changed, except to void or between classes (a
 *     cast is inserted then).
 *     before: Shim.method, an entry like those of down= whose result is dropped, run by an override's forwarding
 *           method before it calls the old method; with back= it hands the new arguments to calls the old method makes
 *           (up= shims can look them up again). Needs down=.
 *     NEWNAME may be a hook: a method starting with universalcraft$ that a mixin of this mod adds to the game and
 *     calls where the old game called the old method. Give no up= then.
 * implement OLD Shim
 *     A class or interface of the mod that lists the game interface OLD among its interfaces lists the full shim
 *     interface name Shim instead. Shim extends OLD and gives OLD's new abstract methods defaults that call the old
 *     ones, which it declares. Only uses of OLD as a supertype change. Usually written with a version prefix.
 * extend OLD Shim
 *     The same for a game class: a class of the mod whose superclass is OLD extends the full shim class name Shim
 *     instead, and its super calls (the super constructor call included) go to Shim. Shim extends OLD, implements its
 *     new abstract methods in terms of the old ones and declares those.
 * extend OLD Shim if=ARG
 *     The same, but only for a class whose signature gives OLD the class ARG among its type arguments (for example
 *     MobRenderer with the game's slime model, whose state type the shim then knows). Others keep OLD.
 * instanceof OLD Shim.method
 *     Where a class rule turned OLD into a shim, {@code instanceof} checks become Shim.method(Object), so that the
 *     game's own objects that OLD used to cover pass too. In methods that also cast to the shim, Shim.methodWithCast
 *     is called instead; without such a method the verifier reports the check.
 * &lt;VERSION class OLD NEW
 *     A class rule for mods made for a game older than VERSION, which holds even though the target has a class OLD
 *     (one that changed beyond use, such as an interface that became a record).
 * &lt;VERSION:forge RULE
 *     Any of the version-prefixed rules, holding only for Forge mods: for a class of the game that Forge mods used one
 *     way and Fabric or NeoForge mods' mixins name as the game had it. A class rule so prefixed also holds for other
 *     mods' own classes, but not for their mixins, nor for the targets their mixins name.
 * &lt;VERSION:neoforge RULE
 *     Any of the version-prefixed rules, holding only for mods read as NeoForge mods. A version alone cannot tell
 *     them from Forge 1.20.1 mods, whose classes look alike, so NeoForge's own rules are written this way.
 * called OWNER.name(desc)ret
 *     A mod's overrides of this method, which the target lacks, are still called: the call rule's shim for it calls
 *     them (tinkers9). The verifier then does not report them as overrides no longer called.
 * &lt;VERSION RULE
 *     A call, get, put, field or adapt rule that holds only for mods made for a game older than VERSION. It replaces the
 *     rule for the same member without a prefix, and it is applied even if the member still exists, for one that changed
 *     its meaning but not its name. After a call rule, back=Shim.method converts what the mod's own overrides return.
 * hook FROM WHAT TO NOW
 *     A mixin hooked the instruction WHAT ("owner.name(desc)ret", "owner.name:desc" or a constant "J:5", "F:1.5"...) in
 *     the game method FROM ("owner.name"), and the game now does that in NOW. FROM and TO are both "*" when the method
 *     is the same one and only the member used changed (a game helper replaced by the JDK's). Otherwise TO is
 *     "owner.method[,method]" and, if every hook of the mixin moved there, the mixin moves to that class.
 * A super call uses an adapt rule with up= if there is one, any other call prefers the call rule.
 * </pre>
 * Method references are covered wherever the equivalent call would be. Calls to a game class that turned into an
 * interface, or the other way round, are always corrected and need no rule. The receiver of a rule written for a class
 * may be any subclass. {@link #check} verifies every shim's signature against the game; run it with {@code Dev rules}.
 */
final class Rules {
    static final String SHIMS = "dev/universalcraft/shim/";
    private static final String DIR = "/universalcraft/rules/";

    private record Adapt(String owner, String oldDesc, String newName, String newDesc, List<String> up, List<String> down, String ret, String back, String before) { }

    private record Changed(String back) { }

    private record Moved(String owner, String name, String desc, String get, String put) { }

    /**
     * Where an instruction that mods hook went ("hook" rules): the hooked member or constant ("TYPE:value"), the method
     * it was in ("owner.name", or "*" for any) and where it is now.
     */
    record Hook(String from, String what, String owner, List<String> methods, String now) { }
    private final List<Hook> hooks = new ArrayList<>();

    /** The rule for hooks of {@code what} in {@code from} ("owner.name", or "*"), or null. */
    Hook hook(String from, java.util.function.Predicate<String> what) {
        // The last one: this target's own rules are read after those carried over from another.
        return hooks.reversed().stream().filter(h -> h.from.equals(from) && what.test(h.what)).findFirst().orElse(null);
    }

    private final Map<String, String> classes = new HashMap<>();
    /** Old classes whose class rule holds although the target has a class of that name (versioned class rules). */
    private final Set<String> forced = new HashSet<>();
    /**
     * Of those, the ones from "&lt;VERSION:forge class" rules while the mods are not Forge mods: the mod's own classes
     * get them, its mixins keep the game's classes, which they name as the game had them.
     */
    private final Set<String> ownOnly = new HashSet<>();
    /** From "instanceof" rules: an old class (before class rules) and the shim answering type checks for it. */
    private final Map<String, String> instances = new HashMap<>();
    private final Names names = new Names();
    /** Keyed by member ("name(desc)" or "name:desc"), then by the owner the rule was written for. */
    private final Map<String, Map<String, String>> calls = new HashMap<>();
    private final Map<String, Map<String, String>> gets = new HashMap<>();
    private final Map<String, Map<String, String>> puts = new HashMap<>();
    private final Map<String, Map<String, Adapt>> adapts = new HashMap<>();
    private final Map<String, Map<String, Moved>> moved = new HashMap<>();
    private final Map<String, Map<String, Changed>> changed = new HashMap<>();
    /** From "called" rules: old methods whose overrides the shim of their call rule still calls. */
    private final Map<String, Map<String, String>> called = new HashMap<>();
    /** The rules, those for old versions last, because they replace the others. */
    private final List<String[]> lines = new ArrayList<>();
    /** The game version of the mods being translated, null if unknown. */
    private String source;
    /** Keyed by "OWNER(desc)". */
    private final Map<String, String> factories = new HashMap<>();
    /** From "implement" rules: a game interface the mod's classes list, and the shim interface listed instead. */
    private final Map<String, String> supertypes = new HashMap<>();
    /** From "extend" rules: a game class the mod's classes extend, and the shim class they extend instead. */
    private final Map<String, String> superclasses = new HashMap<>();
    private final Universe shims = new Universe(List.of());
    /** Rules that fired for the mod being converted. */
    final Set<String> used = new HashSet<>();

    /** Rules read from text instead of the bundled files. */
    static Rules of(String... lines) {
        Rules r = new Rules();
        for (String line : lines) r.add(line.split("\\s+"));
        return r;
    }

    /** Whether the mods being translated are Forge mods (rules prefixed "&lt;VERSION:forge" hold only for them). */
    private boolean forge;
    /** Whether they are read as NeoForge mods (rules prefixed "&lt;VERSION:neoforge" hold only for them). */
    private boolean neoforge;

    void source(String version) {
        source(version, false);
    }

    void source(String version, boolean forgeMods) {
        source(version, forgeMods, false);
    }

    /** The class a class rule in force turns {@code old} into, or null. */
    String classRule(String old) {
        return classes.get(old);
    }

    void sourceNeoForge(String version) {
        source(version, false, true);
    }

    void preferProvidedClasses(Set<String> provided) {
        // Carried definitions have constructors and nested classes that go together.
        // Rendering data and input contexts, in contrast, use the compatibility types in the target's API.
        classes.keySet().removeIf(n -> n.startsWith("net/neoforged/") && !usesTargetClientType(n) && provided.contains(n));
        providedOverrides = true; // Rebuild even on the next selection of the same source.
    }

    static boolean usesTargetClientType(String name) {
        return name.startsWith("net/neoforged/neoforge/client/model/data/")
                || name.equals("net/neoforged/neoforge/client/ChunkRenderTypeSet")
                // NeoForge's quad tools write vertex data that 26.4 quads no longer have.
                || name.equals("net/neoforged/neoforge/client/model/pipeline/QuadBakingVertexConsumer")
                || name.equals("net/neoforged/neoforge/client/model/IQuadTransformer")
                || name.equals("net/neoforged/neoforge/client/model/QuadTransformers")
                || name.startsWith("net/neoforged/neoforge/client/settings/");
    }

    private boolean providedOverrides;

    private void source(String version, boolean forgeMods, boolean neoForgeMods) {
        if (!providedOverrides && java.util.Objects.equals(source, version) && forge == forgeMods && neoforge == neoForgeMods) return;
        providedOverrides = false;
        source = version;
        forge = forgeMods;
        neoforge = neoForgeMods;
        for (Map<?, ?> m : List.of(classes, calls, gets, puts, adapts, moved, factories, changed, supertypes, superclasses, instances)) m.clear();
        forced.clear();
        ownOnly.clear();
        hooks.clear();
        lines.forEach(this::parse);
    }

    /** Whether this member still exists but meant something else in the version the mod was made for. */
    private Changed changed(String key, String owner, Universe now) {
        return changed.containsKey(key) ? match(changed, key, owner, now) : null;
    }

    void add(String[] line) {
        if (line[0].startsWith("<")) {
            // Otherwise a mistake would show only once a mod of such a version is converted.
            Rules probe = new Rules();
            probe.source = "0";
            probe.forge = true;
            probe.neoforge = true;
            probe.parse(line);
        }
        parse(line);
        int at = lines.size();
        if (!line[0].startsWith("<")) while (at > 0 && lines.get(at - 1)[0].startsWith("<")) at--;
        lines.add(at, line);
    }

    static Rules load() throws IOException {
        return load(s -> s);
    }

    static Rules load(java.util.function.UnaryOperator<String> translate) throws IOException {
        Rules r = new Rules();
        List<String> index = new ArrayList<>(read("index.txt"));
        // Rules written for this jar's own target come last, so they win over ported ones.
        if (Rules.class.getResource(DIR + "native.txt") != null) index.addAll(read("native.txt"));
        for (String entry : index) {
            String name = entry.split(" ")[0];
            boolean ported = entry.endsWith(" ported");
            int n = 0;
            for (String line : read(name + ".rules")) {
                n++;
                String s = line.replaceAll("(^|\\s)#.*", "").strip();
                if (s.isEmpty()) continue;
                try {
                    r.add(translate.apply(s).split("\\s+"));
                } catch (NoShim e) {
                    if (!ported) throw new IOException(name + ".rules line " + n + ": " + e.getMessage());
                    // Without it a mod would link to a member that now means something else.
                    // Left out, an implement rule only leaves the mod's classes as they were, which the verifier reports.
                    if (s.startsWith("<") && !List.of("implement", "extend").contains(s.split("\\s+")[1])) throw new IOException(name + ".rules line " + n + " did not survive the port: " + e.getMessage());
                } catch (RuntimeException e) {
                    throw new IOException("Bad rule in " + name + ".rules line " + n + ": " + line, e);
                }
            }
        }
        return r;
    }

    private static List<String> read(String file) throws IOException {
        try (InputStream in = Rules.class.getResourceAsStream(DIR + file)) {
            if (in == null) throw new IOException("Missing rule file " + file);
            return new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8)).lines().toList();
        }
    }

    private static final class NoShim extends IllegalArgumentException {
        NoShim(String shim, int found) {
            super(found + " public static methods match " + shim);
        }
    }

    /** Whether a prefix "<VERSION" or "<VERSION:forge" holds for the mods being translated. */
    private boolean holds(String prefix) {
        String version = prefix.substring(1);
        if (version.endsWith(":forge")) {
            if (!forge) return false;
            version = version.substring(0, version.length() - ":forge".length());
        } else if (version.endsWith(":neoforge")) {
            if (!neoforge) return false;
            version = version.substring(0, version.length() - ":neoforge".length());
        }
        return source != null && Converter.compare(source, version) < 0;
    }
    void parse(String[] line) {
        String[] p = line;
        int verb = p[0].startsWith("<") ? 1 : 0;
        if (p.length == verb + 3 && (p[verb].equals("implement") || p[verb].equals("extend"))) {
            if (shims.get(p[verb + 2]) == null) throw new NoShim(p[verb + 2], 0);
            if (verb == 1 && !holds(p[0])) return;
            (p[verb].equals("implement") ? supertypes : superclasses).put(p[verb + 1], p[verb + 2]);
            return;
        }
        if (p.length == verb + 4 && p[verb].equals("extend") && p[verb + 3].startsWith("if=")) {
            // Kept under "OLD if=ARG"; see superclass().
            if (shims.get(p[verb + 2]) == null) throw new NoShim(p[verb + 2], 0);
            if (verb == 1 && !holds(p[0])) return;
            superclasses.put(p[verb + 1] + " " + p[verb + 3], p[verb + 2]);
            return;
        }
        if (p[0].startsWith("<")) {
            if (!forge && p[0].endsWith(":forge") && p.length == 4 && p[1].equals("class") && source != null
                    && Converter.compare(source, p[0].substring(1, p[0].length() - ":forge".length())) < 0) {
                classes.put(p[2], p[3]);
                forced.add(p[2]);
                ownOnly.add(p[2]);
                return;
            }
            if (!holds(p[0])) return;
            p = java.util.Arrays.copyOfRange(p, 1, p.length);
            if (p[0].equals("class")) {
                classes.put(p[1], p[2]);
                forced.add(p[1]);
                return;
            }
            if (p[0].equals("new") || p[0].equals("name")) throw new IllegalArgumentException("only for members");
            String back = null;
            if (p[0].equals("call") && p.length == 4 && p[3].startsWith("back=")) {
                back = checked(p[3].substring(5));
                p = java.util.Arrays.copyOf(p, 3);
            }
            int dot = p[1].indexOf('.');
            changed.computeIfAbsent(p[1].substring(dot + 1), k -> new HashMap<>()).put(p[1].substring(0, dot), new Changed(back));
        }
        if (p[0].equals("class")) {
            classes.put(p[1], p[2]);
            return;
        }
        if (p[0].equals("new")) {
            factories.put(p[1], checked(p[2]));
            return;
        }
        if (p[0].equals("hook")) {
            // hook FROM WHAT TO NOW: see Hook. TO is "owner.method[,method]", "*" for "the same method".
            if (p.length != 5) throw new IllegalArgumentException("hook FROM WHAT TO NOW");
            boolean same = p[3].equals("*");
            int at = p[3].indexOf('.');
            hooks.add(new Hook(p[1], p[2], same ? "*" : p[3].substring(0, at),
                    same ? List.of() : List.of(p[3].substring(at + 1).split(",")), p[4]));
            return;
        }
        if (p[0].equals("instanceof")) {
            instances.put(p[1], checked(p[2]));
            return;
        }
        int dot = p[1].indexOf('.');
        String owner = p[1].substring(0, dot), key = p[1].substring(dot + 1);
        switch (p[0]) {
            case "name" -> {
                if (p[2].indexOf('.') >= 0) throw new IllegalArgumentException("name takes a plain member name; use call for a shim");
                if (key.indexOf('(') < 0) names.field(owner, key, p[2]);
                else names.method(owner, key, p[2]);
            }
            case "call" -> calls.computeIfAbsent(key, k -> new HashMap<>()).put(owner, checked(p[2]));
            case "get" -> gets.computeIfAbsent(key, k -> new HashMap<>()).put(owner, checked(p[2]));
            case "put" -> puts.computeIfAbsent(key, k -> new HashMap<>()).put(owner, checked(p[2]));
            case "called" -> called.computeIfAbsent(key, k -> new HashMap<>()).put(owner, owner);
            case "field" -> {
                String get = null, put = null;
                for (int i = 3; i < p.length; i++) {
                    if (p[i].startsWith("get=")) get = checked(p[i].substring(4));
                    else if (p[i].startsWith("put=")) put = checked(p[i].substring(4));
                    else throw new IllegalArgumentException(p[i]);
                }
                int d = p[2].indexOf('.'), c = p[2].indexOf(':');
                moved.computeIfAbsent(key, k -> new HashMap<>())
                        .put(owner, new Moved(p[2].substring(0, d), p[2].substring(d + 1, c), p[2].substring(c + 1), get, put));
            }
            case "adapt" -> {
                List<String> up = null, down = null;
                String ret = null, back = null, before = null;
                for (int i = 3; i < p.length; i++) {
                    String list = p[i].substring(p[i].indexOf('=') + 1);
                    List<String> parts = list.isEmpty() ? List.of() : List.of(list.split(","));
                    if (p[i].startsWith("before=")) before = checked(shimOf(list)) == null ? null : list;
                    else if (p[i].startsWith("up=")) up = parts;
                    else if (p[i].startsWith("down=")) down = parts;
                    else if (p[i].startsWith("ret=")) ret = list;
                    else if (p[i].startsWith("back=")) back = list;
                    else throw new IllegalArgumentException(p[i]);
                }
                int paren = p[2].indexOf('(');
                String newDesc = p[2].substring(paren);
                String oldDesc = key.substring(key.indexOf('('));
                if (before != null && down == null) throw new IllegalArgumentException("before= needs down=");
                if (up == null && down == null || up != null && up.size() != Type.getArgumentCount(newDesc)
                        || down != null && down.size() != Type.getArgumentCount(oldDesc)) {
                    throw new IllegalArgumentException("wrong number of up/down entries");
                }
                Type was = Type.getReturnType(oldDesc), is = Type.getReturnType(newDesc);
                if (ret != null && (is != Type.VOID_TYPE || isShim(ret))) checked(shimOf(ret));
                if (back != null && (was != Type.VOID_TYPE || isShim(back))) checked(shimOf(back));
                boolean classes = was.getSort() >= Type.ARRAY && is.getSort() >= Type.ARRAY;
                if (!was.equals(is) && !classes && (up != null && was != Type.VOID_TYPE && ret == null
                        || down != null && is != Type.VOID_TYPE && back == null)) {
                    throw new IllegalArgumentException("the return type changed; ret= or back= is needed");
                }
                if (up != null) for (String s : up) if (isShim(s)) checked(shimOf(s));
                if (down != null) for (String s : down) if (isShim(s)) checked(shimOf(s));
                adapts.computeIfAbsent(key, k -> new HashMap<>())
                        .put(owner, new Adapt(owner, oldDesc, p[2].substring(0, paren), newDesc, up, down, ret, back, before));
            }
            default -> throw new IllegalArgumentException(p[0]);
        }
    }

    private static boolean isShim(String entry) {
        return entry.indexOf('.') > 0;
    }

    private static String shimOf(String entry) {
        return entry.contains("(") ? entry.substring(0, entry.indexOf('(')) : entry;
    }

    /** What a shim entry passes on, as entries of their own. */
    private List<String> passed(String entry, int args) {
        List<String> out = new ArrayList<>();
        int paren = entry.indexOf('(');
        if (paren >= 0) {
            for (String p : entry.substring(paren + 1, entry.length() - 1).split(";")) if (!p.isEmpty()) out.add(p);
            return out;
        }
        if (shimArity(entry) > args) out.add("$this");
        for (int k = 0; k < args; k++) out.add("$" + k);
        return out;
    }

    private boolean needsSelf(String entry, int args) {
        return entry.equals("$this") || isShim(entry) && passed(entry, args).contains("$this");
    }

    private String checked(String shim) {
        shimDesc(shim);
        return shim;
    }

    private String shimDesc(String shim) {
        int dot = shim.indexOf('.');
        ClassInfo c = shims.get(SHIMS + shim.substring(0, dot));
        if (c == null) throw new NoShim(shim, 0);
        String prefix = shim.substring(dot + 1) + "(";
        List<String> found = c.methods.entrySet().stream()
                .filter(e -> e.getKey().startsWith(prefix) && (e.getValue() & Opcodes.ACC_STATIC) != 0
                        && (e.getValue() & Opcodes.ACC_PUBLIC) != 0)
                .map(e -> e.getKey().substring(prefix.length() - 1)).toList();
        if (found.size() != 1) throw new NoShim(shim, found.size());
        return found.get(0);
    }

    MethodInsnNode shimCall(String shim) {
        int dot = shim.indexOf('.');
        return new MethodInsnNode(Opcodes.INVOKESTATIC, SHIMS + shim.substring(0, dot), shim.substring(dot + 1), shimDesc(shim), false);
    }

    /**
     * The shim an extend rule puts in place of superclass OLD: the one of a plain rule, else that of a rule
     * "extend OLD Shim if=ARG" whose class ARG is among the type arguments the class gives OLD in its signature.
     */
    String superclass(String old, String signature) {
        if (old == null) return null;
        String to = superclasses.get(old);
        if (to != null || signature == null) return to;
        int at = signature.indexOf("L" + old + "<");
        if (at < 0) return null;
        int depth = 0, end = at + old.length() + 1;
        do {
            char c = signature.charAt(end++);
            if (c == '<') depth++;
            else if (c == '>') depth--;
        } while (depth > 0 && end < signature.length());
        String args = signature.substring(at + old.length() + 1, end);
        for (Map.Entry<String, String> e : superclasses.entrySet()) {
            String key = e.getKey();
            if (!key.startsWith(old + " if=")) continue;
            String arg = key.substring(old.length() + 4);
            if (args.contains("L" + arg + "<") || args.contains("L" + arg + ";")) return e.getValue();
        }
        return null;
    }

    /** Class renames; run on the whole mod before {@link #members}, so its classes and the game agree on names. */
    byte[] classes(byte[] bytes, Map<String, ClassInfo> target) {
        Map<String, String> active = new HashMap<>();
        classes.forEach((old, now) -> {
            if (!target.containsKey(old) || forced.contains(old)) active.put(old, now);
        });
        boolean mixin = isMixin(bytes);
        if (mixin) active.keySet().removeAll(ownOnly);
        // A mixin's superclass says what its target extends: with a shim there, Mixin no longer finds it in the target.
        ClassWriter w = new ClassWriter(0);
        Set<String> hits = new HashSet<>();
        org.objectweb.asm.ClassVisitor out = supertypes.isEmpty() && superclasses.isEmpty() ? w : new org.objectweb.asm.ClassVisitor(Opcodes.ASM9, w) {
            /** The game class an extend rule took away as superclass, and the shim put in its place. */
            private String old, shim;
            /** Game interfaces an implement rule replaced on this class, mapped to their shim interface. */
            private Map<String, String> implReplaced;

            @Override
            public void visit(int version, int access, String name, String signature, String superName, String[] interfaces) {
                String[] listed = interfaces == null ? null : interfaces.clone();
                if (listed != null) for (int i = 0; i < listed.length; i++) {
                    String to = supertypes.get(listed[i]);
                    if (to != null && !to.equals(name)) {
                        hits.add("implement " + listed[i]);
                        if (implReplaced == null) implReplaced = new HashMap<>();
                        implReplaced.put(listed[i], to);
                        listed[i] = to;
                    }
                }
                String to = mixin ? null : superclass(superName, signature);
                if (to != null && !to.equals(name)) {
                    hits.add("extend " + superName);
                    old = superName;
                    shim = to;
                    if (signature != null) signature = signature.replace("L" + old + "<", "L" + to + "<").replace("L" + old + ";", "L" + to + ";");
                    superName = to;
                }
                super.visit(version, access, name, signature, superName, listed);
            }

            /** A lambda standing for an interface an implement rule names has to make the shim's interface instead. */
            private org.objectweb.asm.MethodVisitor lambdas(org.objectweb.asm.MethodVisitor mv) {
                return new org.objectweb.asm.MethodVisitor(Opcodes.ASM9, mv) {
                    @Override
                    public void visitInvokeDynamicInsn(String name, String desc, org.objectweb.asm.Handle bootstrap, Object... args) {
                        Type made = Type.getReturnType(desc);
                        String to = made.getSort() == Type.OBJECT ? supertypes.get(made.getInternalName()) : null;
                        if (to != null && bootstrap.getOwner().equals("java/lang/invoke/LambdaMetafactory")) {
                            hits.add("implement " + made.getInternalName());
                            desc = Type.getMethodDescriptor(Type.getObjectType(to), Type.getArgumentTypes(desc));
                        }
                        super.visitInvokeDynamicInsn(name, desc, bootstrap, args);
                    }
                };
            }

            @Override
            public org.objectweb.asm.MethodVisitor visitMethod(int access, String name, String desc, String signature, String[] exceptions) {
                org.objectweb.asm.MethodVisitor mv = super.visitMethod(access, name, desc, signature, exceptions);
                if (!mixin && !supertypes.isEmpty()) mv = lambdas(mv);
                if (old == null && implReplaced == null) return mv;
                // Super calls (the super constructor call and interface default super calls included) go to the shim;
                // constructing a new OLD does not.
                return new org.objectweb.asm.MethodVisitor(Opcodes.ASM9, mv) {
                    private int fresh;

                    @Override
                    public void visitTypeInsn(int opcode, String type) {
                        if (old != null && opcode == Opcodes.NEW && type.equals(old)) fresh++;
                        super.visitTypeInsn(opcode, type);
                    }

                    @Override
                    public void visitMethodInsn(int opcode, String owner, String mname, String mdesc, boolean itf) {
                        if (opcode == Opcodes.INVOKESPECIAL) {
                            if (old != null && owner.equals(old)) {
                                if (mname.equals("<init>") && fresh > 0) fresh--;
                                else owner = shim;
                            } else if (itf && implReplaced != null) {
                                String to = implReplaced.get(owner);
                                if (to != null) owner = to;
                            }
                        }
                        super.visitMethodInsn(opcode, owner, mname, mdesc, itf);
                    }
                };
            }
        };
        ClassRemapper remap = new ClassRemapper(out, new SimpleRemapper(active) {
            @Override
            public String map(String key) {
                String v = super.map(key);
                if (v != null && active.containsKey(key)) hits.add("class " + key);
                return v;
            }

            /** A mixin names game classes in text too: its targets, and the members its injectors point at. */
            @Override
            public Object mapValue(Object value) {
                if (!mixin || !(value instanceof String s)) return super.mapValue(value);
                String out = named(s, active);
                if (!out.equals(s)) hits.add("class in " + s);
                return out;
            }
        });
        // A game class that a class rule replaced is no longer nested where the mod saw it (GlStateManager$SourceFactor
        // became the top-level SourceFactor): the mod's InnerClasses entry for it would only keep naming the old outer
        // class. Such entries describe other classes, which the JVM does not check, so they are left out.
        new ClassReader(bytes).accept(new org.objectweb.asm.ClassVisitor(Opcodes.ASM9, remap) {
            @Override
            public void visitInnerClass(String name, String outerName, String innerName, int access) {
                if (active.containsKey(name)) {
                    hits.add("class " + name);
                    return;
                }
                super.visitInnerClass(name, outerName, innerName, access);
            }
        }, 0);
        used.addAll(hits);
        return hits.isEmpty() ? bytes : w.toByteArray();
    }

    /** Text with the classes of {@code renames} under their new names: a whole class name, or each {@code Lname;} in it. */
    private static String named(String text, Map<String, String> renames) {
        String whole = renames.get(text.replace('.', '/'));
        if (whole != null) return text.indexOf('.') < 0 ? whole : whole.replace('/', '.');
        if (text.indexOf(';') < 0) return text;
        Matcher type = Pattern.compile("L([\\w/$]+)([;<])").matcher(text);
        StringBuilder out = new StringBuilder();
        while (type.find()) {
            String to = renames.get(type.group(1));
            type.appendReplacement(out, Matcher.quoteReplacement(to == null ? type.group() : "L" + to + type.group(2)));
        }
        return type.appendTail(out).toString();
    }

    /** Whether a class is a mixin (annotated with Mixin, which is kept in the class file only). */
    private static boolean isMixin(byte[] bytes) {
        boolean[] found = {false};
        new ClassReader(bytes).accept(new org.objectweb.asm.ClassVisitor(Opcodes.ASM9) {
            @Override
            public org.objectweb.asm.AnnotationVisitor visitAnnotation(String desc, boolean visible) {
                if (desc.equals("Lorg/spongepowered/asm/mixin/Mixin;")) found[0] = true;
                return null;
            }
        }, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        return found[0];
    }

    /** The original game under the class names a mod has after {@link #classes}, so that members can still be compared. */
    Map<String, ClassInfo> renamed(Map<String, ClassInfo> game, Map<String, ClassInfo> target) {
        Map<String, String> active = new HashMap<>();
        classes.forEach((old, now) -> {
            // A class that became a library class (such as DataFixerUpper's MapCodec) is not renamed here: libraries
            // are not part of these class sets, and the old class under the library's name would look like a game class
            // the target lost.
            if (now.startsWith("com/mojang/") && !target.containsKey(now)) return;
            if (!target.containsKey(old) || forced.contains(old)) active.put(old, now);
        });
        if (active.isEmpty()) return game;
        Map<String, ClassInfo> out = new HashMap<>();
        SimpleRemapper remapper = new SimpleRemapper(active);
        for (ClassInfo c : game.values()) {
            ClassInfo m = Game.remap(c, remapper);
            // A class merged into its own parent would otherwise become its own superclass.
            if (m.name.equals(m.superName)) {
                ClassInfo plain = new ClassInfo(m.name, m.access, null, m.interfaces);
                plain.methods.putAll(m.methods);
                plain.fields.putAll(m.fields);
                m = plain;
            }
            // Two old classes may have become one; the one with a real superclass keeps its place.
            ClassInfo twin = out.get(m.name);
            if (twin == null || twin.superName == null && m.superName != null) {
                out.put(m.name, m);
                if (twin == null) continue;
                ClassInfo t = twin;
                twin = m;
                m = t;
            }
            m.methods.forEach(twin.methods::putIfAbsent);
            m.fields.forEach(twin.fields::putIfAbsent);
        }
        return out;
    }

    /** {@code first}, followed by the class renames of {@link #classes}. */
    org.objectweb.asm.commons.Remapper after(org.objectweb.asm.commons.Remapper first, Map<String, ClassInfo> target) {
        // Mixin targets keep the game's classes where a rename is only for the mod's own classes (ownOnly).
        if (classes.keySet().stream().allMatch(k -> target.containsKey(k) && (!forced.contains(k) || ownOnly.contains(k)))) return first;
        return new org.objectweb.asm.commons.Remapper() {
            @Override
            public String map(String name) {
                String n = first.map(name);
                if (n == null) n = name;
                return target.containsKey(n) && (!forced.contains(n) || ownOnly.contains(n)) ? n : classes.getOrDefault(n, n);
            }

            @Override
            public String mapMethodName(String owner, String name, String desc) {
                return first.mapMethodName(owner, name, desc);
            }

            @Override
            public String mapFieldName(String owner, String name, String desc) {
                return first.mapFieldName(owner, name, desc);
            }

            @Override
            public String mapInvokeDynamicMethodName(String name, String desc) {
                return first.mapInvokeDynamicMethodName(name, desc);
            }
        };
    }

    /** @param now what the mod links against on the target version */
    byte[] members(byte[] bytes, Universe now) {
        bytes = names(bytes, now);
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        int before = used.size();
        boolean changed = false;
        // Wrappers for method references are appended while this runs and need translating too.
        for (int k = 0; k < node.methods.size(); k++) changed |= body(node, node.methods.get(k), now);
        changed |= ModernConstructorFactories.adapt(node);
        for (MethodNode m : node.methods) changed |= instances(m);
        for (MethodNode m : node.methods) changed |= detached(node, m, now);
        changed |= Records.translate(node, now, stubbed);
        for (MethodNode m : List.copyOf(node.methods)) changed |= override(node, m, now) | reinterpret(node, m, now);
        if (!changed && used.size() == before) return bytes;
        // Only straight-line code is inserted, so existing stack frames stay valid.
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(w);
        return w.toByteArray();
    }

    /** Game classes that were subclasses of another and are not any more: the old class, and the one it left. */
    private static final Map<String, String> DETACHED = Map.of(
            "net/minecraft/world/entity/vehicle/boat/ChestBoat", "net/minecraft/world/entity/vehicle/boat/Boat");
    /** Methods that could not be kept, for the report. */
    final List<String> stubbed = new ArrayList<>();

    /**
     * A method that treats an object as the class its class no longer extends does not pass the JVM's checks, which
     * would stop the whole class. It is replaced by one that says so when it is called.
     */
    private boolean detached(ClassNode node, MethodNode m, Universe now) {
        for (var e : DETACHED.entrySet()) {
            boolean made = false, expected = false;
            for (AbstractInsnNode i : m.instructions) {
                if (i instanceof TypeInsnNode t && t.getOpcode() == Opcodes.NEW) made |= now.ancestors(t.desc).contains(e.getKey());
                if (i instanceof FrameNode f) expected |= f.stack != null && f.stack.contains(e.getValue()) || f.local != null && f.local.contains(e.getValue());
            }
            if (!made || !expected) continue;
            String why = node.name + "." + m.name + " does not work on this version, since " + e.getKey() + " is no longer a " + e.getValue();
            stubbed.add(why);
            m.instructions.clear();
            m.tryCatchBlocks.clear();
            m.localVariables = null;
            m.instructions.add(new TypeInsnNode(Opcodes.NEW, "java/lang/UnsupportedOperationException"));
            m.instructions.add(new InsnNode(Opcodes.DUP));
            m.instructions.add(new LdcInsnNode(why));
            m.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, "java/lang/UnsupportedOperationException", "<init>", "(Ljava/lang/String;)V", false));
            m.instructions.add(new InsnNode(Opcodes.ATHROW));
            return true;
        }
        return false;
    }

    /**
     * instanceof rules: a type check that the game's own objects no longer pass, because the class became a shim, is
     * answered by the shim instead. Where the method also casts to the class, the check goes to the shim's method
     * + "WithCast", which a shim has only if what it accepts survives that cast; otherwise the verifier reports it.
     */
    private boolean instances(MethodNode m) {
        if (instances.isEmpty()) return false;
        boolean changed = false;
        for (AbstractInsnNode i : m.instructions.toArray()) {
            if (i.getOpcode() != Opcodes.INSTANCEOF) continue;
            String type = ((TypeInsnNode) i).desc, shim = null;
            for (var e : instances.entrySet()) if (classes.getOrDefault(e.getKey(), e.getKey()).equals(type)) shim = e.getValue();
            if (shim == null) continue;
            boolean cast = false;
            for (AbstractInsnNode j : m.instructions) cast |= j.getOpcode() == Opcodes.CHECKCAST && ((TypeInsnNode) j).desc.equals(type);
            int dot = shim.indexOf('.');
            String name = shim.substring(dot + 1) + (cast ? "WithCast" : "");
            ClassInfo c = shims.get(SHIMS + shim.substring(0, dot));
            boolean present = c != null && c.methods.containsKey(name + "(Ljava/lang/Object;)Z");
            m.instructions.set(i, present ? shimCall(shim.substring(0, dot) + "." + name)
                    : new MethodInsnNode(Opcodes.INVOKESTATIC, SHIMS + shim.substring(0, dot), name, "(Ljava/lang/Object;)Z", false));
            used.add("instanceof " + type);
            changed = true;
        }
        return changed;
    }

    private byte[] names(byte[] bytes, Universe now) {
        if (names.methods.isEmpty() && names.fields.isEmpty()) return bytes;
        org.objectweb.asm.commons.Remapper all = names.remapper(now::get);
        Set<String> hits = new HashSet<>();
        ClassWriter w = new ClassWriter(0);
        new ClassReader(bytes).accept(new ClassRemapper(w, new org.objectweb.asm.commons.Remapper() {
            @Override
            public String mapMethodName(String owner, String name, String desc) {
                String to = all.mapMethodName(owner, name, desc);
                // Something above still has the old name: the rule is not for this target.
                if (to.equals(name) || isLibraryMember(now.method(owner, name + desc))) return name;
                hits.add("name " + name + desc);
                return to;
            }

            @Override
            public String mapFieldName(String owner, String name, String desc) {
                String to = all.mapFieldName(owner, name, desc);
                if (to.equals(name) || now.field(owner, name + ":" + desc).member() != null) return name;
                hits.add("name " + name + ":" + desc);
                return to;
            }

            @Override
            public String mapInvokeDynamicMethodName(String name, String desc) {
                Type itf = Type.getReturnType(desc);
                if (itf.getSort() != Type.OBJECT) return name;
                for (String a : now.ancestors(itf.getInternalName())) {
                    for (var e : names.methods.getOrDefault(a, Map.of()).entrySet()) {
                        ClassInfo info = now.get(a);
                        if (!e.getKey().startsWith(name + "(") || info == null || info.methods.containsKey(e.getKey())) continue;
                        hits.add("name " + e.getKey());
                        return e.getValue();
                    }
                }
                return name;
            }
        }), 0);
        used.addAll(hits);
        return hits.isEmpty() ? bytes : w.toByteArray();
    }

    /** A member declared by the game or a library rather than by the mod, whose own override is not evidence. */
    private boolean isLibraryMember(Universe.Found f) {
        return f.member() != null && names.methods.keySet().stream().anyMatch(o -> o.equals(f.member().owner().name)) || f.member() != null && isGameMember(f);
    }

    private static <T> T match(Map<String, Map<String, T>> table, String key, String owner, Universe now) {
        Map<String, T> byOwner = table.get(key);
        if (byOwner == null || owner.startsWith("[")) return null;
        for (String a : now.ancestors(owner)) {
            T t = byOwner.get(a);
            if (t != null) return t;
        }
        return null;
    }

    /** Where an {@code adapt} rule sends a method. {@code down} is null when a mixin handler cannot get the old arguments. */
    record Adapted(String name, String desc, List<String> down) { }

    Adapted adapted(String owner, String key, Universe now) {
        Adapt a = key.startsWith("<init>") ? adapts.getOrDefault(key, Map.of()).get(owner) : match(adapts, key, owner, now);
        if (a == null) return null;
        int args = Type.getArgumentCount(a.newDesc);
        // Handlers know new arguments and shims that take exactly those, not receivers, constants or chosen arguments.
        boolean simple = a.down != null && a.down.stream().allMatch(e -> e.matches("\\$\\d+")
                || isShim(e) && e.indexOf('(') < 0 && shimArity(e) == args);
        return new Adapted(a.newName, a.newDesc, simple ? a.down : null);
    }

    /** Whether {@code owner} gets the method {@code key} from one of UniversalCraft's own mixins, as an adapt rule's hook. */
    boolean hook(String owner, String key) {
        if (!key.startsWith("universalcraft$")) return false;
        for (Map<String, Adapt> byOwner : adapts.values()) {
            Adapt a = byOwner.get(owner);
            if (a != null && key.equals(a.newName + a.newDesc)) return true;
        }
        return false;
    }

    /** Whether writes of a missing field of {@code owner} will be translated by {@link #members}. */
    boolean coversWrite(String owner, String key, Universe now) {
        return match(puts, key, owner, now) != null || match(moved, key, owner, now) != null;
    }

    /** Whether uses of a missing member of {@code owner} will be translated by {@link #members}. */
    boolean covers(String owner, String key, Universe now) {
        Adapt a = match(adapts, key, owner, now);
        return a != null && a.up != null || match(calls, key, owner, now) != null
                || match(gets, key, owner, now) != null || match(moved, key, owner, now) != null;
    }

    private boolean body(ClassNode node, MethodNode m, Universe now) {
        boolean changed = false;
        for (AbstractInsnNode insn : m.instructions.toArray()) {
            if (insn instanceof MethodInsnNode i) changed |= call(node, m, i, now);
            else if (insn instanceof FieldInsnNode i) changed |= field(node, m, i, now);
            else if (insn instanceof InvokeDynamicInsnNode i) changed |= lambda(node, i, now) | references(node, i, now);
        }
        return changed;
    }

    /** Whether {@code user} can no longer use the member the way it does. */
    private static boolean gone(Universe.Found f, boolean isStatic, String user, Universe now) {
        if (f.member() == null || f.member().is(Opcodes.ACC_PRIVATE) || f.member().is(Opcodes.ACC_STATIC) != isStatic) return true;
        if (f.member().is(Opcodes.ACC_PUBLIC)) return false;
        String owner = f.member().owner().name;
        if (f.member().is(Opcodes.ACC_PROTECTED) && now.ancestors(user).contains(owner)) return false;
        return !owner.substring(0, owner.lastIndexOf('/') + 1).equals(user.substring(0, user.lastIndexOf('/') + 1));
    }

    private boolean call(ClassNode node, MethodNode m, MethodInsnNode i, Universe now) {
        if (rawGl(i)) {
            silence(m, i);
            return true;
        }
        return translate(node, m, i, now) | kind(i, now);
    }

    /**
     * A direct OpenGL call. The game draws through its own backend, Vulkan by default, where there is no OpenGL context
     * and LWJGL ends the whole program at the first such call; on the OpenGL backend it would change state the game
     * believes it knows.
     */
    static boolean rawGl(MethodInsnNode i) {
        return i.getOpcode() == Opcodes.INVOKESTATIC && (i.owner.matches("org/lwjgl/opengl/(GL\\d\\d|ARB|EXT|KHR|NV)\\w*")
                // The old wrapper the game had for the same calls.
                || i.owner.equals("com/mojang/blaze3d/platform/GlStateManager") && i.name.startsWith("_"));
    }

    /** Takes the call out: its arguments are dropped and it answers zero or null. */
    static void silence(MethodNode m, MethodInsnNode i) {
        Type[] args = Type.getArgumentTypes(i.desc);
        for (int a = args.length - 1; a >= 0; a--) {
            m.instructions.insertBefore(i, new InsnNode(args[a].getSize() == 2 ? Opcodes.POP2 : Opcodes.POP));
        }
        int push = switch (Type.getReturnType(i.desc).getSort()) {
            case Type.VOID -> Opcodes.NOP;
            case Type.LONG -> Opcodes.LCONST_0;
            case Type.FLOAT -> Opcodes.FCONST_0;
            case Type.DOUBLE -> Opcodes.DCONST_0;
            case Type.OBJECT, Type.ARRAY -> Opcodes.ACONST_NULL;
            default -> Opcodes.ICONST_0;
        };
        m.instructions.set(i, new InsnNode(push));
    }
    /** A class that became an interface, or the reverse, is called with another instruction. */
    private static boolean kind(MethodInsnNode i, Universe now) {
        boolean itf;
        // DataFixerUpper is not among the classes looked at; its DataResult is an interface since 1.20.5.
        if (i.owner.equals("com/mojang/serialization/DataResult")) itf = true;
        else {
            if (!i.owner.startsWith("net/minecraft/")) return false;
            ClassInfo owner = now.get(i.owner);
            if (owner == null) return false;
            itf = owner.isInterface();
        }
        if (i.getOpcode() == Opcodes.INVOKESPECIAL || itf == i.itf) return false;
        i.itf = itf;
        if (i.getOpcode() != Opcodes.INVOKESTATIC) i.setOpcode(i.itf ? Opcodes.INVOKEINTERFACE : Opcodes.INVOKEVIRTUAL);
        return true;
    }

    /** Static accessors of the mods' own mixins that read a field a get rule stands in for: their calls go there. */
    private final Map<String, String> accessed = new HashMap<>();

    /** Looks for such accessors; before {@link #members}, over every class converted together. */
    void accessors(Collection<byte[]> mods, Universe now) {
        accessed.clear();
        for (byte[] bytes : mods) {
            if (!isMixin(bytes)) continue;
            ClassNode c = new ClassNode();
            new ClassReader(names(bytes, now)).accept(c, ClassReader.SKIP_CODE);
            List<String> targets = new ArrayList<>();
            if (c.invisibleAnnotations != null) for (AnnotationNode a : c.invisibleAnnotations) {
                if (!a.desc.equals("Lorg/spongepowered/asm/mixin/Mixin;") || a.values == null) continue;
                for (int i = 1; i < a.values.size(); i += 2) {
                    if (!(a.values.get(i) instanceof List<?> list)) continue;
                    for (Object t : list) {
                        if (t instanceof Type type) targets.add(type.getInternalName());
                        else if (t instanceof String s) targets.add(s.replace('.', '/'));
                    }
                }
            }
            for (MethodNode m : c.methods) {
                if ((m.access & Opcodes.ACC_STATIC) == 0 || !m.desc.startsWith("()") || m.visibleAnnotations == null) continue;
                for (AnnotationNode a : m.visibleAnnotations) {
                    if (!a.desc.equals("Lorg/spongepowered/asm/mixin/gen/Accessor;") || a.values == null || !a.values.get(0).equals("value")) continue;
                    // The refmap may have written the owner and the type around the name.
                    String field = ((String) a.values.get(1)).split(":", 2)[0];
                    field = field.substring(field.lastIndexOf(';') + 1);
                    String key = field + ":" + m.desc.substring(2);
                    for (String t : targets) {
                        String shim = match(gets, key, t, now);
                        if (shim != null && gone(now.field(t, key), true, c.name, now)) accessed.put(c.name + "." + m.name + m.desc, shim);
                    }
                }
            }
        }
    }

    private boolean translate(ClassNode node, MethodNode m, MethodInsnNode i, Universe now) {
        String key = i.name + i.desc;
        String accessor = i.getOpcode() == Opcodes.INVOKESTATIC ? accessed.get(i.owner + "." + key) : null;
        if (accessor != null) {
            used.add("accessor " + i.owner + "." + key);
            replace(m, i, accessor, Type.getReturnType(i.desc));
            return true;
        }
        // Constructors are not inherited: only the named class counts.
        boolean ctor = i.name.equals("<init>");
        String factory = ctor ? factories.get(i.owner + i.desc) : null;
        if (factory == null && !calls.containsKey(key) && !adapts.containsKey(key)) return false;
        // InteractionResult stopped being an enum, so its switch tables need the shim's values() (neo1211-26.rules).
        if (i.name.equals("values") && i.desc.startsWith("()[") && switchTable(node, m) && !i.owner.equals("net/minecraft/world/InteractionResult")) return false;
        if (!gone(now.method(i.owner, key), i.getOpcode() == Opcodes.INVOKESTATIC, node.name, now)
                && changed(key, i.owner, now) == null) return false;

        if (factory != null && factory(m, i, factory)) {
            used.add("new " + i.owner + i.desc);
            return true;
        }
        Adapt a = ctor ? adapts.getOrDefault(key, Map.of()).get(i.owner) : match(adapts, key, i.owner, now);
        if (a != null && a.up == null) a = null;
        String shim = match(calls, key, i.owner, now);
        // A shim called for super would reach the mod's own override again.
        if (shim != null && !ctor && (a == null || i.getOpcode() != Opcodes.INVOKESPECIAL)) {
            used.add("call " + key);
            replace(m, i, shim, Type.getReturnType(i.desc));
            return true;
        }
        if (a == null) return false;
        used.add("adapt " + key);
        boolean instance = i.getOpcode() != Opcodes.INVOKESTATIC && !ctor;
        Type[] args = Type.getArgumentTypes(i.desc);
        int[] slots = locals(m, args);
        boolean self = instance && (a.up.stream().anyMatch(e -> needsSelf(e, args.length))
                || a.ret != null && (Type.getReturnType(a.newDesc) == Type.VOID_TYPE ? needsSelf(a.ret, args.length) : shimArity(a.ret) > args.length + 1));
        int receiver = m.maxLocals;
        InsnList before = store(args, slots);
        if (self) {
            m.maxLocals++;
            before.add(new InsnNode(Opcodes.DUP));
            before.add(new VarInsnNode(Opcodes.ASTORE, receiver));
        }
        push(before, args, slots, a.up, Type.getArgumentTypes(a.newDesc), self ? receiver : -1);
        m.instructions.insertBefore(i, before);
        InsnList after = new InsnList();
        Type was = Type.getReturnType(i.desc), is = Type.getReturnType(a.newDesc);
        finish(after, a.ret, is, was, args, slots, self ? receiver : -1);
        m.instructions.insert(i, after);
        i.name = a.newName;
        i.desc = a.newDesc;
        return true;
    }

    /**
     * Whether this is where a compiler builds the table of a switch over an enum (javac, Kotlin, Eclipse). It is looked
     * up by ordinal, so it needs room for every constant the game has now, not only those the mod knows.
     */
    private static boolean switchTable(ClassNode node, MethodNode m) {
        return m.name.startsWith("$SWITCH_TABLE$") || m.name.equals("<clinit>")
                && node.fields.stream().anyMatch(f -> f.name.startsWith("$SwitchMap$") || f.name.startsWith("$EnumSwitchMapping$"));
    }

    /** Puts a shim call in place of an instruction whose result had type {@code expected}. */
    private void replace(MethodNode m, AbstractInsnNode i, String shim, Type expected) {
        InsnList cast = new InsnList();
        Type gives = Type.getReturnType(shimDesc(shim));
        if (!takenAs(m, i, gives)) cast(cast, gives, expected);
        m.instructions.insert(i, cast);
        m.instructions.set(i, shimCall(shim));
    }

    /**
     * Whether the value a call leaves is used at once as exactly type t: as the last argument of the next call, or
     * returned by a method that returns t (tinkers12). A shim may then give that type where the old method gave a
     * subclass of it (26.4's EntityArgument.entities() gives the ArgumentType its argument class no longer is).
     */
    private static boolean takenAs(MethodNode m, AbstractInsnNode i, Type t) {
        if (t.getSort() != Type.OBJECT) return false;
        AbstractInsnNode next = i.getNext();
        while (next != null && next.getOpcode() < 0) next = next.getNext();
        if (next instanceof MethodInsnNode c) {
            Type[] args = Type.getArgumentTypes(c.desc);
            return args.length > 0 && args[args.length - 1].equals(t);
        }
        return next != null && next.getOpcode() == Opcodes.ARETURN && Type.getReturnType(m.desc).equals(t);
    }

    private static void cast(InsnList out, Type from, Type to) {
        if (!from.equals(to) && to.getSort() >= Type.ARRAY && !to.getInternalName().equals("java/lang/Object")) {
            out.add(new TypeInsnNode(Opcodes.CHECKCAST, to.getInternalName()));
        }
    }

    /** Turns the result of a call, on the stack, into the result the caller expects. */
    private void finish(InsnList out, String convert, Type gives, Type expected, Type[] args, int[] slots, int self) {
        if (convert != null && gives == Type.VOID_TYPE) push(out, args, slots, List.of(convert), new Type[] {expected}, self);
        else if (convert != null) result(out, convert, args, slots, self, expected);
        else if (expected == Type.VOID_TYPE && gives != Type.VOID_TYPE) out.add(new InsnNode(gives.getSize() == 2 ? Opcodes.POP2 : Opcodes.POP));
        else if (expected != Type.VOID_TYPE) cast(out, gives, expected);
    }

    /** Calls a ret= or back= shim on the value on the stack. */
    private void result(InsnList out, String shim, Type[] args, int[] slots, int self, Type expected) {
        int n = shimArity(shim);
        if (n > 1) {
            if (n > args.length + 1) {
                if (self < 0) throw new IllegalStateException(shim + " needs a receiver where there is none");
                out.add(new VarInsnNode(Opcodes.ALOAD, self));
            }
            for (int k = 0; k < args.length; k++) out.add(new VarInsnNode(args[k].getOpcode(Opcodes.ILOAD), slots[k]));
        }
        out.add(shimCall(shim));
        cast(out, Type.getReturnType(shimDesc(shim)), expected);
    }

    private int shimArity(String shim) {
        return Type.getArgumentCount(shimDesc(shim));
    }

    /**
     * Turns a {@code new} expression into a factory call. The NEW instruction stays, because stack frames between it
     * and the constructor call name it; its unused references are popped.
     */
    private boolean factory(MethodNode m, MethodInsnNode ctor, String shim) {
        List<AbstractInsnNode> open = new ArrayList<>();
        for (AbstractInsnNode n = m.instructions.getFirst(); n != ctor; n = n.getNext()) {
            if (n.getOpcode() == Opcodes.NEW) open.add(n);
            else if (n instanceof MethodInsnNode c && c.name.equals("<init>") && !open.isEmpty()
                    && ((TypeInsnNode) open.get(open.size() - 1)).desc.equals(c.owner)) open.remove(open.size() - 1);
        }
        if (open.isEmpty() || !((TypeInsnNode) open.get(open.size() - 1)).desc.equals(ctor.owner)) return false; // super(...)
        AbstractInsnNode next = open.get(open.size() - 1).getNext();
        while (next.getOpcode() < 0) next = next.getNext();
        boolean kept = next.getOpcode() == Opcodes.DUP;
        // The NEW still runs, and the class may now be abstract (or gone): make it one that can be made and dropped.
        ((TypeInsnNode) open.get(open.size() - 1)).desc = "java/lang/Object";
        Type[] args = Type.getArgumentTypes(ctor.desc);
        int[] slots = locals(m, args);
        InsnList before = store(args, slots);
        before.add(new InsnNode(kept ? Opcodes.POP2 : Opcodes.POP));
        for (int k = 0; k < args.length; k++) before.add(new VarInsnNode(args[k].getOpcode(Opcodes.ILOAD), slots[k]));
        m.instructions.insertBefore(ctor, before);
        if (kept) {
            replace(m, ctor, shim, Type.getObjectType(ctor.owner));
        } else {
            m.instructions.insert(ctor, new InsnNode(Opcodes.POP));
            m.instructions.set(ctor, shimCall(shim));
        }
        return true;
    }

    /** Points method references whose target needs translating at a generated method that makes the call. */
    private boolean references(ClassNode node, InvokeDynamicInsnNode indy, Universe now) {
        boolean changed = false;
        for (int k = 0; k < indy.bsmArgs.length; k++) {
            if (!(indy.bsmArgs[k] instanceof Handle h) || h.getTag() <= Opcodes.H_PUTSTATIC) continue;
            if (h.getOwner().equals(node.name) && node.methods.stream().anyMatch(m -> (m.name + m.desc).equals(h.getName() + h.getDesc()))) continue;
            Type[] args = arguments(h);
            MethodNode wrapper = wrapper(node, "ref", Type.getMethodDescriptor(returned(h), args));
            int slot = 0;
            if (h.getTag() == Opcodes.H_NEWINVOKESPECIAL) {
                wrapper.instructions.add(new TypeInsnNode(Opcodes.NEW, h.getOwner()));
                wrapper.instructions.add(new InsnNode(Opcodes.DUP));
            }
            for (Type t : args) {
                wrapper.instructions.add(new VarInsnNode(t.getOpcode(Opcodes.ILOAD), slot));
                slot += t.getSize();
            }
            MethodInsnNode call = invoke(h);
            wrapper.instructions.add(call);
            wrapper.instructions.add(new InsnNode(returned(h).getOpcode(Opcodes.IRETURN)));
            wrapper.maxLocals = slot;
            if (!call(node, wrapper, call, now)) continue;
            node.methods.add(wrapper);
            indy.bsmArgs[k] = handle(node, wrapper);
            changed = true;
        }
        return changed;
    }

    private static MethodNode wrapper(ClassNode node, String kind, String desc) {
        return new MethodNode(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC | Opcodes.ACC_SYNTHETIC, "universalcraft$" + kind + node.methods.size(), desc, null, null);
    }

    private static Handle handle(ClassNode node, MethodNode m) {
        return new Handle(Opcodes.H_INVOKESTATIC, node.name, m.name, m.desc, (node.access & Opcodes.ACC_INTERFACE) != 0);
    }

    /** What a method handle takes, including a receiver. */
    private static Type[] arguments(Handle h) {
        List<Type> out = new ArrayList<>();
        if (h.getTag() != Opcodes.H_INVOKESTATIC && h.getTag() != Opcodes.H_NEWINVOKESPECIAL) out.add(Type.getObjectType(h.getOwner()));
        out.addAll(List.of(Type.getArgumentTypes(h.getDesc())));
        return out.toArray(Type[]::new);
    }

    private static Type returned(Handle h) {
        return h.getTag() == Opcodes.H_NEWINVOKESPECIAL ? Type.getObjectType(h.getOwner()) : Type.getReturnType(h.getDesc());
    }

    private static MethodInsnNode invoke(Handle h) {
        int op = switch (h.getTag()) {
            case Opcodes.H_INVOKESTATIC -> Opcodes.INVOKESTATIC;
            case Opcodes.H_INVOKEINTERFACE -> Opcodes.INVOKEINTERFACE;
            case Opcodes.H_INVOKEVIRTUAL -> Opcodes.INVOKEVIRTUAL;
            default -> Opcodes.INVOKESPECIAL;
        };
        return new MethodInsnNode(op, h.getOwner(), h.getName(), h.getDesc(), h.isInterface());
    }

    /** A lambda for a functional interface whose method changed: implement the new method in terms of the old one. */
    private boolean lambda(ClassNode node, InvokeDynamicInsnNode indy, Universe now) {
        if (!indy.bsm.getOwner().equals("java/lang/invoke/LambdaMetafactory") || !(indy.bsmArgs[0] instanceof Type sam)) return false;
        String itf = Type.getReturnType(indy.desc).getInternalName();
        String key = indy.name + sam.getDescriptor();
        if (!adapts.containsKey(key) || now.method(itf, key).member() != null) return false;
        Adapt a = match(adapts, key, itf, now);
        if (a == null || a.down == null) return false;
        Handle impl = (Handle) indy.bsmArgs[1];
        Type[] captured = Type.getArgumentTypes(indy.desc), args = Type.getArgumentTypes(a.newDesc);
        Type[] exact = Type.getArgumentTypes(((Type) indy.bsmArgs[2]).getDescriptor());
        List<Type> all = new ArrayList<>(List.of(captured));
        all.addAll(List.of(args));
        MethodNode w = wrapper(node, "lambda", Type.getMethodDescriptor(Type.getReturnType(a.newDesc), all.toArray(Type[]::new)));
        InsnList code = w.instructions;
        int slot = 0;
        if (impl.getTag() == Opcodes.H_NEWINVOKESPECIAL) {
            code.add(new TypeInsnNode(Opcodes.NEW, impl.getOwner()));
            code.add(new InsnNode(Opcodes.DUP));
        }
        for (Type t : captured) {
            code.add(new VarInsnNode(t.getOpcode(Opcodes.ILOAD), slot));
            slot += t.getSize();
        }
        int[] slots = new int[args.length];
        for (int k = 0; k < args.length; k++) {
            slots[k] = slot;
            slot += args[k].getSize();
        }
        w.maxLocals = slot;
        Type[] wanted = arguments(impl), old = Type.getArgumentTypes(a.oldDesc);
        for (int k = 0; k < old.length; k++) {
            push(code, args, slots, List.of(a.down.get(k)), new Type[] {old[k]}, -1);
            Type to = wanted[captured.length + k];
            if (to.getSort() < Type.ARRAY != old[k].getSort() < Type.ARRAY) return false; // boxing; not seen so far
            if (to.getSort() >= Type.ARRAY) cast(code, old[k], exact[k].getSort() >= Type.ARRAY && to.getInternalName().equals("java/lang/Object") ? exact[k] : to);
        }
        MethodInsnNode call = invoke(impl);
        // Private methods of this class are reached with invokespecial or, since Java 11, invokevirtual.
        if (call.getOpcode() == Opcodes.INVOKESPECIAL && !call.name.equals("<init>")) call.setOpcode(call.itf ? Opcodes.INVOKEINTERFACE : Opcodes.INVOKEVIRTUAL);
        boolean special = call.getOpcode() != Opcodes.INVOKESTATIC && call.owner.equals(node.name) && node.methods.stream()
                .anyMatch(x -> (x.name + x.desc).equals(call.name + call.desc) && (x.access & Opcodes.ACC_PRIVATE) != 0);
        if (special) call.setOpcode(Opcodes.INVOKESPECIAL);
        code.add(call);
        Type is = Type.getReturnType(a.newDesc), gives = returned(impl);
        finish(code, a.back, gives, is, args, slots, -1);
        code.add(new InsnNode(is.getOpcode(Opcodes.IRETURN)));
        node.methods.add(w);
        indy.name = a.newName;
        indy.bsmArgs[0] = Type.getMethodType(a.newDesc);
        indy.bsmArgs[1] = handle(node, w);
        indy.bsmArgs[2] = Type.getMethodType(a.newDesc);
        used.add("adapt " + key);
        return true;
    }

    /** Reserves fresh local variables. */
    private static int[] locals(MethodNode m, Type[] args) {
        int[] slots = new int[args.length];
        for (int k = 0; k < args.length; k++) {
            slots[k] = m.maxLocals;
            m.maxLocals += args[k].getSize();
        }
        return slots;
    }

    private static InsnList store(Type[] args, int[] slots) {
        InsnList out = new InsnList();
        for (int k = args.length - 1; k >= 0; k--) out.add(new VarInsnNode(args[k].getOpcode(Opcodes.ISTORE), slots[k]));
        return out;
    }

    /** @param self the local variable holding the receiver, or -1 */
    private void push(InsnList out, Type[] args, int[] slots, List<String> entries, Type[] wanted, int self) {
        for (int n = 0; n < entries.size(); n++) {
            String e = entries.get(n);
            if (isShim(e)) {
                for (String p : passed(e, args.length)) load(out, args, slots, p, self);
                out.add(shimCall(shimOf(e)));
                cast(out, Type.getReturnType(shimDesc(shimOf(e))), wanted[n]);
            } else {
                load(out, args, slots, e, self);
            }
        }
    }

    private static void load(InsnList out, Type[] args, int[] slots, String entry, int self) {
        if (entry.equals("$this")) {
            if (self < 0) throw new IllegalStateException("a rule needs a receiver where there is none");
            out.add(new VarInsnNode(Opcodes.ALOAD, self));
        } else if (entry.startsWith("$")) {
            int k = Integer.parseInt(entry.substring(1));
            out.add(new VarInsnNode(args[k].getOpcode(Opcodes.ILOAD), slots[k]));
        } else if (entry.equals("null")) {
            out.add(new InsnNode(Opcodes.ACONST_NULL));
        } else {
            out.add(new LdcInsnNode(Integer.valueOf(entry)));
        }
    }

    private boolean field(ClassNode node, MethodNode m, FieldInsnNode i, Universe now) {
        boolean read = i.getOpcode() == Opcodes.GETFIELD || i.getOpcode() == Opcodes.GETSTATIC;
        String key = i.name + ":" + i.desc;
        if (keyed(node, m, i, key, now)) return true;
        String shim = match(read ? gets : puts, key, i.owner, now);
        Moved to = match(moved, key, i.owner, now);
        if (shim == null && to == null) return false;
        boolean isStatic = i.getOpcode() == Opcodes.GETSTATIC || i.getOpcode() == Opcodes.PUTSTATIC;
        if (!gone(now.field(i.owner, key), isStatic, node.name, now) && changed(key, i.owner, now) == null) return false;
        Type old = Type.getType(i.desc);
        if (shim != null) {
            // A write leaves nothing behind, so nothing may be cast after its setter shim.
            replace(m, i, shim, read ? old : Type.VOID_TYPE);
        } else {
            String convert = read ? to.get : to.put;
            if (!read && convert == null && !to.desc.equals(i.desc)) return false;
            InsnList code = new InsnList();
            if (convert != null) {
                code.add(shimCall(convert));
                cast(code, Type.getReturnType(shimDesc(convert)), read ? old : Type.getType(to.desc));
            }
            if (read) m.instructions.insert(i, code);
            else m.instructions.insertBefore(i, code);
            if (isStatic) i.owner = to.owner;
            i.name = to.name;
            i.desc = to.desc;
        }
        used.add((read ? "get " : "put ") + key);
        return true;
    }

    /**
     * A game constant that holds the same thing wrapped differently now: an id that is a registry key (a built-in loot
     * table), or a key that is a holder (a point of interest type). The old value is taken out of the new one.
     */
    private boolean keyed(ClassNode node, MethodNode m, FieldInsnNode i, String key, Universe now) {
        String id = "Lnet/minecraft/resources/Identifier;", keys = "Lnet/minecraft/resources/ResourceKey;", held = "Lnet/minecraft/core/Holder;";
        if (i.getOpcode() != Opcodes.GETSTATIC || !(i.desc.equals(id) || i.desc.equals(keys)) || !i.owner.startsWith("net/minecraft/")) return false;
        String next = i.desc.equals(id) ? keys : held;
        if (!gone(now.field(i.owner, key), true, node.name, now) || gone(now.field(i.owner, i.name + ":" + next), true, node.name, now)) return false;
        InsnList code = new InsnList();
        if (i.desc.equals(id)) {
            code.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "net/minecraft/resources/ResourceKey", "identifier", "()" + id, false));
        } else {
            code.add(new MethodInsnNode(Opcodes.INVOKEINTERFACE, "net/minecraft/core/Holder", "unwrapKey", "()Ljava/util/Optional;", true));
            code.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "java/util/Optional", "orElseThrow", "()Ljava/lang/Object;", false));
            code.add(new TypeInsnNode(Opcodes.CHECKCAST, "net/minecraft/resources/ResourceKey"));
        }
        i.desc = next;
        m.instructions.insert(i, code);
        used.add("get " + key);
        return true;
    }

    /** The game now calls the new method, so give the mod class one that forwards to its old override. */
    private boolean override(ClassNode node, MethodNode m, Universe now) {
        String key = m.name + m.desc;
        if (m.name.startsWith("<") || (m.access & (Opcodes.ACC_STATIC | Opcodes.ACC_PRIVATE)) != 0 || !adapts.containsKey(key)) return false;
        // The game still asks the old method, unless it made it final: then nothing asks overrides any more.
        Universe.Found still = now.inherited(node.name, key);
        if (still.member() != null && isGameMember(still) && !still.member().is(Opcodes.ACC_FINAL)) return false;
        Adapt a = match(adapts, key, node.name, now);
        if (a == null || a.down == null) return false;
        if (node.methods.stream().anyMatch(x -> x.name.equals(a.newName) && x.desc.equals(a.newDesc))) return false;
        MethodNode bridge = new MethodNode(Opcodes.ACC_PUBLIC, a.newName, a.newDesc, null, null);
        Type[] args = Type.getArgumentTypes(a.newDesc);
        int[] slots = new int[args.length];
        int next = 1;
        for (int k = 0; k < args.length; k++) {
            slots[k] = next;
            next += args[k].getSize();
        }
        bridge.maxLocals = next;
        if (a.before != null) {
            // Hands the new arguments on, for the calls the old method makes with what it was given.
            push(bridge.instructions, args, slots, List.of(a.before), new Type[] {Type.VOID_TYPE}, 0);
            Type r = Type.getReturnType(shimDesc(shimOf(a.before)));
            if (r != Type.VOID_TYPE) bridge.instructions.add(new InsnNode(r.getSize() == 2 ? Opcodes.POP2 : Opcodes.POP));
        }
        bridge.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        push(bridge.instructions, args, slots, a.down, Type.getArgumentTypes(m.desc), 0);
        bridge.instructions.add(new MethodInsnNode(
                (node.access & Opcodes.ACC_INTERFACE) != 0 ? Opcodes.INVOKEINTERFACE : Opcodes.INVOKEVIRTUAL,
                node.name, m.name, m.desc, (node.access & Opcodes.ACC_INTERFACE) != 0));
        Type was = Type.getReturnType(m.desc), is = Type.getReturnType(a.newDesc);
        finish(bridge.instructions, a.back, was, is, args, slots, 0);
        bridge.instructions.add(new InsnNode(is.getOpcode(Opcodes.IRETURN)));
        node.methods.add(bridge);
        used.add("adapt " + key);
        return true;
    }

    /** An override that still answers with what the method used to mean gets the value converted. */
    private boolean reinterpret(ClassNode node, MethodNode m, Universe now) {
        String key = m.name + m.desc;
        if (m.name.startsWith("<") || (m.access & (Opcodes.ACC_STATIC | Opcodes.ACC_PRIVATE | Opcodes.ACC_ABSTRACT)) != 0) return false;
        Changed c = changed(key, node.name, now);
        if (c == null || c.back == null) return false;
        Type is = Type.getReturnType(m.desc);
        for (AbstractInsnNode i : m.instructions.toArray()) {
            if (i.getOpcode() < Opcodes.IRETURN || i.getOpcode() > Opcodes.ARETURN) continue;
            InsnList code = new InsnList();
            code.add(shimCall(c.back));
            cast(code, Type.getReturnType(shimDesc(c.back)), is);
            m.instructions.insertBefore(i, code);
        }
        used.add("change " + key);
        return true;
    }

    private static boolean isGameMember(Universe.Found f) {
        return f.member().owner().name.startsWith("net/minecraft/") || f.member().owner().name.startsWith("com/mojang/");
    }

    /** Whether an old override is kept alive by a forwarding method, so the verifier need not report it. */
    boolean forwards(String owner, String key, Universe now) {
        if (match(called, key, owner, now) != null) return true;
        Adapt a = match(adapts, key, owner, now);
        if (a == null) return false;
        ClassInfo c = now.get(owner);
        return c != null && c.methods.containsKey(a.newName + a.newDesc);
    }

    /** Finds mistakes in rules that would only show when the translated code is verified by the JVM. */
    List<String> check(Map<String, ClassInfo> target) {
        Universe now = new Universe(List.of(target));
        List<String> out = new ArrayList<>();
        classes.forEach((old, to) -> {
            if (now.get(to) == null) out.add("class " + old + ": no such class " + to);
        });
        calls.forEach((key, owners) -> owners.forEach((owner, shim) -> {
            String desc = key.substring(key.indexOf('('));
            List<Type> args = new ArrayList<>(List.of(Type.getArgumentTypes(desc)));
            if (shimArity(shim) == args.size() + 1) args.add(0, Type.getObjectType(owner));
            fits("call " + owner + "." + key, args, Type.getReturnType(desc), shim, now, out);
        }));
        factories.forEach((key, shim) -> fits("new " + key, List.of(Type.getArgumentTypes(key.substring(key.indexOf('(')))),
                Type.getObjectType(key.substring(0, key.indexOf('('))), shim, now, out));
        gets.forEach((key, owners) -> owners.forEach((owner, shim) -> fits("get " + owner + "." + key,
                shimArity(shim) == 0 ? List.of() : List.of(Type.getObjectType(owner)), Type.getType(key.substring(key.indexOf(':') + 1)), shim, now, out)));
        puts.forEach((key, owners) -> owners.forEach((owner, shim) -> {
            Type value = Type.getType(key.substring(key.indexOf(':') + 1));
            fits("put " + owner + "." + key, shimArity(shim) == 1 ? List.of(value) : List.of(Type.getObjectType(owner), value), Type.VOID_TYPE, shim, now, out);
        }));
        moved.forEach((key, owners) -> owners.forEach((owner, to) -> {
            String what = "field " + owner + "." + key;
            if (now.field(to.owner, to.name + ":" + to.desc).member() == null) out.add(what + ": the new field does not exist");
            Type was = Type.getType(key.substring(key.indexOf(':') + 1)), is = Type.getType(to.desc);
            if (to.get != null) fits(what, List.of(is), was, to.get, now, out);
            else if (!assignable(is, was, now)) out.add(what + ": get= is needed");
            if (to.put != null) fits(what, List.of(was), is, to.put, now, out);
        }));
        adapts.forEach((key, owners) -> owners.forEach((owner, a) -> {
            String what = "adapt " + owner + "." + key;
            if (!a.newName.startsWith("universalcraft$") && now.method(owner, a.newName + a.newDesc).member() == null) out.add(what + ": the new method does not exist");
            var made = now.method(owner, a.newName + a.newDesc).member();
            if (made != null && a.down != null && made.is(Opcodes.ACC_FINAL)) out.add(what + ": the new method is final, so overrides cannot be forwarded");
            if (made != null && a.up != null && !made.is(Opcodes.ACC_PUBLIC | Opcodes.ACC_PROTECTED)) out.add(what + ": the new method is out of reach");
            Type[] was = Type.getArgumentTypes(a.oldDesc), is = Type.getArgumentTypes(a.newDesc);
            if (a.up != null) entries(what + " up", owner, was, is, a.up, now, out);
            if (a.down != null) entries(what + " down", owner, is, was, a.down, now, out);
            if (a.before != null) entries(what + " before", owner, is, new Type[] {Type.VOID_TYPE}, List.of(a.before), now, out);
            Type old = Type.getReturnType(a.oldDesc), cur = Type.getReturnType(a.newDesc);
            if (a.ret != null && cur == Type.VOID_TYPE) entries(what + " ret", owner, was, new Type[] {old}, List.of(a.ret), now, out);
            else if (a.ret != null) fits(what + " ret", given(cur, was, owner, a.ret), old, a.ret, now, out);
            else if (a.up != null && old != Type.VOID_TYPE && !assignable(cur, old, now)) out.add(what + ": ret= is needed");
            if (a.back != null && old == Type.VOID_TYPE) entries(what + " back", owner, is, new Type[] {cur}, List.of(a.back), now, out);
            else if (a.back != null) fits(what + " back", given(old, is, owner, a.back), cur, a.back, now, out);
        }));
        java.util.Collections.sort(out);
        return out;
    }

    private List<Type> given(Type result, Type[] args, String owner, String shim) {
        List<Type> out = new ArrayList<>(List.of(result));
        if (shimArity(shim) > args.length + 1) out.add(Type.getObjectType(owner));
        if (shimArity(shim) > 1) out.addAll(List.of(args));
        return out;
    }

    private void entries(String what, String owner, Type[] args, Type[] wanted, List<String> entries, Universe now, List<String> out) {
        for (int k = 0; k < wanted.length; k++) {
            String e = entries.get(k);
            if (isShim(e)) {
                List<Type> given = new ArrayList<>();
                for (String p : passed(e, args.length)) given.add(typeOf(p, owner, args));
                fits(what, given, wanted[k], shimOf(e), now, out);
            } else if (!assignable(typeOf(e, owner, args), wanted[k], now)) {
                out.add(what + ": " + e + " is " + typeOf(e, owner, args) + ", not " + wanted[k]);
            }
        }
    }

    /** VOID stands for null. */
    private static Type typeOf(String entry, String owner, Type[] args) {
        return entry.equals("$this") ? Type.getObjectType(owner) : entry.startsWith("$") ? args[Integer.parseInt(entry.substring(1))]
                : entry.equals("null") ? Type.VOID_TYPE : Type.INT_TYPE;
    }

    private void fits(String what, List<Type> given, Type wanted, String shim, Universe now, List<String> out) {
        Type[] takes = Type.getArgumentTypes(shimDesc(shim));
        Type gives = Type.getReturnType(shimDesc(shim));
        if (takes.length != given.size()) {
            out.add(what + ": " + shim + " takes " + takes.length + " arguments, not " + given.size());
            return;
        }
        for (int k = 0; k < takes.length; k++) {
            if (!assignable(given.get(k), takes[k], now)) out.add(what + ": argument " + k + " of " + shim + " is " + takes[k] + ", not " + given.get(k));
        }
        // A cast is inserted for calls, so an unrelated class or a wrong primitive is what matters.
        if (!assignable(gives, wanted, now) && !assignable(wanted, gives, now)) out.add(what + ": " + shim + " returns " + gives + ", not " + wanted);
    }

    private static boolean assignable(Type from, Type to, Universe now) {
        if (from.equals(to) || from == Type.INT_TYPE && to == Type.BOOLEAN_TYPE) return true;
        if (from == Type.VOID_TYPE) return to.getSort() >= Type.ARRAY;
        if (from.getSort() < Type.ARRAY || to.getSort() < Type.ARRAY) return false;
        if (to.getInternalName().equals("java/lang/Object")) return true;
        ClassInfo target = now.get(to.getInternalName());
        // The JVM's verifier treats interfaces like Object.
        return target != null && target.isInterface() || now.ancestors(from.getInternalName()).contains(to.getInternalName());
    }
}
