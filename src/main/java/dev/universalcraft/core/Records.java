package dev.universalcraft.core;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.AnalyzerException;
import org.objectweb.asm.tree.analysis.BasicInterpreter;
import org.objectweb.asm.tree.analysis.BasicValue;
import org.objectweb.asm.tree.analysis.Frame;

import java.util.List;
import java.util.Map;

/**
 * Game interfaces that became records. A mod class that implemented one no longer can, so it loses the interface, and
 * where the mod hands such an object to code that wants the record, a shim makes a record from it first.
 */
final class Records {
    /** The former interface, and the shim method that makes its record. */
    private static final Map<String, String> NOW = Map.of("net/minecraft/core/dispenser/BlockSource", "blockSource");
    private static final String SHIM = "dev/universalcraft/shim/Records50";

    private Records() {
    }

    static boolean translate(ClassNode node, Universe now, List<String> notes) {
        boolean changed = false;
        for (MethodNode m : node.methods) changed |= passed(node, m, now, notes);
        for (String gone : NOW.keySet()) {
            if (node.interfaces.remove(gone)) {
                notes.add(node.name + " cannot be a " + gone + " any more; the game gets a copy of it where it is passed");
                changed = true;
            }
        }
        return changed;
    }

    private static boolean passed(ClassNode node, MethodNode m, Universe now, List<String> notes) {
        boolean wanted = false;
        for (AbstractInsnNode i : m.instructions) {
            if (i instanceof MethodInsnNode call) {
                for (String gone : NOW.keySet()) wanted |= call.desc.contains("L" + gone + ";");
            }
        }
        if (!wanted) return false;
        Frame<BasicValue>[] frames;
        try {
            frames = new Analyzer<>(new Types()).analyze(node.name, m);
        } catch (AnalyzerException e) {
            notes.add("could not follow the objects in " + node.name + "." + m.name);
            return false;
        }
        AbstractInsnNode[] code = m.instructions.toArray();
        int free = m.maxLocals;
        boolean changed = false;
        for (int at = 0; at < code.length; at++) {
            if (!(code[at] instanceof MethodInsnNode call) || frames[at] == null) continue;
            Type[] args = Type.getArgumentTypes(call.desc);
            String[] make = new String[args.length];
            int first = -1;
            for (int k = 0; k < args.length; k++) {
                if (args[k].getSort() != Type.OBJECT || !NOW.containsKey(args[k].getInternalName())) continue;
                Type actual = frames[at].getStack(frames[at].getStackSize() - args.length + k).getType();
                String gone = args[k].getInternalName();
                if (actual == null || actual.getSort() != Type.OBJECT || actual.getInternalName().equals(gone)
                        || !now.ancestors(actual.getInternalName()).contains(gone)) continue;
                make[k] = gone;
                if (first < 0) first = k;
            }
            if (first < 0) continue;
            InsnList before = new InsnList();
            int[] slots = new int[args.length];
            for (int k = first; k < args.length; k++) {
                slots[k] = free;
                free += args[k].getSize();
            }
            for (int k = args.length - 1; k >= first; k--) before.add(new VarInsnNode(args[k].getOpcode(Opcodes.ISTORE), slots[k]));
            for (int k = first; k < args.length; k++) {
                before.add(new VarInsnNode(args[k].getOpcode(Opcodes.ILOAD), slots[k]));
                if (make[k] != null) {
                    before.add(new MethodInsnNode(Opcodes.INVOKESTATIC, SHIM, NOW.get(make[k]), "(Ljava/lang/Object;)L" + make[k] + ";", false));
                }
            }
            m.instructions.insertBefore(call, before);
            changed = true;
        }
        m.maxLocals = free;
        return changed;
    }

    /** Keeps the class of each object value, which the basic interpreter forgets. */
    private static final class Types extends BasicInterpreter {
        Types() {
            super(Opcodes.ASM9);
        }

        @Override
        public BasicValue newValue(Type type) {
            return type != null && type.getSort() == Type.OBJECT ? new BasicValue(type) : super.newValue(type);
        }

        @Override
        public BasicValue merge(BasicValue a, BasicValue b) {
            if (a.equals(b)) return a;
            return a.isReference() && b.isReference() ? BasicValue.REFERENCE_VALUE : BasicValue.UNINITIALIZED_VALUE;
        }
    }
}