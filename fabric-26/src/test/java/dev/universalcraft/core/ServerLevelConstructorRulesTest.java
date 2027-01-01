package dev.universalcraft.core;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ServerLevelConstructorRulesTest {
    @Test
    void superCallsKeepTheSpawnerListTickTimeAndChunkStatusListener() throws Exception {
        var lines = Files.readAllLines(Path.of("src/main/resources/universalcraft/rules/world26-26.rules"));
        for (Class<?> base : List.of(ServerLevel.class, ServerChunkCache.class)) {
            String owner = Type.getInternalName(base);
            String rule = lines.stream().filter(line -> line.startsWith("adapt " + owner + ".<init>")).findFirst().orElseThrow();
            String old = rule.substring(rule.indexOf('('), rule.indexOf(" <init>"));
            Rules rules = Rules.of(rule);
            rules.sourceNeoForge("1.21.1");
            ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
            writer.visit(Opcodes.V21, Opcodes.ACC_PUBLIC, "test/Temp", null, owner, null);
            var init = writer.visitMethod(Opcodes.ACC_PUBLIC, "<init>", old, null, null);
            init.visitCode();
            init.visitVarInsn(Opcodes.ALOAD, 0);
            int slot = 1;
            for (Type argument : Type.getArgumentTypes(old)) {
                init.visitVarInsn(argument.getOpcode(Opcodes.ILOAD), slot);
                slot += argument.getSize();
            }
            init.visitMethodInsn(Opcodes.INVOKESPECIAL, owner, "<init>", old, false);
            init.visitInsn(Opcodes.RETURN);
            init.visitMaxs(0, 0);
            init.visitEnd();
            writer.visitEnd();
            var converted = new ClassNode();
            new ClassReader(rules.members(writer.toByteArray(), new Universe(List.of()))).accept(converted, 0);
            var code = converted.methods.getFirst().instructions;
            var call = (MethodInsnNode) code.getLast().getPrevious();
            assertEquals(Type.getConstructorDescriptor(base.getConstructors()[0]), call.desc);
            List<Integer> offsets = new ArrayList<>();
            for (var i = call.getPrevious(); i instanceof VarInsnNode v && v.getOpcode() <= Opcodes.ALOAD; i = i.getPrevious()) {
                offsets.addFirst(v.var - slot);
            }
            assertEquals(base == ServerLevel.class ? List.of(0, 1, 2, 3, 4, 5, 10, 11)
                    : List.of(0, 1, 2, 3, 4, 5, 6, 7, 8, 10), offsets);
        }
    }

    @Test
    void wrapperForwardsOnlySurvivingValuesToTheRealConstructor() throws Exception {
        String owner = "java/util/ArrayList";
        String old = "(Ljava/lang/String;ILjava/lang/Object;)";
        String result = "Ljava/util/ArrayList;";
        String operation = Type.getDescriptor(Operation.class);
        ClassNode mixin = new ClassNode();
        mixin.visit(Opcodes.V21, Opcodes.ACC_PUBLIC, "test/Wrap", null, "java/lang/Object", null);
        MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "make",
                old.replace(")", operation + ")") + result, null, null);
        mixin.methods.add(method);
        var wrap = (AnnotationNode) method.visitAnnotation(Mixins.EXTRAS + "injector/wrapoperation/WrapOperation;", true);
        var at = new AnnotationNode(Mixins.MIXIN + "injection/At;");
        Mixins.set(at, "value", "NEW");
        Mixins.set(at, "target", old + result);
        Mixins.set(wrap, "at", List.of(at));
        method.visitVarInsn(Opcodes.ALOAD, 3);
        method.visitInsn(Opcodes.ICONST_3);
        method.visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/Object");
        method.visitInsn(Opcodes.DUP);
        method.visitInsn(Opcodes.ICONST_1);
        method.visitVarInsn(Opcodes.ILOAD, 1);
        method.visitInsn(Opcodes.ICONST_1);
        method.visitInsn(Opcodes.IADD);
        method.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/Integer", "valueOf", "(I)Ljava/lang/Integer;", false);
        method.visitInsn(Opcodes.AASTORE);
        method.visitMethodInsn(Opcodes.INVOKEINTERFACE, Type.getInternalName(Operation.class), "call",
                "([Ljava/lang/Object;)Ljava/lang/Object;", true);
        method.visitTypeInsn(Opcodes.CHECKCAST, owner);
        method.visitInsn(Opcodes.ARETURN);
        method.visitMaxs(6, 4);

        MethodNode target = new MethodNode();
        target.visitTypeInsn(Opcodes.NEW, owner);
        target.visitInsn(Opcodes.DUP);
        target.visitInsn(Opcodes.ICONST_3);
        target.visitMethodInsn(Opcodes.INVOKESPECIAL, owner, "<init>", "(I)V", false);
        assertFalse(MixinRetarget.wrapConstructor(mixin, method, wrap, target, Rules.of()));
        Rules rules = Rules.of("hook * " + owner + ".<init>" + old + "V * " + owner + ".<init>(I)V");
        assertTrue(MixinRetarget.wrapConstructor(mixin, method, wrap, target, rules));
        assertEquals("(I)" + result, MixinPoints.target(at));
        ClassWriter writer = new ClassWriter(0);
        mixin.accept(writer);
        byte[] bytes = writer.toByteArray();
        var generated = new ClassLoader(getClass().getClassLoader()) {
            Class<?> load() { return defineClass(null, bytes, 0, bytes.length); }
        }.load();
        var expected = new ArrayList<>();
        Operation<ArrayList<?>> original = args -> {
            assertArrayEquals(new Object[]{4}, args);
            return expected;
        };
        assertSame(expected, generated.getMethod("make$uc", int.class, Operation.class).invoke(null, 3, original));
    }
}
