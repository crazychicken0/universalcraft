package dev.universalcraft.core;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Adapts old custom particle render types to 26.4's final, data-only ParticleRenderType record. */
final class LegacyParticleRenderTypes {
    private static final String TYPE = "net/minecraft/client/particle/ParticleRenderType";
    private static final String PARTICLE = "net/minecraft/client/particle/Particle";
    private static final String SHIM = "dev/universalcraft/shim/ClientParticles";
    private static final String OLD_SHEET_SHIM = "dev/universalcraft/shim/ClientOldSheetParticle";
    private static final String OLD_GET_TYPE = "getRenderType()L" + TYPE + ";";
    private static final String NEW_GET_TYPE = "getGroup()L" + TYPE + ";";
    private static final String CONSTRUCTOR = "(Ljava/lang/String;Ljava/lang/String;)V";

    private LegacyParticleRenderTypes() { }

    static int adapt(Map<String, byte[]> classes, Universe target) {
        ClassInfo type = target.get(TYPE);
        if (type == null || (type.access & Opcodes.ACC_FINAL) == 0) return 0;
        ClassInfo particle = target.get(PARTICLE);
        boolean renameParticleMethod = particle != null && particle.methods.containsKey(NEW_GET_TYPE);
        Map<String, ClassInfo> own = Converter.infos(classes);
        Set<String> implementers = new HashSet<>();
        for (var entry : classes.entrySet()) {
            if (!entry.getKey().endsWith(".class")) continue;
            ClassNode node = read(entry.getValue());
            if (node.interfaces.contains(TYPE)) implementers.add(node.name);
        }
        if (implementers.isEmpty() && !renameParticleMethod) return 0;

        Set<String> constructed = new HashSet<>();
        for (var entry : classes.entrySet()) {
            if (!entry.getKey().endsWith(".class")) continue;
            ClassNode node = read(entry.getValue());
            for (MethodNode method : node.methods) for (var insn : method.instructions) {
                if (insn instanceof TypeInsnNode made && made.getOpcode() == Opcodes.NEW && implementers.contains(made.desc)) constructed.add(made.desc);
            }
        }
        Set<String> supported = new HashSet<>(constructed);
        for (var entry : classes.entrySet()) {
            if (!entry.getKey().endsWith(".class")) continue;
            ClassNode node = read(entry.getValue());
            for (MethodNode method : node.methods) for (var insn : method.instructions) {
                if (insn instanceof MethodInsnNode call && call.getOpcode() == Opcodes.INVOKESPECIAL
                        && call.name.equals("<init>") && supported.contains(call.owner) && !call.desc.equals("()V")) supported.remove(call.owner);
            }
        }

        int adapted = 0;
        for (var entry : classes.entrySet()) {
            if (!entry.getKey().endsWith(".class")) continue;
            ClassNode node = read(entry.getValue());
            boolean changed = implementers.contains(node.name) && node.interfaces.remove(TYPE);
            if (renameParticleMethod && isParticle(node.name, target, own)) {
                for (MethodNode method : node.methods) {
                    if (method.name.equals("getRenderType") && method.desc.equals("()L" + TYPE + ";")) {
                        method.name = "getGroup";
                        changed = true;
                    }
                }
            }
            for (MethodNode method : node.methods) {
                // A type that cannot become a plain record (it takes arguments, or is cached) stays the mod's own
                // class. Where it is handed on as the game's type, the game gets a stand-in.
                boolean returnsType = method.desc.endsWith(")L" + TYPE + ";");
                for (var insn : method.instructions.toArray()) {
                    boolean stored = insn instanceof FieldInsnNode put && put.desc.equals("L" + TYPE + ";")
                            && (put.getOpcode() == Opcodes.PUTFIELD || put.getOpcode() == Opcodes.PUTSTATIC);
                    if ((stored || returnsType && insn.getOpcode() == Opcodes.ARETURN)
                            && produces(previous(insn), implementers, supported)) {
                        method.instructions.insertBefore(insn, new MethodInsnNode(Opcodes.INVOKESTATIC, SHIM, "unsupportedType",
                                "(Ljava/lang/Object;)L" + TYPE + ";", false));
                        changed = true;
                    }
                }
                for (var insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                    if (insn instanceof TypeInsnNode made && made.getOpcode() == Opcodes.NEW && supported.contains(made.desc)) {
                        made.desc = TYPE;
                        changed = true;
                    } else if (insn instanceof MethodInsnNode call && call.getOpcode() == Opcodes.INVOKESPECIAL
                            && call.name.equals("<init>") && call.desc.equals("()V") && supported.contains(call.owner)) {
                        String old = call.owner;
                        String readable = old.replace('/', '_').replace('$', '_').toLowerCase(Locale.ROOT);
                        InsnList args = new InsnList();
                        args.add(new LdcInsnNode("universalcraft:legacy_particle_type/" + readable));
                        args.add(new LdcInsnNode("uc_" + Integer.toUnsignedString(old.hashCode(), 36)));
                        method.instructions.insertBefore(call, args);
                        call.owner = TYPE;
                        call.desc = CONSTRUCTOR;
                        changed = true;
                    }
                    if (renameParticleMethod && insn instanceof MethodInsnNode call && call.name.equals("getRenderType")
                            && call.desc.equals("()L" + TYPE + ";") && isParticle(call.owner, target, own)) {
                        call.name = "getGroup";
                        changed = true;
                    }
                }
            }
            if (changed) {
                // Replacing NEW/Ctor with two string constants increases the operand-stack
                // requirement in the caller; recompute max_stack after the rewrite.
                ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
                node.accept(writer);
                entry.setValue(writer.toByteArray());
                adapted++;
            }
        }
        return adapted;
    }

    private static AbstractInsnNode previous(AbstractInsnNode insn) {
        do { insn = insn.getPrevious(); } while (insn != null && insn.getOpcode() < 0);
        return insn;
    }

    /** Whether this instruction leaves one of the mod's remaining own render types on the stack. */
    private static boolean produces(AbstractInsnNode insn, Set<String> implementers, Set<String> replaced) {
        String desc = insn instanceof MethodInsnNode call ? call.desc.substring(call.desc.indexOf(')') + 1)
                : insn instanceof FieldInsnNode get && (get.getOpcode() == Opcodes.GETFIELD || get.getOpcode() == Opcodes.GETSTATIC) ? get.desc
                : null;
        if (desc == null || !desc.startsWith("L")) return false;
        String type = desc.substring(1, desc.length() - 1);
        return implementers.contains(type) && !replaced.contains(type);
    }

    private static boolean isParticle(String owner, Universe target, Map<String, ClassInfo> own) {
        if (owner.equals(OLD_SHEET_SHIM)) return false;
        List<String> ancestors = Names.ancestors(owner, name -> own.containsKey(name) ? own.get(name) : target.get(name));
        return ancestors.contains(PARTICLE) && !ancestors.contains(OLD_SHEET_SHIM);
    }

    private static ClassNode read(byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, ClassReader.SKIP_DEBUG);
        return node;
    }
}
