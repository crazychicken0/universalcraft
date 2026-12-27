package dev.universalcraft.core;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Every call, field, constructor and hook rule of tinkers20 and tinkers21, applied to bytecode shaped like a Forge
 * 1.20.1 mod's. uctest calls the shims directly, so a rule that never fires would not be seen there.
 */
class T22RuleBytecodeTest {
    private static final String SHIMS = "dev/universalcraft/shim/";
    private static final Set<String> INTERFACES = Set.of("net/minecraft/class_1936", "net/minecraft/class_6880");

    private record Member(String owner, String name, String desc) {
        static Member of(String text) {
            int dot = text.indexOf('.'), split = text.indexOf(':', dot);
            if (split < 0) split = text.indexOf('(', dot);
            return new Member(text.substring(0, dot), text.substring(dot + 1, split),
                    text.substring(text.charAt(split) == ':' ? split + 1 : split));
        }
    }

    /** The argument count of the shim method, read from its class file (loading it would need the game). */
    private static int shimArgs(String shim) throws IOException {
        int dot = shim.indexOf('.');
        try (InputStream in = T22RuleBytecodeTest.class.getResourceAsStream("/" + SHIMS + shim.substring(0, dot) + ".class")) {
            ClassNode n = new ClassNode();
            new ClassReader(in).accept(n, ClassReader.SKIP_CODE);
            for (MethodNode m : n.methods) if (m.name.equals(shim.substring(dot + 1))) return Type.getArgumentTypes(m.desc).length;
        }
        throw new AssertionError("no shim " + shim);
    }

    private static void load(MethodVisitor m, String desc) {
        int slot = 1;
        for (Type t : Type.getArgumentTypes(desc)) {
            m.visitVarInsn(t.getOpcode(Opcodes.ILOAD), slot);
            slot += t.getSize();
        }
    }

    /** The calls and field uses left in a mod class after its method is converted, and the method names it ends up with. */
    private static List<String> convert(String superName, String method, String desc, Consumer<MethodVisitor> body) throws Exception {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "mod/Child", null, superName, null);
        MethodVisitor m = w.visitMethod(Opcodes.ACC_PUBLIC, method, desc, null, null);
        m.visitCode();
        body.accept(m);
        m.visitMaxs(0, 0);
        m.visitEnd();
        w.visitEnd();
        byte[] mod = w.toByteArray();
        Map<String, ClassInfo> known = new HashMap<>();
        known.put("mod/Child", ClassInfo.read(mod));
        if (!superName.equals("java/lang/Object")) known.put(superName, new ClassInfo(superName, Opcodes.ACC_PUBLIC, "java/lang/Object", List.of()));
        Rules rules = Rules.load();
        rules.source("1.20.1", true);
        ClassNode n = new ClassNode();
        new ClassReader(rules.members(mod, new Universe(List.of(known)))).accept(n, 0);
        List<String> out = new ArrayList<>();
        for (MethodNode x : n.methods) {
            out.add("def " + x.name);
            for (AbstractInsnNode i : x.instructions) {
                if (i instanceof MethodInsnNode c) {
                    out.add((c.getOpcode() == Opcodes.INVOKESPECIAL ? "super " : c.getOpcode() == Opcodes.INVOKESTATIC ? "static " : "") + c.owner + "." + c.name);
                } else if (i.getOpcode() >= Opcodes.GETSTATIC && i.getOpcode() <= Opcodes.PUTFIELD) out.add("field");
            }
        }
        return out;
    }

    @Test
    void everyRuleRewritesItsBytecode() throws Exception {
        List<String> wrong = new ArrayList<>();
        Set<Member> called = new HashSet<>();
        List<String[]> rules = new ArrayList<>();
        for (String area : List.of("tinkers20", "tinkers21")) {
            try (InputStream in = T22RuleBytecodeTest.class.getResourceAsStream("/universalcraft/rules/" + area + ".rules")) {
                for (String line : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\\R")) {
                    String[] p = line.trim().split("\\s+");
                    if (p[0].startsWith("<")) p = java.util.Arrays.copyOfRange(p, 1, p.length);
                    if (p.length < 3) continue;
                    rules.add(p);
                    if (p[0].equals("call")) called.add(Member.of(p[1]));
                }
            }
        }
        int checked = 0;
        for (String[] p : rules) {
            List<String> got;
            String want;
            switch (p[0]) {
                case "call" -> {
                    Member r = Member.of(p[1]);
                    boolean instance = shimArgs(p[2]) == Type.getArgumentTypes(r.desc).length + 1;
                    boolean itf = INTERFACES.contains(r.owner);
                    want = "static " + SHIMS + p[2];
                    got = convert("java/lang/Object", "test", r.desc, m -> {
                        if (instance) {
                            m.visitInsn(Opcodes.ACONST_NULL);
                            m.visitTypeInsn(Opcodes.CHECKCAST, r.owner);
                        }
                        load(m, r.desc);
                        m.visitMethodInsn(!instance ? Opcodes.INVOKESTATIC : itf ? Opcodes.INVOKEINTERFACE : Opcodes.INVOKEVIRTUAL, r.owner, r.name, r.desc, itf);
                        m.visitInsn(Type.getReturnType(r.desc).getOpcode(Opcodes.IRETURN));
                    });
                }
                case "get", "put" -> {
                    Member r = Member.of(p[1]);
                    boolean put = p[0].equals("put");
                    boolean instance = shimArgs(p[2]) == (put ? 2 : 1);
                    Type type = Type.getType(r.desc);
                    want = "static " + SHIMS + p[2];
                    got = convert("java/lang/Object", "test", put ? "(" + r.desc + ")V" : "()" + r.desc, m -> {
                        if (instance) m.visitInsn(Opcodes.ACONST_NULL);
                        if (put) m.visitVarInsn(type.getOpcode(Opcodes.ILOAD), 1);
                        m.visitFieldInsn(put ? (instance ? Opcodes.PUTFIELD : Opcodes.PUTSTATIC) : instance ? Opcodes.GETFIELD : Opcodes.GETSTATIC,
                                r.owner, r.name, r.desc);
                        m.visitInsn(put ? Opcodes.RETURN : type.getOpcode(Opcodes.IRETURN));
                    });
                }
                case "new" -> {
                    Member r = Member.of("x/" + p[1].replace("(", ".<init>("));
                    String owner = r.owner.substring(2);
                    want = "static " + SHIMS + p[2];
                    got = convert("java/lang/Object", "test", r.desc.replace(")V", ")Ljava/lang/Object;"), m -> {
                        m.visitTypeInsn(Opcodes.NEW, owner);
                        m.visitInsn(Opcodes.DUP);
                        load(m, r.desc);
                        m.visitMethodInsn(Opcodes.INVOKESPECIAL, owner, "<init>", r.desc, false);
                        m.visitInsn(Opcodes.ARETURN);
                    });
                }
                case "adapt" -> {
                    Member r = Member.of(p[1]);
                    String hook = p[2].substring(0, p[2].indexOf('('));
                    want = "def " + hook + "|super " + r.owner + "." + hook + "|mod/Child." + r.name; // the forwarder, the super call, the override
                    Consumer<MethodVisitor> body = m -> {
                        m.visitVarInsn(Opcodes.ALOAD, 0);
                        load(m, r.desc);
                        m.visitMethodInsn(Opcodes.INVOKESPECIAL, r.owner, r.name, r.desc, false);
                        m.visitInsn(Type.getReturnType(r.desc).getOpcode(Opcodes.IRETURN));
                    };
                    got = convert(r.owner, r.name, r.desc, body);
                }
                default -> {
                    continue;
                }
            }
            checked++;
            boolean ok = p[0].equals("adapt") ? got.containsAll(List.of(want.split("\\|"))) : got.contains(want) && !got.contains("field");
            if (!ok) wrong.add(String.join(" ", p) + " -> " + got);
        }
        assertEquals(List.of(), wrong);
        assertEquals(true, checked >= 30, "rules checked: " + checked);
    }
}
