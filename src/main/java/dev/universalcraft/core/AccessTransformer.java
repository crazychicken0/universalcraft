package dev.universalcraft.core;

import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Builds a Fabric access widener from Forge access transformers. Forge also ships a transformer of its own, which mods
 * silently rely on, so members a mod uses that are closed in the target game are opened too.
 */
final class AccessTransformer {
    private static final int VISIBILITY = Opcodes.ACC_PUBLIC | Opcodes.ACC_PROTECTED | Opcodes.ACC_PRIVATE;

    private final Game target;
    private final Set<String> lines = new TreeSet<>();
    /** Entries for things the target game does not have. */
    final Set<String> absent = new TreeSet<>();
    /** How many entries came from use rather than from a transformer file. */
    int implied;

    /** Private game methods the mods declare again: theirs only clash if something opens the game's. */
    private final Set<String> redeclared = new TreeSet<>();

    AccessTransformer(Game target) {
        this.target = target;
    }

    /** @param names from the transformer's names to the target's */
    void read(String text, Remapper names) {
        for (String raw : text.split("\\R")) {
            String line = raw.replaceAll("#.*", "").strip();
            if (line.isEmpty()) continue;
            String[] p = line.split("\\s+", 3);
            if (p.length < 2) continue;
            String named = p[1].replace('.', '/');
            String owner = names.mapType(named);
            ClassInfo info = target.classes.get(owner);
            if (info == null) {
                absent.add(line);
                continue;
            }
            boolean open = p[0].startsWith("public"), extend = p[0].startsWith("protected"), unfinal = p[0].endsWith("-f");
            if (p.length == 2) {
                if (open) type(info, false);
                if (unfinal || extend) type(info, true);
                continue;
            }
            String member = p[2].replace(" ", "");
            if (member.equals("*")) {
                info.fields.keySet().forEach(k -> field(info, k, open || extend, unfinal));
            } else if (member.equals("*()")) {
                info.methods.keySet().forEach(k -> method(info, k, open, extend || unfinal));
            } else if (member.contains("(")) {
                int paren = member.indexOf('(');
                String name = member.substring(0, paren), desc = member.substring(paren);
                String key = names.mapMethodName(named, name, desc) + names.mapMethodDesc(desc);
                if (info.methods.containsKey(key)) method(info, key, open, extend || unfinal);
                else absent.add(line);
            } else {
                // Transformers give no field type, so ask the mapping for each type the target's fields have.
                boolean found = false;
                for (String key : info.fields.keySet()) {
                    String name = key.substring(0, key.indexOf(':'));
                    if (!name.equals(names.mapFieldName(named, member, ""))) continue;
                    field(info, key, open || extend, unfinal);
                    found = true;
                }
                if (!found) absent.add(line);
            }
        }
    }

    private void type(ClassInfo c, boolean extend) {
        if (extend && (c.access & Opcodes.ACC_FINAL) == 0 && (c.access & Opcodes.ACC_PUBLIC) != 0) return;
        lines.add((extend ? "extendable" : "accessible") + "\tclass\t" + c.name);
    }

    private void method(ClassInfo c, String key, boolean accessible, boolean extendable) {
        String m = "\tmethod\t" + c.name + "\t" + key.substring(0, key.indexOf('(')) + "\t" + key.substring(key.indexOf('('));
        if (accessible) lines.add("accessible" + m);
        if (extendable) lines.add("extendable" + m);
    }

    private void field(ClassInfo c, String key, boolean accessible, boolean mutable) {
        String f = "\tfield\t" + c.name + "\t" + key.substring(0, key.indexOf(':')) + "\t" + key.substring(key.indexOf(':') + 1);
        if (accessible) lines.add("accessible" + f);
        if (mutable) lines.add("mutable" + f);
    }

    /** Opens the game members this class uses but could not reach. */
    void open(byte[] bytes, Universe now) {
        int before = lines.size();
        ClassNode node = new ClassNode();
        new org.objectweb.asm.ClassReader(bytes).accept(node, org.objectweb.asm.ClassReader.SKIP_DEBUG | org.objectweb.asm.ClassReader.SKIP_FRAMES);
        List<String> ancestors = now.ancestors(node.name);
        node.accept(new ClassRemapper(new ClassNode(), new Remapper() {
            @Override
            public String map(String name) {
                ClassInfo c = target.classes.get(name);
                if (c != null && (c.access & Opcodes.ACC_PUBLIC) == 0) type(c, false);
                return null;
            }
        }));
        ClassInfo sup = target.classes.get(node.superName);
        if (sup != null && (sup.access & Opcodes.ACC_FINAL) != 0) type(sup, true);
        for (MethodNode m : node.methods) {
            if (!m.name.startsWith("<") && (m.access & (Opcodes.ACC_STATIC | Opcodes.ACC_PRIVATE)) == 0) overriding(node, m.name + m.desc, now);
            for (AbstractInsnNode insn : m.instructions) {
                if (insn instanceof MethodInsnNode i) use(node.name, ancestors, i.owner, i.name + i.desc, true, false, now);
                else if (insn instanceof FieldInsnNode i) {
                    use(node.name, ancestors, i.owner, i.name + ":" + i.desc, false,
                            i.getOpcode() == Opcodes.PUTFIELD || i.getOpcode() == Opcodes.PUTSTATIC, now);
                } else if (insn instanceof InvokeDynamicInsnNode i) {
                    for (Object arg : i.bsmArgs) {
                        if (!(arg instanceof Handle h)) continue;
                        boolean method = h.getTag() > Opcodes.H_PUTSTATIC;
                        use(node.name, ancestors, h.getOwner(), h.getName() + (method ? "" : ":") + h.getDesc(), method, false, now);
                    }
                }
            }
        }
        implied += lines.size() - before;
    }

    private void use(String user, List<String> ancestors, String owner, String key, boolean method, boolean write, Universe now) {
        if (owner.startsWith("[")) return;
        Universe.Found f = method ? now.method(owner, key) : now.field(owner, key);
        if (f.member() == null || !target.classes.containsKey(f.member().owner().name)) return;
        ClassInfo declared = f.member().owner();
        int access = f.member().access();
        // A protected instance member may only be reached through the using class or its subclasses.
        boolean reachable = (access & Opcodes.ACC_PUBLIC) != 0 || (access & Opcodes.ACC_PROTECTED) != 0 && ancestors.contains(declared.name)
                && ((access & Opcodes.ACC_STATIC) != 0 || key.startsWith("<init>") || now.ancestors(owner).contains(user) || owner.equals(declared.name) && method);
        if (method) {
            if (!reachable) method(declared, key, true, false);
        } else {
            boolean fixed = write && (access & Opcodes.ACC_FINAL) != 0;
            if (!reachable || fixed) field(declared, key, !reachable, fixed);
        }
    }

    private void overriding(ClassNode node, String key, Universe now) {
        for (String a : now.ancestors(node.name).stream().skip(1).toList()) {
            ClassInfo c = target.classes.get(a);
            Integer access = c == null ? null : c.methods.get(key);
            if (access == null || (access & Opcodes.ACC_STATIC) != 0) continue;
            if ((access & Opcodes.ACC_PRIVATE) != 0) {
                // Same name by chance, unless a transformer or a use opens it (settle).
                int paren = key.indexOf('(');
                redeclared.add("\tmethod\t" + a + "\t" + key.substring(0, paren) + "\t" + key.substring(paren));
                continue;
            }
            if ((access & (Opcodes.ACC_PUBLIC | Opcodes.ACC_PROTECTED)) == 0 || (access & Opcodes.ACC_FINAL) != 0) method(c, key, false, true);
        }
    }

    /** Fabric makes a private method it opens final, so one a mod overrides has to be extendable as well. */
    private void settle() {
        for (String m : redeclared) if (lines.contains("accessible" + m)) lines.add("extendable" + m);
    }

    boolean isEmpty() {
        return lines.isEmpty();
    }

    String widener() {
        settle();
        return "accessWidener\tv2\t" + (target.named ? "official" : "intermediary") + "\n" + String.join("\n", lines) + "\n";
    }

    /** The target game as it will look with the widener applied. */
    Map<String, ClassInfo> widened() {
        settle();
        Map<String, ClassInfo> out = new HashMap<>(target.classes);
        for (String line : lines) {
            String[] p = line.split("\t");
            ClassInfo c = out.get(p[2]);
            if (c == target.classes.get(p[2])) {
                ClassInfo copy = new ClassInfo(c.name, c.access, c.superName, c.interfaces);
                copy.methods.putAll(c.methods);
                copy.fields.putAll(c.fields);
                out.put(c.name, c = copy);
            }
            boolean extend = p[0].equals("extendable");
            if (p[1].equals("class")) {
                ClassInfo copy = new ClassInfo(c.name, (c.access | Opcodes.ACC_PUBLIC) & (extend ? ~Opcodes.ACC_FINAL : ~0), c.superName, c.interfaces);
                copy.methods.putAll(c.methods);
                copy.fields.putAll(c.fields);
                out.put(c.name, copy);
            } else if (p[1].equals("method")) {
                c.methods.computeIfPresent(p[3] + p[4], (k, a) -> !extend ? a & ~VISIBILITY | Opcodes.ACC_PUBLIC | ((a & Opcodes.ACC_PRIVATE) != 0 ? Opcodes.ACC_FINAL : 0)
                        : ((a & Opcodes.ACC_PUBLIC) != 0 ? a : a & ~VISIBILITY | Opcodes.ACC_PROTECTED) & ~Opcodes.ACC_FINAL);
            } else {
                c.fields.computeIfPresent(p[3] + ":" + p[4], (k, a) -> p[0].equals("mutable") ? a & ~Opcodes.ACC_FINAL : a & ~VISIBILITY | Opcodes.ACC_PUBLIC);
            }
        }
        return out;
    }
}
