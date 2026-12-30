package dev.universalcraft.core;

import dev.universalcraft.shim.N21Lazy;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NeoLazyRulesTest {
    @Test
    void neoForgeLazyTypeAndCallsMoveToCompatibleCachedSupplier() throws IOException {
        String owner = "net/neoforged/neoforge/common/util/Lazy";
        String lazy = "L" + owner + ";";
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        writer.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "mod/LazyUser", null, "java/lang/Object", null);
        MethodVisitor method = writer.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "get",
                "(Ljava/util/function/Supplier;)Ljava/lang/Object;", null, null);
        method.visitCode();
        method.visitVarInsn(Opcodes.ALOAD, 0);
        method.visitMethodInsn(Opcodes.INVOKESTATIC, owner, "of", "(Ljava/util/function/Supplier;)" + lazy, false);
        method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, owner, "get", "()Ljava/lang/Object;", false);
        method.visitInsn(Opcodes.ARETURN);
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

        boolean mappedFactory = false, mappedGet = false;
        for (AbstractInsnNode instruction : node.methods.get(0).instructions) {
            if (instruction instanceof MethodInsnNode call && call.owner.equals("dev/universalcraft/shim/N21Lazy")) {
                mappedFactory |= call.getOpcode() == Opcodes.INVOKESTATIC && call.name.equals("of")
                        && call.desc.equals("(Ljava/util/function/Supplier;)Ldev/universalcraft/shim/N21Lazy;");
                mappedGet |= call.getOpcode() == Opcodes.INVOKEVIRTUAL && call.name.equals("get")
                        && call.desc.equals("()Ljava/lang/Object;");
            }
        }
        assertTrue(mappedFactory && mappedGet, node.methods.get(0).name);
    }

    @Test
    void cachedSupplierLoadsOnceUntilInvalidated() {
        AtomicInteger calls = new AtomicInteger();
        N21Lazy<Integer> lazy = N21Lazy.of(calls::incrementAndGet);
        assertEquals(1, lazy.get());
        assertEquals(1, lazy.get());
        lazy.invalidate();
        assertEquals(2, lazy.get());
    }
}
