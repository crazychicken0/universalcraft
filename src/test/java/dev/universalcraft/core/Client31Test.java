package dev.universalcraft.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.objectweb.asm.AnnotationVisitor;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.Remapper;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.TypeInsnNode;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Area client31: getter accessors of gone fields read through "get" rules (MixinRetarget), and the rule files. */
class Client31Test {
    private static final String SPONGE = "org/spongepowered/asm/mixin/";
    @TempDir Path cache;

    /** A game whose class a (net/minecraft/class_1) has the int field d (field_1) or not. */
    private Game game(String version, boolean field) throws IOException {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        w.visit(Opcodes.V21, Opcodes.ACC_PUBLIC, "a", null, "java/lang/Object", null);
        if (field) w.visitField(Opcodes.ACC_PRIVATE, "d", "I", null, null).visitEnd();
        w.visitEnd();
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(cache.resolve(version + "-client.jar")))) {
            zip.putNextEntry(new ZipEntry("a.class"));
            zip.write(w.toByteArray());
        }
        Files.writeString(cache.resolve(version + ".json"), "{\"downloads\":{\"client\":{},\"client_mappings\":{}}}");
        Files.writeString(cache.resolve(version + "-intermediary.tiny"), String.join("\n", "tiny\t2\t0\tofficial\tintermediary",
                "c\ta\tnet/minecraft/class_1", field ? "\tf\tI\td\tfield_1" : ""));
        Files.writeString(cache.resolve(version + "-client_mappings.txt"), String.join("\n", "net.game.Thing -> a:", field ? "    int count -> d" : ""));
        return new Game(version, cache);
    }

    /** The accessor mixin interface mod/A with getCount() for field_1 of net/minecraft/class_1. */
    private static byte[] accessor() {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        w.visit(Opcodes.V21, Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT | Opcodes.ACC_INTERFACE, "mod/A", null, "java/lang/Object", null);
        AnnotationVisitor a = w.visitAnnotation("L" + SPONGE + "Mixin;", false);
        AnnotationVisitor list = a.visitArray("value");
        list.visit(null, Type.getObjectType("net/minecraft/class_1"));
        list.visitEnd();
        a.visitEnd();
        MethodVisitor m = w.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, "getCount", "()I", null, null);
        AnnotationVisitor acc = m.visitAnnotation("L" + SPONGE + "gen/Accessor;", true);
        acc.visit("value", "field_1");
        acc.visitEnd();
        m.visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    /** mod/U.count(Object), which casts to mod/A and calls getCount(). */
    private static byte[] user() {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        w.visit(Opcodes.V21, Opcodes.ACC_PUBLIC, "mod/U", null, "java/lang/Object", null);
        MethodVisitor m = w.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "count", "(Ljava/lang/Object;)I", null, null);
        m.visitCode();
        m.visitVarInsn(Opcodes.ALOAD, 0);
        m.visitTypeInsn(Opcodes.CHECKCAST, "mod/A");
        m.visitMethodInsn(Opcodes.INVOKEINTERFACE, "mod/A", "getCount", "()I", true);
        m.visitInsn(Opcodes.IRETURN);
        m.visitMaxs(0, 0);
        m.visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    private static ClassNode node(byte[] b) {
        ClassNode n = new ClassNode();
        new ClassReader(b).accept(n, 0);
        return n;
    }

    private Report retarget(Map<String, byte[]> files, Rules rules) throws IOException {
        Game old = game("1", true), now = game("2", false);
        Report report = new Report();
        new MixinRetarget(new MixinGames(old, now, new Remapper() { }), rules, new Universe(List.of(now.classes)), false, report)
                .apply(files, Set.of("mod/A"));
        return report;
    }

    @Test
    void aGetterOfAGoneFieldIsReadThroughItsGetRule() throws IOException {
        Map<String, byte[]> files = new HashMap<>(Map.of("mod/A.class", accessor(), "mod/U.class", user()));
        Report report = retarget(files, Rules.of("get net/minecraft/class_1.field_1:I Client31Frames.mapRenderer"));
        assertTrue(node(files.get("mod/A.class")).methods.isEmpty(), "the accessor is gone");
        List<AbstractInsnNode> body = new ArrayList<>();
        node(files.get("mod/U.class")).methods.get(0).instructions.forEach(body::add);
        assertTrue(body.stream().noneMatch(i -> i instanceof MethodInsnNode), "no call of the accessor is left");
        FieldInsnNode get = (FieldInsnNode) body.stream().filter(i -> i instanceof FieldInsnNode).findFirst().orElseThrow();
        assertEquals("net/minecraft/class_1.field_1:I", get.owner + "." + get.name + ":" + get.desc);
        assertEquals(Opcodes.GETFIELD, get.getOpcode());
        TypeInsnNode cast = (TypeInsnNode) get.getPrevious();
        assertEquals("net/minecraft/class_1", cast.desc, "the receiver is cast to the target before the read");
        assertTrue(report.warnings.toString().contains("read through a get rule"), report.warnings.toString());
    }

    @Test
    void withoutAGetRuleTheAccessorStays() throws IOException {
        byte[] a = accessor(), u = user();
        Map<String, byte[]> files = new HashMap<>(Map.of("mod/A.class", a, "mod/U.class", u));
        retarget(files, Rules.of("get net/minecraft/class_1.field_2:I Client31Frames.renderMap"));
        assertFalse(node(files.get("mod/A.class")).methods.isEmpty());
        assertEquals(u, files.get("mod/U.class"));
    }

    @Test
    void theClient31RulesLoad() throws IOException {
        Rules rules = Rules.load();
        Universe none = new Universe(List.of());
        assertTrue(rules.covers("net/minecraft/class_330", "method_1773(Lnet/minecraft/class_4587;Lnet/minecraft/class_4597;ILnet/minecraft/class_22;ZI)V", none));
        assertTrue(rules.covers("net/minecraft/class_757", "method_3194()Lnet/minecraft/class_330;", none));
        assertTrue(rules.covers("net/minecraft/class_918",
                "method_23178(Lnet/minecraft/class_1799;Lnet/minecraft/class_811;IILnet/minecraft/class_4587;Lnet/minecraft/class_4597;Lnet/minecraft/class_1937;I)V", none));
    }
}
