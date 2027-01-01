package dev.universalcraft.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;

/**
 * Forge mods of 1.12.2. Their code is not rewritten onto the current game member by member. Types a mod extends
 * (Block, Item, TileEntity...) become classes of ours that keep the old members under their SRG names and stand for one
 * game object each; types a mod only uses (ItemStack, World, block states...) become the game's own, and calls of their
 * old members go to static methods of ours. The class table is {@code universalcraft/forge112/classes.txt}. A reference
 * nothing answers is a blocker.
 */
final class Forge112 {
    private static final String LAYER = "dev/universalcraft/legacy/";
    private static final Set<String> OBJECT_METHODS = Set.of("<init>()V", "equals(Ljava/lang/Object;)Z", "hashCode()I",
            "toString()Ljava/lang/String;", "getClass()Ljava/lang/Class;", "clone()Ljava/lang/Object;", "notify()V", "notifyAll()V", "wait()V",
            "wait(J)V", "wait(JI)V", "finalize()V");

    /** Old class to new class; new game class to the class of static methods that answers its old members. */
    private final Map<String, String> classes = new HashMap<>();
    private final Map<String, String> shims = new HashMap<>();
    private final Function<String, ClassInfo> lookup;
    private final Map<String, ClassInfo> found = new HashMap<>();

    Forge112(List<String> table, Function<String, ClassInfo> lookup) {
        this.lookup = lookup;
        for (String line : table) {
            String[] p = line.strip().split("\\s+");
            if (p.length < 2 || p[0].startsWith("#")) continue;
            classes.put(p[0], p[1].startsWith("~") ? LAYER + p[1].substring(1) : p[1]);
            if (p.length > 2) shims.put(classes.get(p[0]), LAYER + p[2].substring(1));
        }
    }

    /** Whether this jar is a mod for Forge of 1.12.2 or older. */
    static boolean matches(Map<String, byte[]> files) {
        return files.containsKey("mcmod.info") && !files.containsKey("META-INF/mods.toml") && !files.containsKey("fabric.mod.json")
                && !files.containsKey("META-INF/neoforge.mods.toml");
    }

    /** Null when this build has no layer for old mods (only the 26.4 build does). */
    static Converter.Result convert(Converter converter, String fileName, byte[] input, Map<String, byte[]> files, boolean force) throws IOException {
        byte[] table = resource("universalcraft/forge112/classes.txt");
        if (table == null || resource(LAYER + "Legacy.class") == null) return null;
        Report report = new Report();
        report.title = fileName + ": Forge 1.12.2 -> Fabric " + converter.target.version;
        Map<String, ClassInfo> own = new HashMap<>();
        Function<String, ClassInfo> lookup = name -> {
            ClassInfo c = own.get(name);
            if (c == null) c = converter.target.classes.get(name);
            if (c == null && name.startsWith("dev/universalcraft/")) {
                byte[] b = resource(name + ".class");
                if (b != null) own.put(name, c = ClassInfo.read(b));
            }
            if (c == null) c = converter.provided.get(name);
            return c;
        };
        Forge112 layer = new Forge112(new String(table, StandardCharsets.UTF_8).lines().toList(), lookup);

        Map<String, byte[]> out = new LinkedHashMap<>();
        List<ClassNode> nodes = new ArrayList<>();
        List<String> mods = new ArrayList<>(), subscribers = new ArrayList<>();
        JsonObject mod = new JsonObject();
        for (var e : files.entrySet()) {
            if (!Converter.isClass(e.getKey())) continue;
            ClassNode node = layer.rename(e.getValue());
            own.put(node.name, ClassInfo.read(write(node)));
            nodes.add(node);
        }
        for (ClassNode node : nodes) {
            layer.rewrite(node);
            out.put(node.name + ".class", write(node));
            Map<String, Object> annotation = annotation(node, "L" + LAYER + "forge/fml/common/Mod;");
            if (annotation != null) {
                mods.add(node.name.replace('/', '.'));
                annotation.forEach((k, v) -> {
                    if (v instanceof String s && !mod.has(k)) mod.addProperty(k, s);
                });
            }
            if (annotation(node, "L" + LAYER + "forge/fml/common/Mod$EventBusSubscriber;") != null) subscribers.add(node.name.replace('/', '.'));
        }
        if (mods.isEmpty() || !mod.has("modid")) {
            report.blockers.add("no class annotated with @Mod was found");
            return new Converter.Result(null, report);
        }
        layer.check(nodes, report);

        Map<String, byte[]> assets = new LinkedHashMap<>(files);
        assets.keySet().removeIf(n -> Converter.isClass(n) || n.startsWith("META-INF/"));
        LegacyResources resources = new LegacyResources(t -> converter.target.hasResource("assets/minecraft/textures/" + t + ".png"));
        out.putAll(resources.convert(assets));
        ItemAtlas.convert(out, "1.12.2", converter.target.version);
        if (!resources.problems.isEmpty()) {
            report.warnings.add(resources.problems.size() + " asset files could not be translated, such as " + resources.problems.iterator().next());
        }
        LegacyRecipes recipes = new LegacyRecipes(p -> converter.target.hasResource("assets/minecraft/items/" + p + ".json"));
        out.putAll(recipes.convert(assets));
        recipes.problems.entrySet().stream().limit(10).forEach(e -> report.warnings.add("recipe not translated: " + e.getKey() + ": " + e.getValue()));
        if (recipes.problems.size() > 10) report.warnings.add(recipes.problems.size() + " recipes in all were not translated");
        report.warnings.add("loot tables and advancements of 1.12.2 are not translated yet");

        String id = mod.get("modid").getAsString();
        report.modId = id;
        report.modName = mod.has("name") ? mod.get("name").getAsString() : id;
        JsonObject meta = new JsonObject();
        meta.addProperty("schemaVersion", 1);
        meta.addProperty("id", id);
        meta.addProperty("version", mod.has("version") ? mod.get("version").getAsString() : "1");
        meta.addProperty("name", report.modName);
        meta.addProperty("environment", "*");
        JsonObject depends = new JsonObject();
        depends.addProperty("minecraft", converter.target.version);
        depends.addProperty("universalcraft", "*");
        meta.add("depends", depends);
        JsonObject legacy = new JsonObject();
        legacy.addProperty("id", id);
        JsonArray list = new JsonArray(), bus = new JsonArray();
        mods.forEach(list::add);
        subscribers.forEach(bus::add);
        legacy.add("mods", list);
        legacy.add("subscribers", bus);
        Converter.custom(meta).add("universalcraft:forge112", legacy);
        Converter.custom(meta).addProperty(Converter.MARKER, Converter.fingerprint(input, converter.target.version));
        out.put("fabric.mod.json", Converter.bytes(meta));
        if (!report.ok() && !force) return new Converter.Result(null, report);
        return new Converter.Result(Converter.zip(out), report);
    }

    private static byte[] resource(String path) {
        try (InputStream in = Forge112.class.getClassLoader().getResourceAsStream(path)) {
            return in == null ? null : in.readAllBytes();
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    private static byte[] write(ClassNode node) {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(w);
        return w.toByteArray();
    }

    /** Where a 1.12.2 class is now: by the table, Forge's own under the layer's package, a nested class with its outer one. */
    String map(String name) {
        String to = classes.get(name);
        if (to != null) return to;
        if (name.startsWith("net/minecraftforge/")) return LAYER + "forge/" + name.substring("net/minecraftforge/".length());
        int inner = name.lastIndexOf('$');
        if (inner > 0 && name.startsWith("net/minecraft/")) {
            String outer = classes.get(name.substring(0, inner));
            if (outer != null) return outer + name.substring(inner);
        }
        // Left as a name no class has, so that a same-named class of the current game is never linked by accident.
        if (name.startsWith("net/minecraft/")) return LAYER + "missing/" + name.substring("net/minecraft/".length());
        return name;
    }

    ClassNode rename(byte[] data) {
        ClassNode node = new ClassNode();
        new ClassReader(data).accept(new ClassRemapper(node, new Remapper() {
            @Override
            public String map(String name) {
                return Forge112.this.map(name);
            }
        }), 0);
        if ("net/minecraft/world/entity/Entity".equals(node.superName) && isTransientMount(node)) {
            // Keep Entity in all other descriptors, including the player and the world's entity queries.
            node.superName = LAYER + "LegacyMount";
            for (MethodNode method : node.methods) {
                if (!method.name.equals("<init>")) continue;
                for (AbstractInsnNode insn : method.instructions) {
                    if (insn instanceof MethodInsnNode call && call.getOpcode() == Opcodes.INVOKESPECIAL
                            && call.owner.equals("net/minecraft/world/entity/Entity") && call.name.equals("<init>")
                            && call.desc.equals("(Lnet/minecraft/world/level/Level;)V")) {
                        method.instructions.insertBefore(call, new LdcInsnNode(Type.getObjectType(node.name)));
                        call.owner = node.superName;
                        call.desc = "(Lnet/minecraft/world/level/Level;Ljava/lang/Class;)V";
                    }
                }
            }
        }
        return node;
    }

    /** Only rider anchors with their own cleanup and no persistent or synced data can use the invisible mount. */
    private static boolean isTransientMount(ClassNode node) {
        if ((node.access & (Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT)) != Opcodes.ACC_PUBLIC) return false;
        boolean constructor = false, offset = false, checksPassengers = false, discards = false;
        int emptyHooks = 0;
        for (MethodNode method : node.methods) {
            if ((method.access & Opcodes.ACC_STATIC) != 0) continue;
            boolean visible = (method.access & Opcodes.ACC_PUBLIC) != 0;
            switch (method.name + method.desc) {
                case "<init>(Lnet/minecraft/world/level/Level;)V" -> constructor = visible;
                case "func_70042_X()D" -> offset = visible;
                case "func_70071_h_()V" -> { return false; } // custom full tick
                case "func_70030_z()V" -> {
                    if (!visible) return false;
                    for (AbstractInsnNode insn : method.instructions) {
                        if (!(insn instanceof MethodInsnNode call) || !call.owner.equals(node.name)) continue;
                        checksPassengers |= call.name.equals("func_184207_aI") && call.desc.equals("()Z");
                        discards |= call.name.equals("func_70106_y") && call.desc.equals("()V");
                    }
                }
                case "func_70088_a()V", "func_70037_a(Lnet/minecraft/nbt/CompoundTag;)V",
                        "func_70014_b(Lnet/minecraft/nbt/CompoundTag;)V" -> {
                    for (AbstractInsnNode insn : method.instructions) {
                        if (insn.getOpcode() >= 0 && insn.getOpcode() != Opcodes.RETURN) return false;
                    }
                    emptyHooks++;
                }
            }
        }
        return constructor && offset && checksPassengers && discards && emptyHooks == 3;
    }

    private ClassInfo info(String name) {
        return lookup.apply(name);
    }

    /**
     * The static method of ours that answers {@code name} on {@code owner} or a class above it. For an instance member the
     * receiver is the first parameter, typed as the class whose shim has the method.
     */
    private Answer shim(String owner, String name, boolean instance, String desc) {
        Deque<String> queue = new ArrayDeque<>(List.of(owner));
        Set<String> seen = new HashSet<>();
        while (!queue.isEmpty()) {
            String c = queue.poll();
            if (!seen.add(c)) continue;
            // a holder of static fields (Blocks, Items...) answers for itself
            String shim = shims.getOrDefault(c, c.startsWith(LAYER + "game/") ? c : null);
            ClassInfo s = shim == null ? null : info(shim);
            if (s != null) {
                String wanted = instance ? "(L" + c + ";" + desc.substring(1) : desc;
                if (s.methods.containsKey(name + wanted)) return new Answer(shim, wanted, null);
                // a field may be typed narrower than its accessor, such as a bow among the items
                // the same goes for a method that hands back the object itself where Forge named an interface
                int result = wanted.indexOf(')') + 1;
                if (wanted.charAt(result) == 'L') {
                    for (String key : s.methods.keySet()) {
                        if (!key.startsWith(name + wanted.substring(0, result) + "L")) continue;
                        String type = wanted.substring(result + 1, wanted.length() - 1);
                        ClassInfo expected = info(type);
                        boolean isInterface = expected != null && (expected.access & Opcodes.ACC_INTERFACE) != 0;
                        return new Answer(shim, key.substring(name.length()), isInterface ? null : type);
                    }
                }
            }
            ClassInfo i = info(c);
            if (i == null) continue;
            if (i.superName != null) queue.add(i.superName);
            queue.addAll(i.interfaces);
        }
        return null;
    }

    /** A shim method, and the class its result must be cast to, if any. */
    private record Answer(String owner, String desc, String cast) { }
    private boolean isGame(String owner) {
        return owner.startsWith("net/minecraft/") || owner.startsWith("com/mojang/");
    }

    private boolean declares(String owner, String key, boolean method) {
        Deque<String> queue = new ArrayDeque<>(List.of(owner));
        Set<String> seen = new HashSet<>();
        // no library declares a member under an SRG id: Level is AutoCloseable, and that answers for none of its fields
        boolean obfuscated = key.startsWith("func_") || key.startsWith("field_");
        while (!queue.isEmpty()) {
            String c = queue.poll();
            if (!seen.add(c)) continue;
            if (c.equals("java/lang/Object")) {
                // every chain ends here; taking it for an unknown library class would let everything pass
                if (method && OBJECT_METHODS.contains(key)) return true;
                continue;
            }
            ClassInfo i = info(c);
            if (i == null) {
                if (obfuscated || c.startsWith("net/minecraft/") || c.startsWith("dev/universalcraft/")) continue;
                return true; // a library's or the JDK's class: not ours to judge
            }
            if ((method ? i.methods : i.fields).containsKey(key)) return true;
            if (i.superName != null) queue.add(i.superName);
            queue.addAll(i.interfaces);
        }
        return false;
    }

    /** Sends calls and field reads of old members on game types to the static methods that answer them. */
    void rewrite(ClassNode node) {
        for (MethodNode m : node.methods) {
            Deque<TypeInsnNode> created = new ArrayDeque<>();
            for (AbstractInsnNode insn : m.instructions.toArray()) {
                if (insn instanceof TypeInsnNode t && t.getOpcode() == Opcodes.NEW) {
                    created.push(t);
                } else if (insn instanceof MethodInsnNode call) {
                    if (call.name.equals("<init>")) {
                        TypeInsnNode made = !created.isEmpty() && created.peek().desc.equals(call.owner) ? created.pop() : null;
                        if (made == null || !shims.containsKey(call.owner)) continue;
                        String desc = call.desc.substring(0, call.desc.length() - 1) + "L" + call.owner + ";";
                        ClassInfo s = info(shims.get(call.owner));
                        if (s == null || !s.methods.containsKey("create" + desc)) continue;
                        AbstractInsnNode dup = made.getNext();
                        while (dup != null && dup.getOpcode() < 0) dup = dup.getNext();
                        if (dup == null || dup.getOpcode() != Opcodes.DUP) continue;
                        forgetUninitialized(m, made);
                        m.instructions.remove(dup);
                        m.instructions.remove(made);
                        call.setOpcode(Opcodes.INVOKESTATIC);
                        call.owner = shims.get(call.owner);
                        call.name = "create";
                        call.desc = desc;
                        continue;
                    }
                    Answer answer = shim(call.owner, call.name, call.getOpcode() != Opcodes.INVOKESTATIC, call.desc);
                    if (answer != null) {
                        call.setOpcode(Opcodes.INVOKESTATIC);
                        call.owner = answer.owner;
                        call.desc = answer.desc;
                        call.itf = false;
                        if (answer.cast != null) m.instructions.insert(call, new TypeInsnNode(Opcodes.CHECKCAST, answer.cast));
                    } else if (isGame(call.owner) && call.getOpcode() != Opcodes.INVOKESTATIC && call.getOpcode() != Opcodes.INVOKESPECIAL) {
                        ClassInfo i = info(call.owner);
                        if (i == null) continue;
                        // A class then may be an interface now, and the other way round.
                        call.itf = (i.access & Opcodes.ACC_INTERFACE) != 0;
                        call.setOpcode(call.itf ? Opcodes.INVOKEINTERFACE : Opcodes.INVOKEVIRTUAL);
                    }
                } else if (insn instanceof FieldInsnNode field) {
                    if (declares(field.owner, field.name + ":" + field.desc, false)) continue;
                    boolean get = field.getOpcode() == Opcodes.GETSTATIC || field.getOpcode() == Opcodes.GETFIELD;
                    boolean instance = field.getOpcode() == Opcodes.GETFIELD || field.getOpcode() == Opcodes.PUTFIELD;
                    String name = get ? field.name : field.name + "_set";
                    String desc = get ? "()" + field.desc : "(" + field.desc + ")V";
                    Answer answer = shim(field.owner, name, instance, desc);
                    if (answer == null) continue;
                    var call = new MethodInsnNode(Opcodes.INVOKESTATIC, answer.owner, name, answer.desc, false);
                    m.instructions.set(field, call);
                    if (answer.cast != null) m.instructions.insert(call, new TypeInsnNode(Opcodes.CHECKCAST, answer.cast));
                } else if (insn instanceof InvokeDynamicInsnNode indy) {
                    for (int i = 0; i < indy.bsmArgs.length; i++) {
                        if (!(indy.bsmArgs[i] instanceof Handle h) || h.getTag() == Opcodes.H_NEWINVOKESPECIAL) continue;
                        boolean isStatic = h.getTag() == Opcodes.H_INVOKESTATIC;
                        Answer answer = h.getDesc().charAt(0) != '(' ? null : shim(h.getOwner(), h.getName(), !isStatic, h.getDesc());
                        if (answer != null) indy.bsmArgs[i] = new Handle(Opcodes.H_INVOKESTATIC, answer.owner, h.getName(), answer.desc, false);
                    }
                }
            }
        }
    }

    /**
     * Stack map frames between a {@code new} and its constructor call list the object not yet built (twice, with the
     * copy), named by the label of the {@code new}: without it those entries have to go.
     */
    private static void forgetUninitialized(MethodNode m, TypeInsnNode made) {
        Set<Object> labels = new HashSet<>();
        for (AbstractInsnNode i = made.getPrevious(); i != null && i.getOpcode() < 0; i = i.getPrevious()) {
            if (i instanceof LabelNode label) labels.add(label);
        }
        for (AbstractInsnNode i : m.instructions) {
            if (i instanceof FrameNode frame && frame.stack != null) frame.stack.removeIf(labels::contains);
        }
    }

    /** Every reference into the game or the layer must lead somewhere. */
    void check(List<ClassNode> nodes, Report report) {
        Map<String, Integer> missing = new TreeMap<>();
        for (ClassNode node : nodes) {
            Set<String> here = new HashSet<>();
            if (info(node.superName) == null && (isGame(node.superName) || node.superName.startsWith("dev/universalcraft/"))) here.add("class " + node.superName);
            for (MethodNode m : node.methods) {
                for (AbstractInsnNode insn : m.instructions) {
                    String owner, key;
                    boolean method;
                    if (insn instanceof MethodInsnNode c) {
                        owner = c.owner;
                        key = c.name + c.desc;
                        method = true;
                    } else if (insn instanceof FieldInsnNode f) {
                        owner = f.owner;
                        key = f.name + ":" + f.desc;
                        method = false;
                    } else if (insn instanceof TypeInsnNode t && !t.desc.startsWith("[")) {
                        if (info(t.desc) == null && (isGame(t.desc) || t.desc.startsWith("dev/universalcraft/"))) here.add("class " + t.desc);
                        continue;
                    } else continue;
                    if (owner.startsWith("[")) continue;
                    if (!declares(owner, key, method)) here.add((method ? "method " : "field ") + owner + "." + key);
                }
            }
            here.forEach(h -> missing.merge(h, 1, Integer::sum));
        }
        missing.forEach((what, n) -> report.blockers.add("nothing answers " + what.replace(LAYER + "missing/", "net/minecraft/") + " (" + n + " classes)"));
    }

    private static Map<String, Object> annotation(ClassNode node, String desc) {
        for (List<AnnotationNode> list : java.util.Arrays.asList(node.visibleAnnotations, node.invisibleAnnotations)) {
            if (list == null) continue;
            for (AnnotationNode a : list) {
                if (!a.desc.equals(desc)) continue;
                Map<String, Object> out = new HashMap<>();
                if (a.values != null) for (int i = 0; i < a.values.size(); i += 2) out.put((String) a.values.get(i), a.values.get(i + 1));
                return out;
            }
        }
        return null;
    }
}
