package dev.universalcraft.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** What the mixin passes share: reading configs, annotations and handler signatures. */
final class Mixins {
    static final String MIXIN = "Lorg/spongepowered/asm/mixin/";
    static final String EXTRAS = "Lcom/llamalad7/mixinextras/";
    private static final String CALLBACK = "org/spongepowered/asm/mixin/injection/callback/CallbackInfo";
    /** The prefixes Mixin itself accepts, in {@code AccessorInfo.AccessorName}. */
    private static final Pattern ACCESSOR = Pattern.compile("(get|is|set|call|invoke|new|create)([A-Z].*?)(?:_\\$md.*)?");

    private Mixins() { }

    // ---- annotations ----

    static AnnotationNode mixin(ClassNode c) {
        return Verifier.find(Verifier.annotations(c.visibleAnnotations, c.invisibleAnnotations), MIXIN + "Mixin;");
    }

    static boolean has(ClassNode c, String simple) {
        return Verifier.find(Verifier.annotations(c.visibleAnnotations, c.invisibleAnnotations), MIXIN + simple + ";") != null;
    }

    /** Internal names of the classes a mixin applies to; empty when the class is not a mixin. */
    static List<String> targets(ClassNode c) {
        AnnotationNode a = mixin(c);
        List<String> out = new ArrayList<>();
        if (a == null) return out;
        for (Object t : Verifier.list(Verifier.value(a, "value"))) out.add(((Type) t).getInternalName());
        for (Object t : Verifier.list(Verifier.value(a, "targets"))) out.add(internal((String) t));
        return out;
    }

    static String internal(String s) {
        s = s.strip().replace('.', '/');
        return s.startsWith("L") && s.endsWith(";") ? s.substring(1, s.length() - 1) : s;
    }

    /** Annotations that hook into target methods, from Mixin or MixinExtras. */
    static boolean injector(AnnotationNode a) {
        return (a.desc.startsWith(MIXIN + "injection/") || a.desc.startsWith(EXTRAS + "injector/")) && Verifier.value(a, "method") != null;
    }

    static String simple(AnnotationNode a) {
        return a.desc.substring(a.desc.lastIndexOf('/') + 1, a.desc.length() - 1);
    }

    static void set(AnnotationNode a, String key, Object value) {
        if (a.values == null) a.values = new ArrayList<>();
        for (int i = 0; i < a.values.size(); i += 2) {
            if (a.values.get(i).equals(key)) {
                a.values.set(i + 1, value);
                return;
            }
        }
        a.values.add(key);
        a.values.add(value);
    }

    /** Every {@code @At} and {@code @Constant} inside an injector, including those in slices. */
    static List<AnnotationNode> points(AnnotationNode a) {
        List<AnnotationNode> out = new ArrayList<>();
        points(a, out);
        return out;
    }

    private static void points(AnnotationNode a, List<AnnotationNode> out) {
        if (a.desc.equals(MIXIN + "injection/At;") || a.desc.equals(MIXIN + "injection/Constant;")) out.add(a);
        if (a.values == null) return;
        for (int i = 1; i < a.values.size(); i += 2) {
            for (Object v : Verifier.list(a.values.get(i))) if (v instanceof AnnotationNode n) points(n, out);
        }
    }

    /** MixinExtras {@code @Definition}s that give names to the parts of an {@code @Expression}. */
    static List<AnnotationNode> definitions(MethodNode m) {
        List<AnnotationNode> out = new ArrayList<>();
        for (AnnotationNode a : Verifier.annotations(m)) {
            if (a.desc.equals(EXTRAS + "expression/Definition;")) out.add(a);
            if (a.desc.equals(EXTRAS + "expression/Definitions;")) {
                for (Object v : Verifier.list(Verifier.value(a, "value"))) out.add((AnnotationNode) v);
            }
        }
        return out;
    }

    // ---- accessors ----

    static boolean accessor(AnnotationNode a) {
        return a.desc.equals(MIXIN + "gen/Accessor;") || a.desc.equals(MIXIN + "gen/Invoker;");
    }

    /**
     * The member an accessor or invoker refers to, or null if Mixin could not tell either. Constructors come back as
     * {@code <init>}.
     */
    static String accessed(MethodNode m, AnnotationNode a, List<String> targets) {
        boolean invoker = a.desc.endsWith("/Invoker;");
        Object value = Verifier.value(a, "value");
        if (value instanceof String s && !s.isEmpty()) {
            if (!invoker) return MixinSelector.parse(s).name();
            String plain = internal(s);
            if (plain.equals("<init>") || targets.contains(plain)) return "<init>";
            return MixinSelector.parse(s).name();
        }
        Matcher match = ACCESSOR.matcher(m.name);
        if (!match.matches()) return null;
        String name = match.group(2), prefix = match.group(1);
        if (invoker && (prefix.equals("new") || prefix.equals("create"))
                && targets.stream().anyMatch(t -> t.substring(Math.max(t.lastIndexOf('/'), t.lastIndexOf('$')) + 1).equals(name))) {
            return "<init>";
        }
        return name.equals(name.toUpperCase(Locale.ROOT)) ? name : Character.toLowerCase(name.charAt(0)) + name.substring(1);
    }

    /** The field type of an accessor, or the target method descriptor of an invoker. */
    static String accessedDesc(MethodNode m, AnnotationNode a, String name) {
        if (a.desc.endsWith("/Invoker;")) return "<init>".equals(name) ? m.desc.substring(0, m.desc.indexOf(')') + 1) + "V" : m.desc;
        Type[] args = Type.getArgumentTypes(m.desc);
        return (args.length == 1 ? args[0] : Type.getReturnType(m.desc)).getDescriptor();
    }

    // ---- handler signatures ----

    /**
     * How a handler's parameters split up: {@code first} own parameters (the hooked operation's values), then
     * {@code captured} of the target method's arguments, then the rest (CallbackInfo, locals, Operation, sugar).
     *
     * @param first -1 when it depends on an instruction that could not be found
     */
    record Shape(Type[] params, int first, int captured) { }

    /** @param operation number of values the hooked instruction takes, or -1 if unknown */
    static Shape shape(MethodNode m, AnnotationNode a, int operation) {
        Type[] params = Type.getArgumentTypes(m.desc);
        int core = 0;
        while (core < params.length && !sugar(m, core)) core++;
        return switch (simple(a)) {
            case "Inject" -> {
                int ci = callback(params);
                yield new Shape(params, 0, Math.max(ci, 0));
            }
            case "WrapMethod" -> new Shape(params, 0, Math.max(0, operationParam(params)));
            case "WrapOperation" -> {
                int op = operationParam(params);
                yield new Shape(params, op + 1, op < 0 ? 0 : core - op - 1);
            }
            case "ModifyArgs", "ModifyVariable", "ModifyConstant", "ModifyExpressionValue", "ModifyReturnValue" ->
                    new Shape(params, 1, Math.max(0, core - 1));
            case "ModifyArg" -> core <= 1 ? new Shape(params, 1, 0) : new Shape(params, operation, Math.max(0, core - operation));
            default -> operation < 0 ? new Shape(params, -1, 0) : new Shape(params, operation, Math.max(0, core - operation));
        };
    }

    static int callback(Type[] params) {
        for (int i = 0; i < params.length; i++) {
            if (params[i].getSort() == Type.OBJECT && params[i].getInternalName().startsWith(CALLBACK)) return i;
        }
        return -1;
    }

    static boolean returnable(Type callback) {
        return callback.getInternalName().endsWith("Returnable");
    }

    private static int operationParam(Type[] params) {
        for (int i = 0; i < params.length; i++) {
            if (params[i].getDescriptor().equals(EXTRAS + "injector/wrapoperation/Operation;")) return i;
        }
        return -1;
    }

    static List<AnnotationNode> parameter(MethodNode m, int index) {
        List<AnnotationNode> out = new ArrayList<>();
        // javac omits annotations of synthetic parameters, but handlers have none.
        if (m.visibleParameterAnnotations != null && index < m.visibleParameterAnnotations.length
                && m.visibleParameterAnnotations[index] != null) out.addAll(m.visibleParameterAnnotations[index]);
        if (m.invisibleParameterAnnotations != null && index < m.invisibleParameterAnnotations.length
                && m.invisibleParameterAnnotations[index] != null) out.addAll(m.invisibleParameterAnnotations[index]);
        return out;
    }

    /** Whether MixinExtras fills this parameter in by itself (@Local, @Share, @Cancellable). */
    static boolean sugar(MethodNode m, int index) {
        return parameter(m, index).stream().anyMatch(a -> a.desc.startsWith(EXTRAS + "sugar/"));
    }

    static boolean coerced(MethodNode m, int index) {
        return Verifier.find(parameter(m, index), MIXIN + "injection/Coerce;") != null;
    }

    // ---- hierarchy ----

    /**
     * The mod's classes with every mixin given its targets as extra supertypes, because a mixin's members are looked
     * up in the class it is merged into. Not a real class hierarchy; use it only to find members.
     */
    static Map<String, ClassInfo> merged(Collection<ClassNode> mixins, Map<String, ClassInfo> classes) {
        Map<String, ClassInfo> out = new HashMap<>();
        for (ClassNode m : mixins) {
            ClassInfo c = classes.get(m.name);
            if (c == null) continue;
            List<String> all = new ArrayList<>(targets(m));
            // The target comes first: a superclass may have a private member of the same name.
            if (c.superName != null) all.add(c.superName);
            all.addAll(c.interfaces);
            for (AnnotationNode i : interfaces(m)) all.add(((Type) Verifier.value(i, "iface")).getInternalName());
            ClassInfo n = new ClassInfo(c.name, c.access, all.get(0), all.subList(1, all.size()));
            n.methods.putAll(c.methods);
            n.fields.putAll(c.fields);
            out.put(n.name, n);
        }
        return out;
    }

    /** Adds "class.method(desc)" for everything a mixin puts into its targets that other code can call. */
    static void added(ClassNode c, Universe classes, Set<String> out) {
        Set<String> keys = new HashSet<>();
        List<String> prefixes = interfaces(c).stream().map(i -> (String) Verifier.value(i, "prefix")).toList();
        for (MethodNode m : c.methods) {
            if ((m.access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_PRIVATE)) != 0 && Verifier.annotations(m).stream().noneMatch(Mixins::accessor)) continue;
            if (m.name.startsWith("<") || Verifier.find(Verifier.annotations(m), MIXIN + "Shadow;") != null) continue;
            keys.add(m.name + m.desc);
            for (String p : prefixes) if (p != null && m.name.startsWith(p)) keys.add(m.name.substring(p.length()) + m.desc);
        }
        // Default methods come along with the interfaces a mixin implements.
        for (String i : c.interfaces) {
            for (String a : classes.ancestors(i)) {
                ClassInfo info = classes.get(a);
                if (info != null) info.methods.forEach((k, acc) -> {
                    if ((acc & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_STATIC)) == 0 && info.isInterface()) keys.add(k);
                });
            }
        }
        for (String t : targets(c)) for (String k : keys) out.add(t + "." + k);
    }

    /** The {@code @Interface} entries of {@code @Implements}. */
    static List<AnnotationNode> interfaces(ClassNode c) {
        AnnotationNode a = Verifier.find(Verifier.annotations(c.visibleAnnotations, c.invisibleAnnotations), MIXIN + "Implements;");
        List<AnnotationNode> out = new ArrayList<>();
        if (a != null) for (Object o : Verifier.list(Verifier.value(a, "value"))) out.add((AnnotationNode) o);
        return out;
    }

    // ---- configs and refmaps ----

    static JsonObject json(byte[] data) {
        return JsonParser.parseString(new String(data, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    /** The mixin classes a config lists, as internal names. */
    static List<String> listed(JsonObject config) {
        String pkg = config.has("package") ? config.get("package").getAsString().replace('.', '/') + "/" : "";
        List<String> out = new ArrayList<>();
        for (String side : List.of("mixins", "client", "server")) {
            if (config.get(side) instanceof JsonArray list) {
                for (JsonElement e : list) out.add(pkg + e.getAsString().replace('.', '/'));
            }
        }
        return out;
    }

    /**
     * Writes refmap entries straight into the annotations and drops the refmap from the config. Mixin does the same
     * lookup when it reads an annotation, so nothing changes at runtime, but later passes then see one spelling.
     */
    static void inlineRefmaps(Map<String, byte[]> files, Collection<String> configs) {
        for (String name : configs) {
            JsonObject config = json(files.get(name));
            String file = config.has("refmap") ? config.get("refmap").getAsString() : "mixin.refmap.json";
            byte[] data = files.get(file);
            if (data == null) continue;
            JsonElement mappings = json(data).get("mappings");
            if (!(mappings instanceof JsonObject byClass)) continue;
            for (String mixin : listed(config)) {
                byte[] bytes = files.get(mixin + ".class");
                if (bytes == null || !byClass.has(mixin)) continue;
                Map<String, String> refs = new LinkedHashMap<>();
                byClass.getAsJsonObject(mixin).entrySet().forEach(e -> refs.put(e.getKey(), e.getValue().getAsString()));
                files.put(mixin + ".class", edit(bytes, node -> inline(node, refs)));
            }
            config.remove("refmap");
            files.put(name, config.toString().getBytes(StandardCharsets.UTF_8));
        }
    }

    interface Edit {
        /** Returns whether anything changed. */
        boolean apply(ClassNode node);
    }

    static byte[] edit(byte[] bytes, Edit edit) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        if (!edit.apply(node)) return bytes;
        ClassWriter w = new ClassWriter(0);
        node.accept(w);
        return w.toByteArray();
    }

    private static boolean inline(ClassNode node, Map<String, String> refs) {
        AnnotationNode own = mixin(node);
        if (own != null) inline(own, refs);
        for (MethodNode m : node.methods) {
            for (AnnotationNode a : Verifier.annotations(m)) {
                if (accessor(a)) {
                    String name = accessed(m, a, List.of());
                    Object raw = Verifier.value(a, "value");
                    String key = raw instanceof String s && !s.isEmpty() ? s : name;
                    if (key != null) key = key.replaceAll("\\s", "");
                    if (refs.containsKey(key)) set(a, "value", refs.get(key));
                } else {
                    inline(a, refs);
                }
            }
        }
        return true;
    }

    private static void inline(AnnotationNode a, Map<String, String> refs) {
        if (a.values == null) return;
        for (int i = 0; i < a.values.size(); i += 2) {
            Object v = a.values.get(i + 1);
            boolean selector = List.of("method", "target", "targets", "field").contains(a.values.get(i));
            if (v instanceof AnnotationNode n) inline(n, refs);
            else if (v instanceof String s && selector) a.values.set(i + 1, refs.getOrDefault(s.replaceAll("\\s", ""), s));
            else if (v instanceof List<?> l) {
                List<Object> out = new ArrayList<>();
                for (Object o : l) {
                    if (o instanceof AnnotationNode n) inline(n, refs);
                    out.add(o instanceof String s && selector ? refs.getOrDefault(s.replaceAll("\\s", ""), s) : o);
                }
                a.values.set(i + 1, out);
            }
        }
    }
}
