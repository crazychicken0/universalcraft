package dev.universalcraft.core;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Methods that take a data generator cannot run in a game: only data generation, which a developer starts to write a
 * mod's JSON files, ever makes one. NeoForge's generators do not exist where mods are converted to, and code naming them
 * fails to verify, so such methods get a body that throws. A mod's own subclass of a generator counts as one.
 */
final class DataGenParameters {
    private static final Pattern GENERATOR = Pattern.compile(
            "net/neoforged/neoforge/(?:client/model/generators|common/data|data)/.*"
            + "|net/minecraft/(?:client/data|data/recipes|data/loot|data/models|data/tags)/.*"
            + "|net/minecraft/data/(?:DataProvider|DataGenerator|PackOutput|CachedOutput)(?:\\$.*)?");

    private final Map<String, List<String>> parents = new HashMap<>();
    private final Map<String, Boolean> known = new HashMap<>();
    int stripped;

    /** @param classes every class of the mods converted together */
    DataGenParameters(Iterable<byte[]> classes) {
        for (byte[] bytes : classes) {
            ClassReader r = new ClassReader(bytes);
            String[] interfaces = r.getInterfaces();
            String[] up = new String[interfaces.length + 1];
            up[0] = r.getSuperName() == null ? "java/lang/Object" : r.getSuperName();
            System.arraycopy(interfaces, 0, up, 1, interfaces.length);
            parents.put(r.getClassName(), List.of(up));
        }
    }

    private boolean generator(String name) {
        if (GENERATOR.matcher(name).matches()) return true;
        List<String> up = parents.get(name);
        if (up == null) return false;
        Boolean before = known.get(name);
        if (before != null) return before;
        known.put(name, false);
        boolean found = false;
        for (String parent : up) found |= generator(parent);
        known.put(name, found);
        return found;
    }

    private boolean takesGenerator(String desc) {
        for (Type t : Type.getArgumentTypes(desc)) if (t.getSort() == Type.OBJECT && generator(t.getInternalName())) return true;
        return false;
    }

    byte[] strip(byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        // Mixins run inside the game's classes, so their handlers are judged like any other code by the mixin checks.
        if (node.invisibleAnnotations != null && node.invisibleAnnotations.stream().anyMatch(a -> a.desc.endsWith("/Mixin;"))) return bytes;
        boolean changed = false;
        for (MethodNode m : node.methods) {
            if (m.name.startsWith("<") || (m.access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_NATIVE)) != 0 || !takesGenerator(m.desc)) continue;
            DataGenOnly.throwing(node.name, m);
            stripped++;
            changed = true;
        }
        if (!changed) return bytes;
        ClassWriter w = new ClassWriter(0);
        node.accept(w);
        return w.toByteArray();
    }
}
