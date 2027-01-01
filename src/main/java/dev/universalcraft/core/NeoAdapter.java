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
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Prepares NeoForge classes, still under Mojang names, for the bundled NeoForge API layer. */
final class NeoAdapter {
    private static final String CONSUMER = "Ljava/util/function/Consumer;";
    private static final String EVENT = "net/neoforged/bus/api/Event";
    private static final String LOADER = "net/neoforged/fml/loading/FMLLoader";
    private static final String GAME_RENDERER = "net/minecraft/client/renderer/GameRenderer";
    private static final String LEGACY_SHADER_FALLBACKS = "dev/universalcraft/shim/LegacyShaderFallbacks26";
    private static final Set<String> LEGACY_SHADER_GETTERS = Set.of(
            "getRendertypeEntityCutoutShader", "getRendertypeEntitySolidShader", "getParticleShader");
    /** Static in the loader of NeoForge 21.8 and older, instance methods of the same name and shape since. */
    private static final Set<String> ONCE_STATIC = Set.of("getDist", "getLoadingModList", "isProduction");

    /** Methods NeoForge adds to each game class, as "name(desc)". */
    private static final Map<String, Set<String>> HOOKS = read("neoforge-extensions.txt");
    /** Those of them that this mod's own mixins or shims call, so overriding them works. */
    private static final Map<String, Set<String>> CALLED = read("neoforge-hooks-called.txt");

    /** Mod ids to their @Mod classes, as Java names, and @EventBusSubscriber classes, for the bootstrap. */
    final Map<String, JsonArray> modClasses = new HashMap<>();
    final JsonArray subscribers = new JsonArray();

    private final Universe universe;
    private final Set<String> targetShaderGetters;
    private final Report report;

    private static Map<String, Set<String>> read(String file) {
        Map<String, Set<String>> out = new HashMap<>();
        try (BufferedReader in = new BufferedReader(new InputStreamReader(
                NeoAdapter.class.getResourceAsStream("/universalcraft/" + file), StandardCharsets.UTF_8))) {
            in.lines().filter(l -> !l.isBlank() && !l.startsWith("#")).forEach(l -> {
                int space = l.indexOf(' ');
                out.computeIfAbsent(l.substring(0, space), k -> new HashSet<>()).add(l.substring(space + 1));
            });
        } catch (IOException e) {
            throw new ExceptionInInitializerError(e);
        }
        return out;
    }

    NeoAdapter(Universe universe, Set<String> targetShaderGetters, Report report) {
        this.universe = universe;
        this.targetShaderGetters = targetShaderGetters;
        this.report = report;
    }

    byte[] adapt(byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        String name = node.name.replace('/', '.');
        for (AnnotationNode a : Verifier.annotations(node.visibleAnnotations, node.invisibleAnnotations)) {
            if (a.desc.equals("Lnet/neoforged/fml/common/Mod;")) {
                modClasses.computeIfAbsent((String) Verifier.value(a, "value"), k -> new JsonArray()).add(name);
            } else if (a.desc.equals("Lnet/neoforged/fml/common/EventBusSubscriber;")) {
                subscribers.add(subscriber(name, a));
            }
        }
        sides(node.visibleAnnotations);
        for (FieldNode f : node.fields) sides(f.visibleAnnotations);
        List<String> parents = universe.ancestors(node.name).stream().skip(1).toList();
        for (MethodNode m : node.methods) {
            sides(m.visibleAnnotations);
            hook(node.name, m, parents);
            boolean typed = false;
            for (AbstractInsnNode insn : m.instructions.toArray()) {
                if (insn instanceof MethodInsnNode call) {
                    if (call.getOpcode() == Opcodes.INVOKESTATIC && onceStatic(call.owner, call.name)) call.owner = "dev/universalcraft/neo/OldLoader";
                    else if (call.getOpcode() == Opcodes.INVOKESTATIC && legacyShaderGetter(call.owner, call.name, targetShaderGetters)) {
                        call.owner = LEGACY_SHADER_FALLBACKS;
                        call.itf = false;
                    }
                } else if (insn instanceof InvokeDynamicInsnNode indy) {
                    for (int i = 0; i < indy.bsmArgs.length; i++) {
                        if (indy.bsmArgs[i] instanceof Handle h && h.getTag() == Opcodes.H_INVOKESTATIC && onceStatic(h.getOwner(), h.getName())) {
                            indy.bsmArgs[i] = new Handle(h.getTag(), "dev/universalcraft/neo/OldLoader", h.getName(), h.getDesc(), false);
                        } else if (indy.bsmArgs[i] instanceof Handle h && h.getTag() == Opcodes.H_INVOKESTATIC
                                && legacyShaderGetter(h.getOwner(), h.getName(), targetShaderGetters)) {
                            indy.bsmArgs[i] = new Handle(h.getTag(), LEGACY_SHADER_FALLBACKS, h.getName(), h.getDesc(), false);
                        }
                    }
                    typed |= typeListener(m, indy);
                }
            }
            if (typed) m.maxStack++;
        }
        ForgeAdapter.sidedLambdas(node);
        ClassWriter w = new ClassWriter(0);
        node.accept(w);
        return w.toByteArray();
    }

    private static boolean onceStatic(String owner, String name) {
        return owner.equals(LOADER) && ONCE_STATIC.contains(name);
    }

    /** 26.4 replaced ShaderInstance with render pipelines and removed these optional compatibility fallbacks. */
    static boolean legacyShaderGetter(String owner, String name, Set<String> targetShaderGetters) {
        return owner.equals(GAME_RENDERER) && LEGACY_SHADER_GETTERS.contains(name)
                && !targetShaderGetters.contains(name);
    }

    private static void sides(List<AnnotationNode> annotations) {
        ForgeAdapter.sides(annotations, "Lnet/neoforged/api/distmarker/OnlyIn;");
    }

    private static JsonObject subscriber(String className, AnnotationNode a) {
        JsonObject out = new JsonObject();
        out.addProperty("class", className);
        if (Verifier.value(a, "modid") instanceof String id && !id.isEmpty()) out.addProperty("mod", id);
        JsonArray dists = new JsonArray();
        for (Object d : Verifier.list(Verifier.value(a, "value"))) dists.add(((String[]) d)[1]);
        out.add("sides", dists);
        return out;
    }

    /** NeoForge patches these onto game classes and calls them; Fabric never would. */
    private void hook(String owner, MethodNode m, List<String> parents) {
        if (m.name.startsWith("<") || (m.access & (Opcodes.ACC_STATIC | Opcodes.ACC_PRIVATE)) != 0) return;
        String key = m.name + m.desc;
        for (String p : parents) {
            if (!HOOKS.getOrDefault(p, Set.of()).contains(key)) continue;
            if (CALLED.getOrDefault(p, Set.of()).contains(key)) return;
            Universe.Found f = universe.inherited(owner, key);
            // A game method of the same shape will still be called.
            if (f.member() != null && f.member().owner().name.startsWith("net/minecraft/")) return;
            report.blockers.add(owner + "." + m.name + " overrides a NeoForge-only hook of " + p + " that Fabric never calls");
            return;
        }
    }

    /**
     * NeoForge finds a lambda listener's event type by inspecting JVM internals. The type is right here where the
     * lambda is made, so attach it, however far the lambda then travels before it reaches the bus.
     */
    private boolean typeListener(MethodNode m, InvokeDynamicInsnNode indy) {
        if (!indy.desc.endsWith(")" + CONSUMER) || indy.bsmArgs.length < 3 || !(indy.bsmArgs[2] instanceof Type t)
                || t.getSort() != Type.METHOD || t.getArgumentCount() != 1) return false;
        Type event = t.getArgumentTypes()[0];
        if (event.getSort() != Type.OBJECT || !isEventType(event.getInternalName(), universe)) return false;
        InsnList add = new InsnList();
        add.add(new LdcInsnNode(event));
        add.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "dev/universalcraft/forge/TypedListener", "of", "(" + CONSUMER + "Ljava/lang/Class;)" + CONSUMER, false));
        m.instructions.insert(indy, add);
        return true;
    }

    /** Missing NeoForge event classes get an Event stand-in later in the conversion pipeline. */
    static boolean isEventType(String name, Universe universe) {
        if (universe.ancestors(name).contains(EVENT)) return true;
        if (!name.startsWith("net/neoforged/")) return false;
        ClassInfo info = universe.get(name);
        // NeoForge has event subclasses such as CustomizeGuiOverlayEvent.DebugText. When the optional NeoForge jar
        // is absent, the nested class and its parent chain are both unknown, so recognize the enclosing event name.
        int nested = name.indexOf('$');
        if (nested >= 0 && name.substring(0, nested).endsWith("Event") && info == null) return true;
        if (!name.endsWith("Event")) return false;
        return info == null || EVENT.equals(info.superName) || info.interfaces.contains(EVENT)
                || (info.superName != null && universe.get(info.superName) == null);
    }
}
