package dev.universalcraft.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Prepares Forge classes, still under Forge's names, for the bundled Forge API layer. */
final class ForgeAdapter {
    private static final String BUS = "net/minecraftforge/eventbus/api/IEventBus";
    private static final String CONSUMER = "Ljava/util/function/Consumer;";
    private static final String MOD = "Lnet/minecraftforge/fml/common/Mod;";
    private static final String SUBSCRIBER = "Lnet/minecraftforge/fml/common/Mod$EventBusSubscriber;";
    private static final String ONLY_IN = "Lnet/minecraftforge/api/distmarker/OnlyIn;";
    private static final String ENVIRONMENT = "Lnet/fabricmc/api/Environment;";

    /** Hooks Forge patched into each game class, as "name(desc)". */
    private static final Map<String, Set<String>> HOOKS = new HashMap<>();
    /** Hooks UniversalCraft's layer adds to a game class and calls, for that class and those extending it. */
    private static final Map<String, Set<String>> CALLED = new HashMap<>();

    /** @Mod ids to their classes, and @Mod.EventBusSubscriber classes, for the bootstrap. */
    final Map<String, JsonArray> modClasses = new HashMap<>();
    final JsonArray subscribers = new JsonArray();
    /** mantle27: @ObjectHolder fields, filled by the layer after their registry's RegisterEvent (ForgeObjectHolders). */
    final JsonArray holders = new JsonArray();

    private final Universe universe;
    private final Report report;

    static {
        try (BufferedReader in = new BufferedReader(new InputStreamReader(
                ForgeAdapter.class.getResourceAsStream("/universalcraft/forge-extensions.txt"), StandardCharsets.UTF_8))) {
            in.lines().filter(l -> !l.isBlank()).forEach(l -> {
                int space = l.indexOf(' ');
                HOOKS.computeIfAbsent(l.substring(0, space), k -> new HashSet<>()).add(l.substring(space + 1));
            });
        } catch (IOException e) {
            throw new ExceptionInInitializerError(e);
        }
        try (BufferedReader in = new BufferedReader(new InputStreamReader(
                ForgeAdapter.class.getResourceAsStream("/universalcraft/forge-hooks-called.txt"), StandardCharsets.UTF_8))) {
            in.lines().filter(l -> !l.isBlank() && !l.startsWith("#")).forEach(l -> {
                int space = l.indexOf(' ');
                CALLED.computeIfAbsent(l.substring(0, space), k -> new HashSet<>()).add(l.substring(space + 1));
            });
        } catch (IOException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private static final String OLD_FIELDS = "dev/universalcraft/shim/OldItemFields";

    /**
     * breadth39: a search for the int field of Item that holds the stack size. Recognised by what it does with the
     * fields: it looks for ints and only reads, writes, names or opens them. Such a method gets the stand-in fields of
     * OldItemFields, which act on the item. Any other search of a game class stays a blocker.
     */
    static boolean stackSizeSearch(MethodNode m, MethodInsnNode search, Type of) {
        if (!search.name.equals("getDeclaredFields")
                || !of.getInternalName().equals("net/minecraft/world/item/Item") && !of.getInternalName().equals("net/minecraft/class_1792")) return false;
        boolean ints = false, reads = false;
        List<MethodInsnNode> accesses = new java.util.ArrayList<>();
        for (AbstractInsnNode i : m.instructions) {
            if (i instanceof org.objectweb.asm.tree.FieldInsnNode f && f.owner.equals("java/lang/Integer") && f.name.equals("TYPE")) ints = true;
            if (!(i instanceof MethodInsnNode c) || !c.owner.equals("java/lang/reflect/Field")) continue;
            if (!Set.of("getType", "getModifiers", "getName", "setAccessible", "getInt", "setInt").contains(c.name)) return false;
            if (c.name.equals("getInt") || c.name.equals("setInt")) accesses.add(c);
            reads |= c.name.equals("getInt");
        }
        if (!ints || !reads) return false;
        m.instructions.set(search, new MethodInsnNode(Opcodes.INVOKESTATIC, OLD_FIELDS, "declaredFields", "(Ljava/lang/Class;)[Ljava/lang/reflect/Field;", false));
        for (MethodInsnNode c : accesses) {
            m.instructions.set(c, new MethodInsnNode(Opcodes.INVOKESTATIC, OLD_FIELDS, c.name,
                    "(Ljava/lang/reflect/Field;" + c.desc.substring(1), false));
        }
        return true;
    }

    /** tinkers25: whether Forge added a method of this name and argument count to one of the classes. */
    static boolean extension(java.util.Collection<String> classes, String key) {
        int paren = key.indexOf('(');
        if (paren < 0) return false;
        String name = key.substring(0, paren + 1);
        int args = Type.getArgumentTypes(key.substring(paren)).length;
        for (String c : classes) {
            for (String hook : HOOKS.getOrDefault(c, Set.of())) {
                if (hook.startsWith(name) && Type.getArgumentTypes(hook.substring(paren)).length == args) return true;
            }
        }
        return false;
    }

    ForgeAdapter(Universe universe, Report report) {
        this.universe = universe;
        this.report = report;
    }

    byte[] adapt(byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        String name = node.name.replace('/', '.');
        for (AnnotationNode a : Verifier.annotations(node.visibleAnnotations, node.invisibleAnnotations)) {
            if (a.desc.equals(MOD)) modClasses.computeIfAbsent((String) Verifier.value(a, "value"), k -> new JsonArray()).add(name);
            else if (a.desc.equals(SUBSCRIBER)) subscribers.add(subscriber(name, a));
            else if (a.desc.equals("Lnet/minecraftforge/api/distmarker/OnlyIns;")) {
                report.blockers.add(name + " drops interfaces on one side (@OnlyIn with _interface), which is not supported");
            }
        }
        sides(node.visibleAnnotations);
        for (FieldNode f : node.fields) {
            sides(f.visibleAnnotations);
            holder(name, f);
        }
        List<String> parents = universe.ancestors(node.name).stream().skip(1).toList();
        for (MethodNode m : node.methods) {
            sides(m.visibleAnnotations);
            hook(name, node.name, m, parents);
            for (AbstractInsnNode insn : m.instructions.toArray()) {
                if (!(insn instanceof MethodInsnNode call)) continue;
                typeListener(name, m, call);
                // Named lookups are renamed with the code; a search by shape finds something else, or nothing.
                if (call.owner.equals("java/lang/Class") && call.name.matches("get(?:Declared)?(?:Fields|Methods|Constructors)")
                        && call.getPrevious() instanceof LdcInsnNode ldc && ldc.cst instanceof Type t && t.getClassName().startsWith("net.minecraft.")) {
                    if (stackSizeSearch(m, call, t)) continue;
                    report.blockers.add("searches the members of " + t.getClassName() + " by reflection (in " + name + "." + m.name + ")");
                }
            }
        }
        sidedLambdas(node);
        ClassWriter w = new ClassWriter(0);
        node.accept(w);
        return w.toByteArray();
    }

    /**
     * mantle27: Forge fills static @ObjectHolder fields with the registered object once its registry's RegisterEvent is
     * over, final ones included (by Unsafe). The field loses its final flag here so that the layer can set it plainly.
     */
    private void holder(String className, FieldNode f) {
        if (f.visibleAnnotations == null) return;
        for (AnnotationNode a : f.visibleAnnotations) {
            if (!a.desc.equals("Lnet/minecraftforge/registries/ObjectHolder;")) continue;
            if ((f.access & Opcodes.ACC_STATIC) == 0) {
                report.blockers.add("@ObjectHolder on the instance field " + className + "." + f.name + ", which Forge also refuses");
                return;
            }
            f.access &= ~Opcodes.ACC_FINAL;
            JsonObject o = new JsonObject();
            o.addProperty("class", className);
            o.addProperty("field", f.name);
            o.addProperty("registry", String.valueOf(Verifier.value(a, "registryName")));
            o.addProperty("value", String.valueOf(Verifier.value(a, "value")));
            holders.add(o);
        }
    }

    private static JsonObject subscriber(String className, AnnotationNode a) {
        JsonObject out = new JsonObject();
        out.addProperty("class", className);
        if (Verifier.value(a, "modid") instanceof String id) out.addProperty("mod", id);
        // Enum values in annotations are {type, constant} pairs.
        out.addProperty("bus", Verifier.value(a, "bus") instanceof String[] bus ? bus[1] : "FORGE");
        JsonArray dists = new JsonArray();
        for (Object d : Verifier.list(Verifier.value(a, "value"))) dists.add(((String[]) d)[1]);
        out.add("sides", dists);
        return out;
    }

    /**
     * A removed method takes its lambdas with it: NeoForge and Forge drop them too, and left behind they name classes the
     * side does not have, which fails the whole class when Java checks it. A lambda that kept code also uses stays.
     */
    static void sidedLambdas(ClassNode node) {
        Map<String, MethodNode> lambdas = new HashMap<>();
        for (MethodNode m : node.methods) {
            if ((m.access & Opcodes.ACC_SYNTHETIC) != 0 && m.name.startsWith("lambda$")) lambdas.put(m.name + m.desc, m);
        }
        if (lambdas.isEmpty()) return;
        Set<MethodNode> kept = new HashSet<>();
        Deque<MethodNode> left = new ArrayDeque<>();
        for (MethodNode m : node.methods) {
            if (!lambdas.containsValue(m) && environment(m) == null) left.add(m);
        }
        while (!left.isEmpty()) {
            for (MethodNode used : used(node, left.pop(), lambdas)) {
                if (kept.add(used)) left.add(used);
            }
        }
        for (MethodNode m : node.methods) {
            AnnotationNode side = environment(m);
            if (side != null && !lambdas.containsValue(m)) left.add(m);
        }
        while (!left.isEmpty()) {
            MethodNode from = left.pop();
            for (MethodNode used : used(node, from, lambdas)) {
                if (kept.contains(used) || environment(used) != null) continue;
                if (used.visibleAnnotations == null) used.visibleAnnotations = new java.util.ArrayList<>();
                used.visibleAnnotations.add(environment(from));
                left.add(used);
            }
        }
    }

    private static AnnotationNode environment(MethodNode m) {
        for (AnnotationNode a : Verifier.annotations(m.visibleAnnotations, m.invisibleAnnotations)) {
            if (a.desc.equals(ENVIRONMENT)) return a;
        }
        return null;
    }

    private static List<MethodNode> used(ClassNode node, MethodNode from, Map<String, MethodNode> lambdas) {
        List<MethodNode> out = new java.util.ArrayList<>();
        for (AbstractInsnNode insn : from.instructions) {
            if (!(insn instanceof InvokeDynamicInsnNode indy)) continue;
            for (Object arg : indy.bsmArgs) {
                if (arg instanceof Handle h && h.getOwner().equals(node.name) && lambdas.containsKey(h.getName() + h.getDesc())) {
                    out.add(lambdas.get(h.getName() + h.getDesc()));
                }
            }
        }
        return out;
    }

    /** Forge removes @OnlyIn members on the other side; Fabric Loader does the same for @Environment. */
    static void sides(List<AnnotationNode> annotations) {
        sides(annotations, ONLY_IN);
    }

    static void sides(List<AnnotationNode> annotations, String onlyIn) {
        if (annotations == null) return;
        for (AnnotationNode a : annotations) {
            if (!a.desc.equals(onlyIn) || !(Verifier.value(a, "value") instanceof String[] dist)) continue;
            a.desc = ENVIRONMENT;
            a.values = new java.util.ArrayList<>(List.of("value",
                    new String[]{"Lnet/fabricmc/api/EnvType;", dist[1].equals("CLIENT") ? "CLIENT" : "SERVER"}));
        }
    }

    /** Forge patches these onto vanilla classes and calls them; Fabric never would. */
    private void hook(String className, String owner, MethodNode m, List<String> parents) {
        if (m.name.startsWith("<") || (m.access & (Opcodes.ACC_STATIC | Opcodes.ACC_PRIVATE)) != 0) return;
        String key = m.name + m.desc;
        for (String p : parents) if (CALLED.getOrDefault(p, Set.of()).contains(key)) return;
        for (String p : parents) {
            if (!HOOKS.getOrDefault(p, Set.of()).contains(key)) continue;
            Universe.Found f = universe.inherited(owner, key);
            // A vanilla method of the same shape will still be called; one the layer's mixins add is not, unless listed above.
            if (f.member() != null && f.member().owner().name.startsWith("net/minecraft/")
                    && !ForgeLayerMixins.added(f.member().owner().name).contains(key)) return;
            report.blockers.add("overrides the Forge-only hook " + p + "." + key + ", which nothing calls (in " + className + ")");
            return;
        }
    }

    /** The instruction whose result a local variable holds, if it is only assigned once. */
    /** What was put into the variable that is loaded here: the store just before in the same branch, else the only one. */
    private static AbstractInsnNode assigned(MethodNode m, VarInsnNode load) {
        int var = load.var;
        Set<LabelNode> targets = new HashSet<>();
        for (AbstractInsnNode i : m.instructions) if (i instanceof JumpInsnNode jump) targets.add(jump.label);
        for (AbstractInsnNode i = load.getPrevious(); i != null && !(i instanceof JumpInsnNode) && !targets.contains(i); i = i.getPrevious()) {
            if (i instanceof VarInsnNode store && store.getOpcode() == Opcodes.ASTORE && store.var == var) return store.getPrevious();
        }
        AbstractInsnNode found = null;
        for (AbstractInsnNode i : m.instructions) {
            if (!(i instanceof VarInsnNode store) || store.getOpcode() != Opcodes.ASTORE || store.var != var) continue;
            if (found != null) return null;
            found = store.getPrevious();
        }
        return found;
    }

    /**
     * Forge finds a lambda listener's event type by inspecting JVM internals. The type is right here in the
     * bytecode, so attach it to the listener.
     */
    private void typeListener(String className, MethodNode m, MethodInsnNode call) {
        if (!call.owner.equals(BUS) || !(call.name.equals("addListener") || call.name.equals("addGenericListener"))) return;
        // Forge's overloads with an explicit event class end in (Class, Consumer) after the receiveCanceled flag.
        if (call.desc.endsWith("ZLjava/lang/Class;" + CONSUMER + ")V")) return;
        AbstractInsnNode prev = call.getPrevious();
        while (prev != null && prev.getOpcode() < 0) prev = prev.getPrevious();
        if (prev instanceof VarInsnNode load && load.getOpcode() == Opcodes.ALOAD) prev = assigned(m, load);
        if (prev instanceof MethodInsnNode ctor && ctor.name.equals("<init>")) return; // a real class declares its event type
        if (!(prev instanceof InvokeDynamicInsnNode indy) || indy.bsmArgs.length < 3 || !(indy.bsmArgs[2] instanceof Type t)
                || t.getSort() != Type.METHOD || t.getArgumentCount() != 1) {
            report.blockers.add("adds an event listener whose event type cannot be told from the code (in " + className + "." + m.name + ")");
            return;
        }
        m.instructions.insertBefore(call, new LdcInsnNode(t.getArgumentTypes()[0]));
        m.instructions.insertBefore(call, new MethodInsnNode(Opcodes.INVOKESTATIC, "dev/universalcraft/forge/TypedListener", "of",
                "(" + CONSUMER + "Ljava/lang/Class;)" + CONSUMER, false));
        m.maxStack++;
    }
}
