package dev.universalcraft.core;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.util.ArrayList;
import java.util.List;

/** Finds the instructions an {@code @At} or {@code @Constant} selects, following Mixin's own InjectionPoint classes. */
final class MixinPoints {
    /** The instructions matched before {@code ordinal} is applied, or null for kinds that are not modelled. */
    record Found(List<AbstractInsnNode> all, int ordinal) {
        /** How many injection points remain once the ordinal picks one. */
        int count() {
            return ordinal < 0 ? all.size() : ordinal < all.size() ? 1 : 0;
        }

        List<AbstractInsnNode> chosen() {
            return ordinal < 0 ? all : ordinal < all.size() ? List.of(all.get(ordinal)) : List.of();
        }
    }

    private MixinPoints() { }

    static String kind(AnnotationNode at) {
        return at.desc.endsWith("/Constant;") ? "CONSTANT"
                : String.valueOf(Verifier.value(at, "value")).replaceFirst(":(ONE|ALL|FIRST|LAST|DEFAULT)$", "");
    }

    /** The {@code target} string, or null when absent or given in a form that names nothing (dynamic selectors). */
    static String target(AnnotationNode at) {
        Object t = Verifier.value(at, "target");
        return t instanceof String s && !s.isBlank() && !MixinSelector.dynamic(s) ? s : null;
    }

    static Found find(MethodNode m, AnnotationNode at) {
        return find(m, at, target(at) == null ? null : MixinSelector.parse(target(at)));
    }

    /** As {@link #find(MethodNode, AnnotationNode)} but with another target than the annotation's own. */
    static Found find(MethodNode m, AnnotationNode at, MixinSelector target) {
        int ordinal = Verifier.value(at, "ordinal") instanceof Integer i ? i : -1;
        Object op = Verifier.value(at, "opcode");
        int opcode = op instanceof Integer i ? i : -1;
        String kind = kind(at);
        List<AbstractInsnNode> out = new ArrayList<>();
        switch (kind) {
            case "INVOKE", "INVOKE_ASSIGN", "INVOKE_STRING", "FIELD" -> {
                if (target == null) return null;
                int limit = target.max() < 0 ? Integer.MAX_VALUE : target.max();
                for (AbstractInsnNode i : m.instructions) {
                    boolean hit = kind.equals("FIELD")
                            ? i instanceof FieldInsnNode f && (opcode < 0 || f.getOpcode() == opcode) && target.matches(f.owner, f.name, f.desc)
                            : i instanceof MethodInsnNode c && target.matches(c.owner, c.name, c.desc);
                    if (kind.equals("INVOKE_ASSIGN") && hit && ((MethodInsnNode) i).desc.endsWith("V")) continue;
                    if (hit && out.size() < limit) out.add(i);
                }
            }
            case "NEW" -> {
                String type = target == null ? argument(at, "class") : target.newType();
                String ctor = target == null || target.desc() == null || target.isField() ? null
                        : target.desc().substring(0, target.desc().indexOf(')') + 1) + "V";
                for (AbstractInsnNode i : m.instructions) {
                    if (i instanceof TypeInsnNode t && t.getOpcode() == Opcodes.NEW && (type == null || t.desc.equals(type.replace('.', '/')))
                            && (ctor == null || ctor.equals(constructor(t)))) out.add(i);
                }
            }
            case "RETURN" -> {
                for (AbstractInsnNode i : m.instructions) if (isReturn(i)) out.add(i);
            }
            case "TAIL" -> {
                AbstractInsnNode last = null;
                for (AbstractInsnNode i : m.instructions) if (isReturn(i)) last = i;
                if (last != null) out.add(last);
            }
            case "HEAD", "CTOR_HEAD" -> {
                for (AbstractInsnNode i : m.instructions) {
                    if (i.getOpcode() < 0) continue;
                    out.add(i);
                    break;
                }
            }
            case "JUMP" -> {
                for (AbstractInsnNode i : m.instructions) {
                    if (i instanceof JumpInsnNode && (opcode < 0 || i.getOpcode() == opcode)) out.add(i);
                }
            }
            case "CONSTANT" -> {
                for (AbstractInsnNode i : m.instructions) {
                    Object v = constant(i);
                    Boolean hit = v == null ? Boolean.FALSE : wants(at, v);
                    if (hit == null) return null;
                    if (hit) out.add(i);
                }
            }
            default -> {
                return null;
            }
        }
        return new Found(out, ordinal);
    }

    private static boolean isReturn(AbstractInsnNode i) {
        return i.getOpcode() >= Opcodes.IRETURN && i.getOpcode() <= Opcodes.RETURN;
    }

    /** Where the hook ends up, given the instruction that matched: INVOKE_ASSIGN and shifts move it. */
    static AbstractInsnNode place(AbstractInsnNode i, AnnotationNode at) {
        if (kind(at).equals("INVOKE_ASSIGN")) {
            i = i.getNext();
            while (i.getNext() != null && i.getOpcode() < 0) i = i.getNext();
            if (i instanceof VarInsnNode && i.getOpcode() >= Opcodes.ISTORE && i.getNext() != null) i = i.getNext();
        }
        if (Verifier.value(at, "shift") instanceof String[] shift) {
            int by = shift[1].equals("AFTER") ? 1 : shift[1].equals("BEFORE") ? -1
                    : Verifier.value(at, "by") instanceof Integer n ? n : 0;
            for (; by > 0 && i.getNext() != null; by--) i = i.getNext();
            for (; by < 0 && i.getPrevious() != null; by++) i = i.getPrevious();
        }
        return i;
    }

    /** The descriptor of the constructor call belonging to a NEW. */
    static String constructor(TypeInsnNode created) {
        int depth = 1;
        for (AbstractInsnNode i = created.getNext(); i != null; i = i.getNext()) {
            if (i instanceof TypeInsnNode t && t.getOpcode() == Opcodes.NEW) depth++;
            else if (i instanceof MethodInsnNode c && c.getOpcode() == Opcodes.INVOKESPECIAL && c.name.equals("<init>") && --depth == 0) {
                return c.owner.equals(created.desc) ? c.desc : null;
            }
        }
        return null;
    }

    private static final Object NULL = new Object();

    private static Object constant(AbstractInsnNode i) {
        int op = i.getOpcode();
        if (i instanceof LdcInsnNode l) return l.cst;
        if (i instanceof IntInsnNode n && op != Opcodes.NEWARRAY) return n.operand;
        if (i instanceof TypeInsnNode t && op >= Opcodes.CHECKCAST) return Type.getObjectType(t.desc);
        if (!(i instanceof InsnNode)) return null;
        if (op == Opcodes.ACONST_NULL) return NULL;
        if (op >= Opcodes.ICONST_M1 && op <= Opcodes.ICONST_5) return op - Opcodes.ICONST_0;
        if (op == Opcodes.LCONST_0 || op == Opcodes.LCONST_1) return (long) (op - Opcodes.LCONST_0);
        if (op >= Opcodes.FCONST_0 && op <= Opcodes.FCONST_2) return (float) (op - Opcodes.FCONST_0);
        if (op == Opcodes.DCONST_0 || op == Opcodes.DCONST_1) return (double) (op - Opcodes.DCONST_0);
        return null;
    }

    /** Null when the annotation relies on something not modelled: implicit types or zero comparisons. */
    private static Boolean wants(AnnotationNode at, Object v) {
        if (at.desc.endsWith("/Constant;")) {
            if (Verifier.value(at, "expandZeroConditions") != null) return null;
            for (String k : List.of("intValue", "floatValue", "longValue", "doubleValue", "stringValue", "classValue")) {
                Object want = Verifier.value(at, k);
                if (want != null) return want.equals(v);
            }
            return Verifier.value(at, "nullValue") != null ? v == NULL : null;
        }
        if (argument(at, "expandZeroConditions") != null) return null;
        for (String k : List.of("intValue", "floatValue", "longValue", "doubleValue", "stringValue", "classValue")) {
            String want = argument(at, k);
            if (want == null) continue;
            try {
                return switch (k) {
                    case "intValue" -> v.equals(Integer.valueOf(want));
                    case "floatValue" -> v.equals(Float.valueOf(want));
                    case "longValue" -> v.equals(Long.valueOf(want));
                    case "doubleValue" -> v.equals(Double.valueOf(want));
                    case "stringValue" -> v.equals(want);
                    default -> v instanceof Type t && t.getSort() == Type.OBJECT && t.getInternalName().equals(want.replace('.', '/'));
                };
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return argument(at, "nullValue") != null ? v == NULL : null;
    }

    /** One of an {@code @At}'s {@code args = "key=value"} entries. */
    static String argument(AnnotationNode at, String key) {
        for (Object o : Verifier.list(Verifier.value(at, "args"))) {
            if (o instanceof String s && s.startsWith(key + "=")) return s.substring(key.length() + 1);
        }
        return null;
    }
}
