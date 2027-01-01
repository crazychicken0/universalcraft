package dev.universalcraft.core;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Label;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MethodCollisionsTest {
    private static final String ID = "Lnet/minecraft/resources/Identifier;";

    @Test
    void collapsesEquivalentOverloadsAfterTargetTypesMerge() {
        ClassWriter writer = new ClassWriter(0);
        writer.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "Example", null, "java/lang/Object", null);
        method(writer, false);
        method(writer, true);
        writer.visitEnd();

        MethodCollisions.Result result = MethodCollisions.collapse(writer.toByteArray());
        ClassNode converted = new ClassNode();
        new ClassReader(result.bytes()).accept(converted, 0);

        assertEquals(1, result.removed());
        assertEquals(1, converted.methods.stream().filter(m -> m.name.equals("register") && m.desc.equals("(" + ID + ")V")).count());
    }

    @Test
    void keepsNonEquivalentDuplicatesForTheVerifierToReport() {
        ClassWriter writer = new ClassWriter(0);
        writer.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "Example", null, "java/lang/Object", null);
        MethodVisitor first = writer.visitMethod(Opcodes.ACC_PUBLIC, "register", "(" + ID + ")V", null, null);
        first.visitCode(); first.visitInsn(Opcodes.RETURN); first.visitMaxs(0, 2); first.visitEnd();
        MethodVisitor second = writer.visitMethod(Opcodes.ACC_PUBLIC, "register", "(" + ID + ")V", null, null);
        second.visitCode(); second.visitInsn(Opcodes.ICONST_0); second.visitInsn(Opcodes.POP); second.visitInsn(Opcodes.RETURN);
        second.visitMaxs(1, 2); second.visitEnd();
        writer.visitEnd();

        MethodCollisions.Result result = MethodCollisions.collapse(writer.toByteArray());
        ClassNode converted = new ClassNode();
        new ClassReader(result.bytes()).accept(converted, 0);

        assertEquals(0, result.removed());
        assertEquals(2, converted.methods.stream().filter(m -> m.name.equals("register")).count());
    }

    private static void method(ClassWriter writer, boolean standalone) {
        MethodVisitor method = writer.visitMethod(Opcodes.ACC_PUBLIC, "register", "(" + ID + ")V", null, null);
        method.visitCode();
        Label line = new Label();
        method.visitLabel(line);
        method.visitLineNumber(standalone ? 43 : 42, line);
        method.visitVarInsn(Opcodes.ALOAD, 1);
        if (standalone) method.visitMethodInsn(Opcodes.INVOKESTATIC, "dev/universalcraft/shim/NeoClientCalls", "standaloneModel", "(" + ID + ")" + ID, false);
        method.visitInsn(Opcodes.POP);
        method.visitInsn(Opcodes.RETURN);
        method.visitMaxs(1, 2);
        method.visitEnd();
    }
}
