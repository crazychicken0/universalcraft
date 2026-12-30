package dev.universalcraft.core;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * What UniversalCraft's own Forge mixins add to game classes, such as BlockEntity.getCapability, read from the mixin
 * classes in this jar. Converted mods link against those additions at runtime, so the checker must see them too.
 * Only public methods that are not injectors, shadows or {@code @Unique} count, and the interfaces the mixins implement.
 */
final class ForgeLayerMixins {
    /** The Forge layer's mixin configs: its own, the render area's (NeoForge's model and light extensions), and the hooks
     * added for Tinkers' Construct (with those only 26.4 needs, present only in the 26.4 jar). A missing config is skipped. */
    private static final List<String> CONFIGS = List.of("/universalcraft.forge.mixins.json", "/universalcraft.render.mixins.json", "/universalcraft.forge50.mixins.json",
            "/universalcraft.tinkers4.mixins.json", "/universalcraft.tinkers4-26.mixins.json", "/universalcraft.tinkers5.mixins.json",
            "/universalcraft.client27.mixins.json", "/universalcraft.fluids26-26.mixins.json", "/universalcraft.tinkers13.mixins.json",
            "/universalcraft.hooks26.mixins.json", "/universalcraft.screens33.mixins.json",
            "/universalcraft.visual37.mixins.json", "/universalcraft.tinkers14.mixins.json", "/universalcraft.delight41.mixins.json",
            "/universalcraft.attachments.mixins.json");
    private static final Set<String> NOT_ADDED = Set.of("Lorg/spongepowered/asm/mixin/Shadow;", "Lorg/spongepowered/asm/mixin/Unique;",
            "Lorg/spongepowered/asm/mixin/Overwrite;", "Lorg/spongepowered/asm/mixin/injection/Inject;",
            "Lorg/spongepowered/asm/mixin/injection/Redirect;", "Lorg/spongepowered/asm/mixin/injection/ModifyArg;",
            "Lorg/spongepowered/asm/mixin/injection/ModifyArgs;", "Lorg/spongepowered/asm/mixin/injection/ModifyVariable;",
            "Lorg/spongepowered/asm/mixin/injection/ModifyConstant;", "Lorg/spongepowered/asm/mixin/gen/Accessor;",
            "Lorg/spongepowered/asm/mixin/gen/Invoker;");

    private record Addition(List<String> interfaces, Map<String, Integer> methods) { }

    private static Map<String, Addition> additions;

    private ForgeLayerMixins() { }

    /** The given game classes that the mixins change, as they look with the changes; other classes are not included. */
    static Map<String, ClassInfo> overlay(Map<String, ClassInfo> game) {
        Map<String, ClassInfo> out = new HashMap<>();
        for (var e : additions().entrySet()) {
            ClassInfo base = game.get(e.getKey());
            if (base == null) continue;
            Set<String> itfs = new LinkedHashSet<>(base.interfaces);
            itfs.addAll(e.getValue().interfaces());
            ClassInfo c = new ClassInfo(base.name, base.access, base.superName, List.copyOf(itfs));
            c.permitted.addAll(base.permitted);
            c.fields.putAll(base.fields);
            c.methods.putAll(base.methods);
            e.getValue().methods().forEach(c.methods::putIfAbsent);
            out.put(c.name, c);
        }
        return out;
    }

    /** "name(desc)" of the methods the mixins add to a game class. */
    static Set<String> added(String gameClass) {
        Addition a = additions().get(gameClass);
        return a == null ? Set.of() : a.methods().keySet();
    }

    private static synchronized Map<String, Addition> additions() {
        if (additions != null) return additions;
        additions = new HashMap<>();
        for (String config : CONFIGS) readConfig(config);
        return additions;
    }

    private static void readConfig(String file) {
        try (InputStream in = ForgeLayerMixins.class.getResourceAsStream(file)) {
            if (in == null) return;
            JsonObject config = Converter.json(in.readAllBytes());
            String pkg = config.get("package").getAsString().replace('.', '/') + "/";
            for (String side : List.of("mixins", "server", "client")) {
                if (!config.has(side)) continue;
                for (JsonElement m : config.getAsJsonArray(side)) read(pkg + m.getAsString().replace('.', '/'));
            }
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    private static void read(String mixin) throws IOException {
        byte[] bytes;
        try (InputStream in = ForgeLayerMixins.class.getResourceAsStream("/" + mixin + ".class")) {
            if (in == null) return;
            bytes = in.readAllBytes();
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, ClassReader.SKIP_CODE);
        List<String> targets = new ArrayList<>();
        for (AnnotationNode a : Verifier.annotations(node.visibleAnnotations, node.invisibleAnnotations)) {
            if (!a.desc.equals("Lorg/spongepowered/asm/mixin/Mixin;")) continue;
            for (Object v : Verifier.list(Verifier.value(a, "value"))) if (v instanceof Type t) targets.add(t.getInternalName());
            for (Object v : Verifier.list(Verifier.value(a, "targets"))) if (v instanceof String s) targets.add(s.replace('.', '/'));
        }
        Map<String, Integer> methods = new HashMap<>();
        for (MethodNode m : node.methods) {
            if ((m.access & Opcodes.ACC_PUBLIC) == 0 || (m.access & (Opcodes.ACC_SYNTHETIC | Opcodes.ACC_BRIDGE)) != 0 || m.name.startsWith("<")) continue;
            boolean special = false;
            for (AnnotationNode a : Verifier.annotations(m)) special |= NOT_ADDED.contains(a.desc);
            if (!special) methods.put(m.name + m.desc, m.access & ~Opcodes.ACC_ABSTRACT);
        }
        for (String t : targets) {
            Addition prev = additions.get(t);
            List<String> itfs = new ArrayList<>(node.interfaces);
            Map<String, Integer> all = new HashMap<>(methods);
            if (prev != null) {
                itfs.addAll(prev.interfaces());
                all.putAll(prev.methods());
            }
            additions.put(t, new Addition(itfs, all));
        }
    }
}
