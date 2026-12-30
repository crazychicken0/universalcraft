package dev.universalcraft.core;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.AnalyzerException;
import org.objectweb.asm.tree.analysis.BasicInterpreter;
import org.objectweb.asm.tree.analysis.BasicValue;
import org.objectweb.asm.tree.analysis.Frame;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Authlib made {@code GameProfile} a final record in 1.21.9. Mod classes that extended it can no longer load, so
 * {@link #reparent} moves their superclass to {@code dev/universalcraft/shim/OldGameProfile} (before member rules run,
 * so {@code super.getId()} stays on the shim), and {@link #adaptUses} converts instances back to the record where
 * bytecode passes, stores, returns or casts them as {@code GameProfile}.
 */
final class GameProfiles {
    static final String PROFILE = "com/mojang/authlib/GameProfile";
    static final String PROFILE_DESC = "L" + PROFILE + ";";
    static final String PROFILE_ARRAY_DESC = "[" + PROFILE_DESC;
    static final String SHIM = "dev/universalcraft/shim/OldGameProfile";
    static final String CONVERT = "toGameProfile";
    static final String CONVERT_DESC = "(Ljava/lang/Object;)" + PROFILE_DESC;

    private GameProfiles() { }

    /** Moves every class extending {@code GameProfile} (directly or transitively) onto {@link #SHIM}. */
    static Set<String> reparent(Collection<Map<String, byte[]>> jars) {
        Map<String, String> supers = new HashMap<>();
        for (Map<String, byte[]> files : jars) {
            files.forEach((name, data) -> {
                if (!Converter.isClass(name)) return;
                ClassInfo info = ClassInfo.read(data);
                if (info.superName != null) supers.put(info.name, info.superName);
            });
        }
        Set<String> subclasses = new HashSet<>();
        boolean added = true;
        while (added) {
            added = false;
            for (var e : supers.entrySet()) {
                if (subclasses.contains(e.getKey())) continue;
                if (PROFILE.equals(e.getValue()) || subclasses.contains(e.getValue())) {
                    subclasses.add(e.getKey());
                    added = true;
                }
            }
        }
        if (subclasses.isEmpty()) return subclasses;
        for (Map<String, byte[]> files : jars) {
            files.replaceAll((name, data) -> {
                if (!Converter.isClass(name)) return data;
                String internal = name.substring(0, name.length() - ".class".length());
                if (!subclasses.contains(internal)) return data;
                return reparentClass(data);
            });
        }
        return subclasses;
    }

    private static byte[] reparentClass(byte[] bytes) {
        ClassWriter w = new ClassWriter(0);
        new ClassReader(bytes).accept(new ClassVisitor(Opcodes.ASM9, w) {
            @Override
            public void visit(int version, int access, String name, String signature, String superName, String[] interfaces) {
                if (PROFILE.equals(superName)) {
                    superName = SHIM;
                    if (signature != null) signature = signature.replace(PROFILE_DESC, "L" + SHIM + ";");
                }
                super.visit(version, access, name, signature, superName, interfaces);
            }

            @Override
            public MethodVisitor visitMethod(int access, String name, String desc, String signature, String[] exceptions) {
                MethodVisitor mv = super.visitMethod(access, name, desc, signature, exceptions);
                return new MethodVisitor(Opcodes.ASM9, mv) {
                    private int fresh;

                    @Override
                    public void visitTypeInsn(int opcode, String type) {
                        if (opcode == Opcodes.NEW && PROFILE.equals(type)) fresh++;
                        super.visitTypeInsn(opcode, type);
                    }

                    @Override
                    public void visitMethodInsn(int opcode, String owner, String mname, String mdesc, boolean itf) {
                        if (opcode == Opcodes.INVOKESPECIAL && PROFILE.equals(owner)) {
                            if ("<init>".equals(mname) && fresh > 0) fresh--;
                            else owner = SHIM;
                        }
                        super.visitMethodInsn(opcode, owner, mname, mdesc, itf);
                    }
                };
            }
        }, 0);
        return w.toByteArray();
    }

    /** Converts values of the reparented subclasses (or {@link #SHIM}) where code expects {@code GameProfile}. */
    static void adaptUses(Collection<Map<String, byte[]>> jars, Set<String> subclasses, Report report) {
        if (subclasses.isEmpty()) return;
        Set<String> adapted = new HashSet<>(subclasses);
        adapted.add(SHIM);
        for (Map<String, byte[]> files : jars) {
            files.replaceAll((name, data) -> Converter.isClass(name) ? adaptClass(data, adapted, report) : data);
        }
    }

    static byte[] adaptClass(byte[] bytes, Set<String> adapted, Report report) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;
        for (MethodNode m : node.methods) changed |= adaptMethod(node, m, adapted, report);
        if (!changed) return bytes;
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(w);
        return w.toByteArray();
    }

    private static boolean mayUseProfile(MethodNode m) {
        if (Type.getReturnType(m.desc).getDescriptor().equals(PROFILE_DESC)) return true;
        for (AbstractInsnNode i : m.instructions) {
            if (i instanceof MethodInsnNode c && c.desc.contains(PROFILE_DESC)) return true;
            if (i instanceof FieldInsnNode f && PROFILE_DESC.equals(f.desc)
                    && (f.getOpcode() == Opcodes.PUTFIELD || f.getOpcode() == Opcodes.PUTSTATIC)) return true;
            if (i instanceof TypeInsnNode t && t.getOpcode() == Opcodes.CHECKCAST && PROFILE.equals(t.desc)) return true;
            if (i.getOpcode() == Opcodes.AASTORE) return true;
        }
        return false;
    }

    private static boolean isAdapted(BasicValue value, Set<String> adapted) {
        if (value == null) return false;
        Type type = value.getType();
        return type != null && type.getSort() == Type.OBJECT && adapted.contains(type.getInternalName());
    }

    private static MethodInsnNode convertCall() {
        return new MethodInsnNode(Opcodes.INVOKESTATIC, SHIM, CONVERT, CONVERT_DESC, false);
    }

    private static boolean adaptMethod(ClassNode node, MethodNode m, Set<String> adapted, Report report) {
        if ((m.access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_NATIVE)) != 0 || !mayUseProfile(m)) return false;
        Frame<BasicValue>[] frames;
        try {
            frames = new Analyzer<>(new Types()).analyze(node.name, m);
        } catch (AnalyzerException e) {
            if (report != null) report.warnings.add("could not follow GameProfile values in " + node.name + "." + m.name);
            return false;
        }
        AbstractInsnNode[] code = m.instructions.toArray();
        int free = m.maxLocals;
        boolean changed = false;
        boolean returnsProfile = Type.getReturnType(m.desc).getDescriptor().equals(PROFILE_DESC);
        for (int at = 0; at < code.length; at++) {
            Frame<BasicValue> frame = frames[at];
            if (frame == null) continue;
            AbstractInsnNode insn = code[at];
            if (insn instanceof MethodInsnNode call && call.desc.contains(PROFILE_DESC)) {
                Type[] args = Type.getArgumentTypes(call.desc);
                boolean[] convert = new boolean[args.length];
                int first = -1;
                for (int k = 0; k < args.length; k++) {
                    if (args[k].getSort() != Type.OBJECT || !PROFILE.equals(args[k].getInternalName())) continue;
                    int slot = frame.getStackSize() - args.length + k;
                    if (slot < 0 || !isAdapted(frame.getStack(slot), adapted)) continue;
                    convert[k] = true;
                    if (first < 0) first = k;
                }
                if (first < 0) continue;
                InsnList before = new InsnList();
                int[] locals = new int[args.length];
                for (int k = first; k < args.length; k++) {
                    locals[k] = free;
                    free += args[k].getSize();
                }
                for (int k = args.length - 1; k >= first; k--) {
                    before.add(new VarInsnNode(args[k].getOpcode(Opcodes.ISTORE), locals[k]));
                }
                for (int k = first; k < args.length; k++) {
                    before.add(new VarInsnNode(args[k].getOpcode(Opcodes.ILOAD), locals[k]));
                    if (convert[k]) before.add(convertCall());
                }
                m.instructions.insertBefore(call, before);
                changed = true;
            } else if (insn instanceof FieldInsnNode f && PROFILE_DESC.equals(f.desc)
                    && (f.getOpcode() == Opcodes.PUTFIELD || f.getOpcode() == Opcodes.PUTSTATIC)) {
                if (frame.getStackSize() >= 1 && isAdapted(frame.getStack(frame.getStackSize() - 1), adapted)) {
                    m.instructions.insertBefore(f, convertCall());
                    changed = true;
                }
            } else if (insn.getOpcode() == Opcodes.ARETURN && returnsProfile) {
                if (frame.getStackSize() >= 1 && isAdapted(frame.getStack(frame.getStackSize() - 1), adapted)) {
                    m.instructions.insertBefore(insn, convertCall());
                    changed = true;
                }
            } else if (insn instanceof TypeInsnNode t && t.getOpcode() == Opcodes.CHECKCAST && PROFILE.equals(t.desc)) {
                if (frame.getStackSize() >= 1 && isAdapted(frame.getStack(frame.getStackSize() - 1), adapted)) {
                    m.instructions.set(t, convertCall());
                    changed = true;
                }
            } else if (insn.getOpcode() == Opcodes.AASTORE && frame.getStackSize() >= 3) {
                Type arrayType = frame.getStack(frame.getStackSize() - 3).getType();
                if (arrayType != null && PROFILE_ARRAY_DESC.equals(arrayType.getDescriptor())
                        && isAdapted(frame.getStack(frame.getStackSize() - 1), adapted)) {
                    m.instructions.insertBefore(insn, convertCall());
                    changed = true;
                }
            }
        }
        m.maxLocals = free;
        return changed;
    }

    /** Keeps the class name of each reference value, which the basic interpreter forgets. */
    private static final class Types extends BasicInterpreter {
        Types() {
            super(Opcodes.ASM9);
        }

        @Override
        public BasicValue newValue(Type type) {
            if (type == null) return super.newValue(null);
            if (type.getSort() == Type.OBJECT || type.getSort() == Type.ARRAY) return new BasicValue(type);
            return super.newValue(type);
        }

        @Override
        public BasicValue merge(BasicValue a, BasicValue b) {
            if (a.equals(b)) return a;
            return a.isReference() && b.isReference() ? BasicValue.REFERENCE_VALUE : BasicValue.UNINITIALIZED_VALUE;
        }
    }

    /** All class maps of a Fabric mod tree, for scanning subclasses across bundled jars. */
    static void collect(Converter.FabricMod mod, List<Map<String, byte[]>> into) {
        into.add(mod.files);
        mod.nested.values().forEach(n -> collect(n, into));
    }
}
