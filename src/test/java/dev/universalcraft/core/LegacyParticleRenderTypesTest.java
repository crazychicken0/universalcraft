package dev.universalcraft.core;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.TypeInsnNode;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LegacyParticleRenderTypesTest {
    private static final String TYPE = "net/minecraft/client/particle/ParticleRenderType";

    @Test
    void replacesConstructedOldInterfaceImplementationsWithTargetRecords() {
        Map<String, byte[]> classes = new HashMap<>();
        classes.put("example/OldType.class", implementation());
        classes.put("example/Holder.class", holder());
        Universe target = new Universe(List.of(Map.of(TYPE, new ClassInfo(TYPE, Opcodes.ACC_PUBLIC | Opcodes.ACC_FINAL, "java/lang/Object", List.of()))));

        int changed = LegacyParticleRenderTypes.adapt(classes, target);

        ClassNode implementation = read(classes.get("example/OldType.class"));
        ClassNode holder = read(classes.get("example/Holder.class"));
        assertEquals(2, changed);
        assertFalse(implementation.interfaces.contains(TYPE));
        assertTrue(holder.methods.stream().flatMap(m -> java.util.Arrays.stream(m.instructions.toArray()))
                .anyMatch(i -> i instanceof TypeInsnNode t && t.getOpcode() == Opcodes.NEW && t.desc.equals(TYPE)));
        assertTrue(holder.methods.stream().flatMap(m -> java.util.Arrays.stream(m.instructions.toArray()))
                .anyMatch(i -> i instanceof MethodInsnNode c && c.owner.equals(TYPE)
                        && c.name.equals("<init>") && c.desc.equals("(Ljava/lang/String;Ljava/lang/String;)V")));
        assertTrue(holder.methods.stream().filter(m -> m.name.equals("<clinit>"))
                .findFirst().orElseThrow().maxStack >= 4);
    }

    @Test
    void handsTheGameAStandInForATypeItCannotReplace() {
        ClassWriter writer = new ClassWriter(0);
        writer.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "example/Particle", null, "java/lang/Object", null);
        MethodVisitor get = writer.visitMethod(Opcodes.ACC_STATIC, "get", "()L" + TYPE + ";", null, null);
        get.visitCode();
        get.visitFieldInsn(Opcodes.GETSTATIC, "example/OldType", "CACHED", "Lexample/OldType;");
        get.visitInsn(Opcodes.ARETURN); get.visitMaxs(1, 0); get.visitEnd();
        writer.visitEnd();
        Map<String, byte[]> classes = new HashMap<>();
        classes.put("example/OldType.class", implementation());
        classes.put("example/Particle.class", writer.toByteArray());
        Universe target = new Universe(List.of(Map.of(TYPE, new ClassInfo(TYPE, Opcodes.ACC_PUBLIC | Opcodes.ACC_FINAL, "java/lang/Object", List.of()))));

        assertEquals(2, LegacyParticleRenderTypes.adapt(classes, target));

        assertFalse(read(classes.get("example/OldType.class")).interfaces.contains(TYPE));
        assertTrue(read(classes.get("example/Particle.class")).methods.stream()
                .flatMap(m -> java.util.Arrays.stream(m.instructions.toArray()))
                .anyMatch(i -> i instanceof MethodInsnNode c && c.name.equals("unsupportedType")));
    }

    @Test
    void doesNothingWhenTargetRenderTypeIsNotFinal() {
        Map<String, byte[]> classes = new HashMap<>();
        classes.put("example/OldType.class", implementation());
        classes.put("example/Holder.class", holder());
        Universe target = new Universe(List.of(Map.of(TYPE, new ClassInfo(TYPE, Opcodes.ACC_PUBLIC, "java/lang/Object", List.of()))));

        assertEquals(0, LegacyParticleRenderTypes.adapt(classes, target));
        assertTrue(read(classes.get("example/OldType.class")).interfaces.contains(TYPE));
    }

    @Test
    void renamesOldParticleRenderTypeOverrideToTargetGroupMethod() {
        String particle = "net/minecraft/client/particle/Particle";
        Map<String, byte[]> classes = new HashMap<>();
        classes.put("example/OldParticle.class", oldParticle(particle));
        Map<String, ClassInfo> game = new HashMap<>();
        game.put(TYPE, new ClassInfo(TYPE, Opcodes.ACC_PUBLIC | Opcodes.ACC_FINAL, "java/lang/Object", List.of()));
        ClassInfo targetParticle = new ClassInfo(particle, Opcodes.ACC_PUBLIC, "java/lang/Object", List.of());
        targetParticle.methods.put("getGroup()L" + TYPE + ";", Opcodes.ACC_PUBLIC);
        game.put(particle, targetParticle);

        int changed = LegacyParticleRenderTypes.adapt(classes, new Universe(List.of(game)));

        ClassNode result = read(classes.get("example/OldParticle.class"));
        assertEquals(1, changed);
        assertTrue(result.methods.stream().anyMatch(m -> m.name.equals("getGroup") && m.desc.equals("()L" + TYPE + ";")));
        assertFalse(result.methods.stream().anyMatch(m -> m.name.equals("getRenderType")));
    }

    private static byte[] implementation() {
        ClassWriter writer = new ClassWriter(0);
        writer.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "example/OldType", null, "java/lang/Object", new String[] { TYPE });
        MethodVisitor init = writer.visitMethod(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
        init.visitCode(); init.visitVarInsn(Opcodes.ALOAD, 0);
        init.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false);
        init.visitInsn(Opcodes.RETURN); init.visitMaxs(1, 1); init.visitEnd();
        writer.visitEnd();
        return writer.toByteArray();
    }

    private static byte[] holder() {
        ClassWriter writer = new ClassWriter(0);
        writer.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "example/Holder", null, "java/lang/Object", null);
        writer.visitField(Opcodes.ACC_STATIC, "TYPE", "L" + TYPE + ";", null, null).visitEnd();
        MethodVisitor init = writer.visitMethod(Opcodes.ACC_STATIC, "<clinit>", "()V", null, null);
        init.visitCode(); init.visitTypeInsn(Opcodes.NEW, "example/OldType"); init.visitInsn(Opcodes.DUP);
        init.visitMethodInsn(Opcodes.INVOKESPECIAL, "example/OldType", "<init>", "()V", false);
        init.visitFieldInsn(Opcodes.PUTSTATIC, "example/Holder", "TYPE", "L" + TYPE + ";");
        init.visitInsn(Opcodes.RETURN); init.visitMaxs(2, 0); init.visitEnd();
        writer.visitEnd();
        return writer.toByteArray();
    }

    private static byte[] oldParticle(String particle) {
        ClassWriter writer = new ClassWriter(0);
        writer.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "example/OldParticle", null, particle, null);
        MethodVisitor init = writer.visitMethod(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
        init.visitCode(); init.visitVarInsn(Opcodes.ALOAD, 0);
        init.visitMethodInsn(Opcodes.INVOKESPECIAL, particle, "<init>", "()V", false);
        init.visitInsn(Opcodes.RETURN); init.visitMaxs(1, 1); init.visitEnd();
        MethodVisitor renderType = writer.visitMethod(Opcodes.ACC_PUBLIC, "getRenderType", "()L" + TYPE + ";", null, null);
        renderType.visitCode(); renderType.visitInsn(Opcodes.ACONST_NULL); renderType.visitInsn(Opcodes.ARETURN);
        renderType.visitMaxs(1, 1); renderType.visitEnd();
        writer.visitEnd();
        return writer.toByteArray();
    }

    private static ClassNode read(byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        return node;
    }
}
