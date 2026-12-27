package dev.universalcraft.core;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.AnalyzerException;
import org.objectweb.asm.tree.analysis.BasicInterpreter;
import org.objectweb.asm.tree.analysis.BasicValue;
import org.objectweb.asm.tree.analysis.Frame;

import java.util.ArrayList;
import java.util.List;

/**
 * Works out which local variables exist at an instruction. Mixin selects locals by position among those of one type,
 * so a hook that captures locals is only safe if the two versions agree here. Both versions go through this same
 * analysis; it is not meant to reproduce Mixin's own view exactly.
 */
final class MixinLocals {
    private static final Type NULL = Type.getObjectType("null");

    private MixinLocals() { }

    /** Descriptors of the locals after the method's own arguments, in slot order, or null if the analysis failed. */
    static List<String> at(String owner, MethodNode m, AbstractInsnNode insn) {
        return at(owner, m, insn, true);
    }

    static List<String> at(String owner, MethodNode m, AbstractInsnNode insn, boolean skipArgs) {
        Frame<BasicValue> f;
        try {
            f = new Analyzer<>(new Types()).analyze(owner, m)[m.instructions.indexOf(insn)];
        } catch (AnalyzerException | RuntimeException e) {
            return null;
        }
        if (f == null) return null;
        int first = (m.access & Opcodes.ACC_STATIC) == 0 ? 1 : 0;
        if (skipArgs) for (Type t : Type.getArgumentTypes(m.desc)) first += t.getSize();
        List<String> out = new ArrayList<>();
        for (int i = first; i < f.getLocals(); i++) {
            Type t = f.getLocal(i).getType();
            if (t != null && !t.equals(NULL)) out.add(t.getDescriptor());
        }
        return out;
    }

    /** Remembers exact reference types, which the plain interpreter reduces to Object. */
    private static final class Types extends BasicInterpreter {
        Types() {
            super(Opcodes.ASM9);
        }

        @Override
        public BasicValue newValue(Type t) {
            if (t == null) return BasicValue.UNINITIALIZED_VALUE;
            return t.getSort() == Type.VOID ? null : t.getSort() >= Type.ARRAY ? new BasicValue(t)
                    : t.getSort() < Type.INT ? new BasicValue(Type.INT_TYPE) : super.newValue(t);
        }

        @Override
        public BasicValue binaryOperation(AbstractInsnNode insn, BasicValue a, BasicValue b) throws AnalyzerException {
            if (insn.getOpcode() == Opcodes.AALOAD && a.getType() != null && a.getType().getSort() == Type.ARRAY) {
                return newValue(Type.getType(a.getType().getDescriptor().substring(1)));
            }
            return super.binaryOperation(insn, a, b);
        }

        @Override
        public BasicValue merge(BasicValue a, BasicValue b) {
            if (a.equals(b)) return a;
            if (!a.isReference() || !b.isReference()) return BasicValue.UNINITIALIZED_VALUE;
            if (NULL.equals(a.getType())) return b;
            if (NULL.equals(b.getType())) return a;
            return BasicValue.REFERENCE_VALUE;
        }
    }
}
