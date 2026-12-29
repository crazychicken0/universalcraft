package dev.universalcraft.core;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;

/**
 * The game drops constants of its tag classes while the tags themselves stay in the data: a mod reading one gets the
 * tag key made from the id that the constant had in the version the mod was written for.
 */
final class GameTags {
    private static final String KEY = "Lnet/minecraft/tags/TagKey;";
    private static final String SHIM = "dev/universalcraft/shim/GameTags";
    private static final Map<String, String> REGISTRIES = Map.of("BlockTags", "block", "ItemTags", "item", "FluidTags", "fluid",
            "EntityTypeTags", "entity_type", "BiomeTags", "worldgen/biome", "DamageTypeTags", "damage_type",
            "EnchantmentTags", "enchantment", "StructureTags", "worldgen/structure");

    /** The old game's tag class by name; null when it cannot be had. */
    private final Function<String, ClassNode> old;
    private final Map<String, Map<String, String>> ids = new HashMap<>();
    /** Tags read this way, as "registry/namespace:path". */
    final Set<String> used = new TreeSet<>();

    GameTags(Function<String, ClassNode> old) {
        this.old = old;
    }

    static GameTags of(Game from) {
        Map<String, ClassNode> classes = new HashMap<>();
        return new GameTags(name -> {
            if (classes.isEmpty()) {
                try {
                    from.namedNodes(c -> {
                        if (c.name.startsWith("net/minecraft/tags/")) classes.put(c.name, c);
                    });
                } catch (java.io.IOException e) {
                    throw new java.io.UncheckedIOException(e);
                }
            }
            return classes.get(name);
        });
    }

    byte[] apply(byte[] bytes, Universe now) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;
        for (MethodNode m : node.methods) {
            for (AbstractInsnNode i : m.instructions.toArray()) {
                if (!(i instanceof FieldInsnNode f) || f.getOpcode() != Opcodes.GETSTATIC || !f.desc.equals(KEY)
                        || !f.owner.startsWith("net/minecraft/tags/") || !now.field(f.owner, f.name + ":" + f.desc).missing()) {
                    continue;
                }
                String registry = REGISTRIES.get(f.owner.substring(f.owner.lastIndexOf('/') + 1));
                String id = registry == null ? null : ids(f.owner).get(f.name);
                if (id == null) continue;
                String full = id.contains(":") ? id : "minecraft:" + id;
                InsnList code = new InsnList();
                code.add(new LdcInsnNode(registry));
                code.add(new LdcInsnNode(full));
                code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, SHIM, "of", "(Ljava/lang/String;Ljava/lang/String;)" + KEY));
                m.instructions.insert(i, code);
                m.instructions.remove(i);
                m.maxStack += 1;
                used.add(registry + "/" + full);
                changed = true;
            }
        }
        if (!changed) return bytes;
        ClassWriter w = new ClassWriter(0);
        node.accept(w);
        return w.toByteArray();
    }

    /** Field name to tag id, from how the class initializes its constants: a name, a call, the field. */
    private Map<String, String> ids(String owner) {
        return ids.computeIfAbsent(owner, k -> {
            Map<String, String> out = new HashMap<>();
            ClassNode c = old.apply(k);
            if (c == null) return out;
            for (MethodNode m : c.methods) {
                if (!m.name.equals("<clinit>")) continue;
                List<String> strings = new ArrayList<>();
                for (AbstractInsnNode i : m.instructions) {
                    if (i instanceof LdcInsnNode ldc && ldc.cst instanceof String s) strings.add(s);
                    if (i instanceof FieldInsnNode f && f.getOpcode() == Opcodes.PUTSTATIC) {
                        if (strings.size() == 1) out.put(f.name, strings.get(0));
                        strings.clear();
                    }
                }
            }
            return out;
        });
    }
}
