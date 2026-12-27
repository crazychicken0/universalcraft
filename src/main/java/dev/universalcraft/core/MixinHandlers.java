package dev.universalcraft.core;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.IincInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;

/**
 * Lets a handler written for a target method's old arguments serve its new ones, by hooking a generated method that
 * passes on what the old handler expects. An argument that no longer exists is only acceptable if the handler never
 * looks at it.
 */
final class MixinHandlers {
    private static final String UNIQUE = Mixins.MIXIN + "Unique;";

    /** What to pass for each captured old argument: "$n" for the n-th new one, a shim, or null for a dummy value. */
    record Plan(List<String> sources) {
        boolean unchanged() {
            for (int i = 0; i < sources.size(); i++) if (!("$" + i).equals(sources.get(i))) return false;
            return true;
        }
    }

    private MixinHandlers() { }

    /**
     * Matches old arguments to new ones, or returns null when that would be a guess.
     *
     * @param down the {@code adapt} rule's own answer, if there is one
     * @param used tells whether the handler reads the i-th old argument
     */
    static Plan plan(Type[] old, Type[] now, int captured, List<String> down, Function<Integer, Boolean> used) {
        List<String> out = new ArrayList<>();
        for (int i = 0; i < captured; i++) {
            if (i >= old.length) return null;
            String source = null;
            if (down != null) {
                source = down.get(i);
            } else {
                Type t = old[i];
                long before = Arrays.stream(old).filter(t::equals).count(), after = Arrays.stream(now).filter(t::equals).count();
                if (before == after) {
                    int nth = 0;
                    for (int k = 0; k < i; k++) if (old[k].equals(t)) nth++;
                    for (int k = 0; k < now.length; k++) if (now[k].equals(t) && nth-- == 0) source = "$" + k;
                }
                if (source == null && used.apply(i)) return null;
            }
            out.add(source);
        }
        return new Plan(out);
    }

    /** Whether the handler's code touches its parameter number {@code index}. */
    static boolean uses(MethodNode h, int index) {
        int slot = (h.access & Opcodes.ACC_STATIC) == 0 ? 1 : 0;
        Type[] params = Type.getArgumentTypes(h.desc);
        for (int i = 0; i < index; i++) slot += params[i].getSize();
        for (AbstractInsnNode i : h.instructions) {
            if (i instanceof VarInsnNode v && v.var == slot || i instanceof IincInsnNode n && n.var == slot) return true;
        }
        return false;
    }

    /**
     * Adds the forwarding handler to {@code c} and moves the injector's annotations to it. Returns null, leaving
     * everything as it was, when the handler has a shape this cannot reproduce.
     */
    static MethodNode forward(ClassNode c, MethodNode h, Mixins.Shape s, Plan plan, Type[] now, boolean all, Rules rules) {
        int take = all ? now.length : 0;
        for (String src : plan.sources) {
            if (src == null) continue;
            take = src.startsWith("$") ? Math.max(take, Integer.parseInt(src.substring(1)) + 1) : now.length;
        }
        int tail = s.first() + s.captured();
        List<Type> params = new ArrayList<>(List.of(s.params()).subList(0, s.first()));
        params.addAll(List.of(now).subList(0, take));
        params.addAll(List.of(s.params()).subList(tail, s.params().length));
        String signature = null;
        if (h.signature != null) {
            // MixinExtras reads the type of a LocalRef<T> from here.
            List<String> old = signature(h.signature);
            boolean needed = Arrays.stream(s.params()).anyMatch(t -> t.getDescriptor().startsWith(Mixins.EXTRAS + "sugar/ref/LocalRef"));
            if (old != null && old.size() == s.params().length + 1) {
                StringBuilder sb = new StringBuilder("(");
                old.subList(0, s.first()).forEach(sb::append);
                List.of(now).subList(0, take).forEach(t -> sb.append(t.getDescriptor()));
                old.subList(tail, s.params().length).forEach(sb::append);
                signature = sb.append(')').append(old.get(old.size() - 1)).toString();
            } else if (needed) {
                return null;
            }
        }
        boolean isStatic = (h.access & Opcodes.ACC_STATIC) != 0, itf = (c.access & Opcodes.ACC_INTERFACE) != 0;
        MethodNode w = new MethodNode(h.access, h.name + "$uc",
                Type.getMethodDescriptor(Type.getReturnType(h.desc), params.toArray(Type[]::new)), signature, null);
        int[] slots = new int[params.size()];
        int next = isStatic ? 0 : 1;
        for (int i = 0; i < slots.length; i++) {
            slots[i] = next;
            next += params.get(i).getSize();
        }
        w.maxLocals = next;
        // At most: the receiver, every argument of the handler (a dummy stands for one the new signature does not
        // give, and may take two slots) and, while a shim makes one of them, the values it is made from.
        w.maxStack = (isStatic ? 0 : 1) + (Type.getArgumentsAndReturnSizes(h.desc) >> 2) - 1 + next;
        if (!isStatic) w.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        for (int i = 0; i < s.first(); i++) load(w, params, slots, i);
        for (int i = 0; i < s.captured(); i++) {
            String src = plan.sources.get(i);
            if (src == null) {
                w.instructions.add(dummy(s.params()[s.first() + i]));
            } else if (src.startsWith("$")) {
                load(w, params, slots, s.first() + Integer.parseInt(src.substring(1)));
            } else {
                for (int k = 0; k < now.length; k++) load(w, params, slots, s.first() + k);
                w.instructions.add(rules.shimCall(src));
            }
        }
        for (int i = s.first() + take; i < params.size(); i++) load(w, params, slots, i);
        boolean nests = (c.version & 0xffff) >= Opcodes.V11;
        int op = isStatic ? Opcodes.INVOKESTATIC : !nests ? Opcodes.INVOKESPECIAL : itf ? Opcodes.INVOKEINTERFACE : Opcodes.INVOKEVIRTUAL;
        w.instructions.add(new MethodInsnNode(op, c.name, h.name, h.desc, itf));
        w.instructions.add(new InsnNode(Type.getReturnType(h.desc).getOpcode(Opcodes.IRETURN)));

        w.visibleAnnotations = h.visibleAnnotations;
        w.invisibleAnnotations = h.invisibleAnnotations;
        w.visibleParameterAnnotations = shift(h.visibleParameterAnnotations, s, take);
        w.invisibleParameterAnnotations = shift(h.invisibleParameterAnnotations, s, take);
        w.visibleAnnotableParameterCount = w.visibleParameterAnnotations == null ? 0 : params.size();
        w.invisibleAnnotableParameterCount = w.invisibleParameterAnnotations == null ? 0 : params.size();
        h.visibleAnnotations = new ArrayList<>(List.of(new AnnotationNode(UNIQUE)));
        h.invisibleAnnotations = null;
        h.visibleParameterAnnotations = h.invisibleParameterAnnotations = null;
        h.visibleAnnotableParameterCount = h.invisibleAnnotableParameterCount = 0;
        // Private and unique, so that Mixin renames it should another mod have used the same name.
        h.access = h.access & ~(Opcodes.ACC_PUBLIC | Opcodes.ACC_PROTECTED) | Opcodes.ACC_PRIVATE;
        c.methods.add(w);
        return w;
    }

    /**
     * For a handler that captures local variables which the target method now declares in another order, or between
     * others: adds a forwarding handler that captures the new locals {@code now} and passes on the ones the old handler
     * takes. Its parameters from {@code first} on are the captured locals; {@code from} says which new local each is.
     */
    static MethodNode relocal(ClassNode c, MethodNode h, int first, Type[] now, int[] from) {
        Type[] old = Type.getArgumentTypes(h.desc);
        List<Type> params = new ArrayList<>(List.of(old).subList(0, first));
        params.addAll(List.of(now));
        boolean isStatic = (h.access & Opcodes.ACC_STATIC) != 0, itf = (c.access & Opcodes.ACC_INTERFACE) != 0;
        MethodNode w = new MethodNode(h.access, h.name + "$locals",
                Type.getMethodDescriptor(Type.getReturnType(h.desc), params.toArray(Type[]::new)), null, null);
        int[] slots = new int[params.size()];
        int next = isStatic ? 0 : 1;
        for (int i = 0; i < slots.length; i++) {
            slots[i] = next;
            next += params.get(i).getSize();
        }
        w.maxLocals = next;
        w.maxStack = (isStatic ? 0 : 1) + (Type.getArgumentsAndReturnSizes(h.desc) >> 2);
        if (!isStatic) w.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        for (int i = 0; i < first; i++) load(w, params, slots, i);
        for (int i : from) load(w, params, slots, first + i);
        boolean nests = (c.version & 0xffff) >= Opcodes.V11;
        int op = isStatic ? Opcodes.INVOKESTATIC : !nests ? Opcodes.INVOKESPECIAL : itf ? Opcodes.INVOKEINTERFACE : Opcodes.INVOKEVIRTUAL;
        w.instructions.add(new MethodInsnNode(op, c.name, h.name, h.desc, itf));
        w.instructions.add(new InsnNode(Type.getReturnType(h.desc).getOpcode(Opcodes.IRETURN)));
        w.visibleAnnotations = h.visibleAnnotations;
        w.invisibleAnnotations = h.invisibleAnnotations;
        h.visibleAnnotations = new ArrayList<>(List.of(new AnnotationNode(UNIQUE)));
        h.invisibleAnnotations = null;
        h.access = h.access & ~(Opcodes.ACC_PUBLIC | Opcodes.ACC_PROTECTED) | Opcodes.ACC_PRIVATE;
        c.methods.add(w);
        return w;
    }

    private static void load(MethodNode w, List<Type> params, int[] slots, int i) {
        w.instructions.add(new VarInsnNode(params.get(i).getOpcode(Opcodes.ILOAD), slots[i]));
    }

    private static InsnNode dummy(Type t) {
        return new InsnNode(switch (t.getSort()) {
            case Type.LONG -> Opcodes.LCONST_0;
            case Type.FLOAT -> Opcodes.FCONST_0;
            case Type.DOUBLE -> Opcodes.DCONST_0;
            case Type.OBJECT, Type.ARRAY -> Opcodes.ACONST_NULL;
            default -> Opcodes.ICONST_0;
        });
    }

    @SuppressWarnings("unchecked")
    private static List<AnnotationNode>[] shift(List<AnnotationNode>[] old, Mixins.Shape s, int take) {
        if (old == null || old.length != s.params().length) return null;
        List<List<AnnotationNode>> out = new ArrayList<>(Arrays.asList(old).subList(0, s.first()));
        for (int i = 0; i < take; i++) out.add(null);
        out.addAll(Arrays.asList(old).subList(s.first() + s.captured(), old.length));
        return out.toArray(List[]::new);
    }

    /** Splits a generic method signature into its parameters followed by the return type; null if it has type variables. */
    static List<String> signature(String s) {
        if (!s.startsWith("(")) return null;
        List<String> out = new ArrayList<>();
        int i = 1;
        while (i < s.length()) {
            if (s.charAt(i) == ')') {
                i++;
                continue;
            }
            if (s.charAt(i) == '^') break;
            int start = i;
            while (s.charAt(i) == '[') i++;
            if (s.charAt(i) == 'L' || s.charAt(i) == 'T') {
                for (int depth = 0; s.charAt(i) != ';' || depth > 0; i++) {
                    if (s.charAt(i) == '<') depth++;
                    if (s.charAt(i) == '>') depth--;
                }
            }
            out.add(s.substring(start, ++i));
        }
        return out;
    }
}
