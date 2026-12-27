package dev.universalcraft.core;

import org.objectweb.asm.ConstantDynamic;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.util.List;

/**
 * Turns Java 9-21 class files into Java 8 ones (version 52), for Minecraft 1.12.2. Handled here, in the bytecode:
 * <ul>
 * <li>nestmates: the NestHost/NestMembers attributes go, and private members of nest classes become package-private
 *     (public in interfaces), since Java 8 needs bridge methods for what Java 11+ reaches directly;</li>
 * <li>calls and method handles to a class's own private methods via invokevirtual/invokeinterface become invokespecial;</li>
 * <li>string concatenation by invokedynamic becomes a StringBuilder chain;</li>
 * <li>records lose java/lang/Record and their Record attribute; their ObjectMethods bootstrap becomes a call to
 *     {@code dev/universalcraft/legacy/rt/Records} in UniversalCraft's 1.12.2 runtime;</li>
 * <li>pattern switches (SwitchBootstraps typeSwitch/enumSwitch) become calls to {@code .../rt/Switches};</li>
 * <li>sealed classes lose PermittedSubclasses (the JVM ignored nothing else about them).</li>
 * </ul>
 * Calls to JDK members that Java 8 lacks are not handled here but by the porter, which checks every reference against
 * Java 8's class library. What this cannot translate (condy, unknown bootstraps) is reported, never dropped.
 */
public final class Downlevel {
    static final String RT = "dev/universalcraft/legacy/rt/";

    private Downlevel() { }

    /**
     * Measures the pass on real jars (nested jars included): {@code Downlevel jars...}. Every class is down-levelled,
     * written, read back and each method checked by ASM's BasicVerifier (stack and local shapes; not type-level
     * frames, which need the game's class hierarchy).
     */
    public static void main(String[] args) throws java.io.IOException {
        java.util.Map<String, Integer> kinds = new java.util.TreeMap<>();
        int[] n = new int[3]; // classes, converted cleanly, failing verification
        for (String a : args) measure(java.nio.file.Files.readAllBytes(java.nio.file.Path.of(a)), kinds, n);
        System.out.println("classes: " + n[0] + ", without problems: " + n[1] + ", failing BasicVerifier: " + n[2]);
        kinds.forEach((k, v) -> System.out.println("  " + v + "\t" + k));
    }

    private static void measure(byte[] jar, java.util.Map<String, Integer> kinds, int[] n) throws java.io.IOException {
        for (var e : Game.unzip(jar).entrySet()) {
            if (e.getKey().endsWith(".jar")) { measure(e.getValue(), kinds, n); continue; }
            if (!e.getKey().endsWith(".class") || e.getKey().startsWith("META-INF/")) continue;
            ClassNode c = new ClassNode();
            new org.objectweb.asm.ClassReader(e.getValue()).accept(c, 0);
            List<String> problems = new java.util.ArrayList<>();
            apply(c, problems);
            n[0]++;
            if (problems.isEmpty()) n[1]++;
            for (String p : problems) kinds.merge(p.substring(p.indexOf(": ") + 2).replaceAll("\\$.*", ""), 1, Integer::sum);
            org.objectweb.asm.ClassWriter w = new org.objectweb.asm.ClassWriter(org.objectweb.asm.ClassWriter.COMPUTE_MAXS);
            c.accept(w);
            ClassNode back = new ClassNode();
            new org.objectweb.asm.ClassReader(w.toByteArray()).accept(back, 0);
            for (MethodNode m : back.methods) {
                if (m.instructions.size() == 0) continue;
                try {
                    new org.objectweb.asm.tree.analysis.Analyzer<>(new org.objectweb.asm.tree.analysis.BasicVerifier()).analyze(back.name, m);
                } catch (org.objectweb.asm.tree.analysis.AnalyzerException ex) {
                    n[2]++;
                    kinds.merge("BasicVerifier: " + ex.getMessage().replaceAll("\\d+", "#"), 1, Integer::sum);
                    break;
                }
            }
        }
    }

    public static void apply(ClassNode c, List<String> problems) {
        if ((c.version & 0xFFFF) <= Opcodes.V1_8) return;
        c.version = Opcodes.V1_8;
        boolean itf = (c.access & Opcodes.ACC_INTERFACE) != 0;
        if ("java/lang/Record".equals(c.superName)) c.superName = "java/lang/Object";
        c.access &= ~Opcodes.ACC_RECORD;
        c.recordComponents = null;
        c.permittedSubclasses = null;
        c.module = null;
        boolean nest = c.nestHostClass != null || c.nestMembers != null;
        c.nestHostClass = null;
        c.nestMembers = null;
        if (nest) {
            for (MethodNode m : c.methods) {
                if ((m.access & Opcodes.ACC_PRIVATE) != 0 && !m.name.startsWith("<")) {
                    m.access &= ~Opcodes.ACC_PRIVATE;
                    if (itf) m.access |= Opcodes.ACC_PUBLIC;
                }
            }
            for (FieldNode f : c.fields) {
                if ((f.access & Opcodes.ACC_PRIVATE) != 0) {
                    f.access &= ~Opcodes.ACC_PRIVATE;
                    if (itf) f.access |= Opcodes.ACC_PUBLIC;
                }
            }
        }
        for (MethodNode m : c.methods) {
            if (m.instructions == null) continue;
            for (AbstractInsnNode insn = m.instructions.getFirst(); insn != null; ) {
                AbstractInsnNode next = insn.getNext();
                if (insn instanceof MethodInsnNode mi) {
                    if (mi.getOpcode() == Opcodes.INVOKESPECIAL && mi.owner.equals("java/lang/Record") && mi.name.equals("<init>")) {
                        mi.owner = "java/lang/Object";
                    } else if ((mi.getOpcode() == Opcodes.INVOKEVIRTUAL || mi.getOpcode() == Opcodes.INVOKEINTERFACE)
                            && mi.owner.equals(c.name) && isPrivate(c, mi.name, mi.desc)) {
                        mi.setOpcode(Opcodes.INVOKESPECIAL);
                    }
                } else if (insn instanceof InvokeDynamicInsnNode id) {
                    InsnList repl = indy(c, m, id, problems);
                    if (repl != null) {
                        m.instructions.insert(id, repl);
                        m.instructions.remove(id);
                    } else {
                        fixHandles(c, id);
                    }
                } else if (insn instanceof LdcInsnNode ld && ld.cst instanceof ConstantDynamic) {
                    problems.add(c.name + "." + m.name + ": a dynamic constant (condy), which Java 8 lacks");
                }
                insn = next;
            }
        }
    }

    private static boolean isPrivate(ClassNode c, String name, String desc) {
        for (MethodNode m : c.methods) if (m.name.equals(name) && m.desc.equals(desc)) return (m.access & Opcodes.ACC_PRIVATE) != 0;
        return false;
    }

    /** Lambdas whose body is a private method of this class: Java 15+ javac names it with invokeVirtual. */
    private static void fixHandles(ClassNode c, InvokeDynamicInsnNode id) {
        for (int i = 0; i < id.bsmArgs.length; i++) {
            if (id.bsmArgs[i] instanceof Handle h && h.getOwner().equals(c.name)
                    && (h.getTag() == Opcodes.H_INVOKEVIRTUAL || h.getTag() == Opcodes.H_INVOKEINTERFACE)
                    && isPrivate(c, h.getName(), h.getDesc())) {
                id.bsmArgs[i] = new Handle(Opcodes.H_INVOKESPECIAL, h.getOwner(), h.getName(), h.getDesc(), h.isInterface());
            }
        }
    }

    private static InsnList indy(ClassNode c, MethodNode m, InvokeDynamicInsnNode id, List<String> problems) {
        String bsm = id.bsm.getOwner();
        switch (bsm) {
            case "java/lang/invoke/LambdaMetafactory":
                return null;
            case "java/lang/invoke/StringConcatFactory":
                return concat(m, id);
            case "java/lang/runtime/ObjectMethods": {
                // bsmArgs: the record class, "a;b", then one getter handle per component. The receiver(s) are on the stack.
                InsnList l = new InsnList();
                l.add(new LdcInsnNode(id.bsmArgs[0]));
                l.add(new LdcInsnNode(id.bsmArgs[1]));
                l.add(handles(id.bsmArgs, 2));
                String extra = "Ljava/lang/Class;Ljava/lang/String;[Ljava/lang/invoke/MethodHandle;";
                String desc = switch (id.name) {
                    case "toString" -> "(Ljava/lang/Object;" + extra + ")Ljava/lang/String;";
                    case "hashCode" -> "(Ljava/lang/Object;" + extra + ")I";
                    case "equals" -> "(Ljava/lang/Object;Ljava/lang/Object;" + extra + ")Z";
                    default -> null;
                };
                if (desc == null) break;
                l.add(new MethodInsnNode(Opcodes.INVOKESTATIC, RT + "Records", id.name, desc, false));
                return l;
            }
            case "java/lang/runtime/SwitchBootstraps": {
                // (target, restartIndex) on the stack; labels are Class, String, Integer or (for enumSwitch) String names.
                InsnList l = new InsnList();
                push(l, id.bsmArgs.length);
                l.add(new TypeInsnNode(Opcodes.ANEWARRAY, "java/lang/Object"));
                for (int i = 0; i < id.bsmArgs.length; i++) {
                    Object a = id.bsmArgs[i];
                    if (!(a instanceof Type || a instanceof String || a instanceof Integer)) {
                        problems.add(c.name + "." + m.name + ": a switch label of kind " + a.getClass().getSimpleName());
                        return null;
                    }
                    l.add(new InsnNode(Opcodes.DUP));
                    push(l, i);
                    l.add(new LdcInsnNode(a));
                    if (a instanceof Integer) l.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "java/lang/Integer", "valueOf", "(I)Ljava/lang/Integer;", false));
                    l.add(new InsnNode(Opcodes.AASTORE));
                }
                Type enumType = Type.getArgumentTypes(id.desc)[0];
                if (id.name.equals("enumSwitch")) l.add(new LdcInsnNode(enumType));
                String desc = id.name.equals("enumSwitch") ? "(Ljava/lang/Enum;I[Ljava/lang/Object;Ljava/lang/Class;)I"
                        : "(Ljava/lang/Object;I[Ljava/lang/Object;)I";
                if (!id.name.equals("typeSwitch") && !id.name.equals("enumSwitch")) break;
                l.add(new MethodInsnNode(Opcodes.INVOKESTATIC, RT + "Switches", id.name, desc, false));
                return l;
            }
            default:
                break;
        }
        problems.add(c.name + "." + m.name + ": invokedynamic with bootstrap " + bsm + "." + id.bsm.getName()
                + " has no Java 8 form here");
        return null;
    }

    private static InsnList handles(Object[] args, int from) {
        InsnList l = new InsnList();
        push(l, args.length - from);
        l.add(new TypeInsnNode(Opcodes.ANEWARRAY, "java/lang/invoke/MethodHandle"));
        for (int i = from; i < args.length; i++) {
            l.add(new InsnNode(Opcodes.DUP));
            push(l, i - from);
            l.add(new LdcInsnNode(args[i]));
            l.add(new InsnNode(Opcodes.AASTORE));
        }
        return l;
    }

    /** makeConcat / makeConcatWithConstants: store the arguments in fresh locals, then append them in order. */
    private static InsnList concat(MethodNode m, InvokeDynamicInsnNode id) {
        Type[] args = Type.getArgumentTypes(id.desc);
        String recipe;
        int constant = 1;
        if (id.bsm.getName().equals("makeConcatWithConstants")) {
            recipe = (String) id.bsmArgs[0];
        } else {
            recipe = "\u0001".repeat(args.length);
        }
        int[] slots = new int[args.length];
        InsnList l = new InsnList();
        for (int i = 0; i < args.length; i++) {
            slots[i] = m.maxLocals;
            m.maxLocals += args[i].getSize();
        }
        for (int i = args.length - 1; i >= 0; i--) l.add(new VarInsnNode(args[i].getOpcode(Opcodes.ISTORE), slots[i]));
        l.add(new TypeInsnNode(Opcodes.NEW, "java/lang/StringBuilder"));
        l.add(new InsnNode(Opcodes.DUP));
        l.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, "java/lang/StringBuilder", "<init>", "()V", false));
        int arg = 0;
        StringBuilder lit = new StringBuilder();
        for (int i = 0; i <= recipe.length(); i++) {
            char ch = i < recipe.length() ? recipe.charAt(i) : '\u0001';
            if (ch != '\u0001' && ch != '\u0002') { lit.append(ch); continue; }
            if (lit.length() > 0) { l.add(new LdcInsnNode(lit.toString())); l.add(append("Ljava/lang/String;")); lit.setLength(0); }
            if (i == recipe.length()) break;
            if (ch == '\u0002') {
                Object k = id.bsmArgs[constant++];
                l.add(new LdcInsnNode(k));
                l.add(append(k instanceof String ? "Ljava/lang/String;" : k instanceof Integer ? "I" : k instanceof Long ? "J"
                        : k instanceof Float ? "F" : k instanceof Double ? "D" : "Ljava/lang/Object;"));
                continue;
            }
            Type t = args[arg];
            l.add(new VarInsnNode(t.getOpcode(Opcodes.ILOAD), slots[arg++]));
            String d = switch (t.getSort()) {
                case Type.BOOLEAN -> "Z";
                case Type.CHAR -> "C";
                case Type.BYTE, Type.SHORT, Type.INT -> "I";
                case Type.LONG -> "J";
                case Type.FLOAT -> "F";
                case Type.DOUBLE -> "D";
                default -> t.getDescriptor().equals("Ljava/lang/String;") ? "Ljava/lang/String;"
                        : t.getDescriptor().equals("Ljava/lang/CharSequence;") ? "Ljava/lang/CharSequence;" : "Ljava/lang/Object;";
            };
            l.add(append(d));
        }
        l.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "java/lang/StringBuilder", "toString", "()Ljava/lang/String;", false));
        return l;
    }

    private static MethodInsnNode append(String d) {
        return new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "java/lang/StringBuilder", "append", "(" + d + ")Ljava/lang/StringBuilder;", false);
    }

    private static void push(InsnList l, int v) {
        if (v >= -1 && v <= 5) l.add(new InsnNode(Opcodes.ICONST_0 + v));
        else if (v <= Byte.MAX_VALUE) l.add(new IntInsnNode(Opcodes.BIPUSH, v));
        else l.add(new IntInsnNode(Opcodes.SIPUSH, v));
    }
}
