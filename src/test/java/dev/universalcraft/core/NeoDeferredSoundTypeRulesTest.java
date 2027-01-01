package dev.universalcraft.core;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.TypeInsnNode;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;

class NeoDeferredSoundTypeRulesTest {
    @Test
    void neoForgeDeferredSoundTypeMapsToTheOldSoundSubtype() throws IOException {
        String owner = "net/neoforged/neoforge/common/util/DeferredSoundType";
        ClassWriter writer = new ClassWriter(0);
        writer.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "mod/SoundUser", null, "java/lang/Object", null);
        MethodVisitor method = writer.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "make", "()V", null, null);
        method.visitCode();
        method.visitTypeInsn(Opcodes.NEW, owner);
        method.visitInsn(Opcodes.POP);
        method.visitInsn(Opcodes.RETURN);
        method.visitMaxs(0, 0);
        method.visitEnd();
        writer.visitEnd();

        String rule = Files.readAllLines(Path.of("fabric-26/src/main/resources/universalcraft/rules/neo1211-26.rules"))
                .stream().filter(line -> line.startsWith("<1.21.2:neoforge class " + owner))
                .findFirst().orElseThrow();
        Rules rules = Rules.of(rule);
        rules.sourceNeoForge("1.21.1");
        byte[] converted = rules.classes(writer.toByteArray(), Map.of());
        ClassInfo info = ClassInfo.read(converted);
        ClassNode node = new ClassNode();
        new ClassReader(rules.members(converted, new Universe(List.of(Map.of(info.name, info)))))
                .accept(node, 0);

        boolean mappedType = false;
        for (AbstractInsnNode instruction : node.methods.get(0).instructions) {
            if (instruction instanceof TypeInsnNode type && type.getOpcode() == Opcodes.NEW) {
                mappedType |= type.desc.equals("dev/universalcraft/shim/N21DeferredSoundType");
            }
        }
        assertTrue(mappedType);
    }
}
