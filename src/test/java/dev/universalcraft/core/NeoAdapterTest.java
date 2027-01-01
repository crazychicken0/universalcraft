package dev.universalcraft.core;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NeoAdapterTest {
    @Test
    void missingNeoForgeEventClassGetsTypedListenerFallback() {
        String event = "net/neoforged/neoforge/event/BuildCreativeModeTabContentsEvent";
        ClassWriter eventWriter = new ClassWriter(0);
        eventWriter.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, event, null, "net/neoforged/bus/api/Event", null);
        eventWriter.visitEnd();
        String helper = "net/neoforged/neoforge/event/SomeHelperEvent";
        ClassWriter helperWriter = new ClassWriter(0);
        helperWriter.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, helper, null, "java/lang/Object", null);
        helperWriter.visitEnd();
        Universe universe = new Universe(List.of(Map.of(
                event, ClassInfo.read(eventWriter.toByteArray()),
                helper, ClassInfo.read(helperWriter.toByteArray()))));

        assertTrue(NeoAdapter.isEventType(event, universe));
        assertTrue(NeoAdapter.isEventType("net/neoforged/neoforge/client/event/CustomizeGuiOverlayEvent$DebugText", universe));
        assertFalse(NeoAdapter.isEventType(helper, universe));
        assertFalse(NeoAdapter.isEventType("example/mod/CustomEvent", universe));
    }

    @Test
    void removed26ShaderGettersAreRedirectedForCallsAndMethodReferences() {
        String owner = "net/minecraft/client/renderer/GameRenderer";
        String shader = "net/minecraft/client/renderer/ShaderInstance";
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        writer.visit(Opcodes.V21, Opcodes.ACC_PUBLIC, "example/ShaderRefs", null, "java/lang/Object", null);
        var direct = writer.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "direct", "()L" + shader + ";", null, null);
        direct.visitCode();
        direct.visitMethodInsn(Opcodes.INVOKESTATIC, owner, "getRendertypeEntityCutoutShader", "()L" + shader + ";", false);
        direct.visitInsn(Opcodes.ARETURN);
        direct.visitMaxs(0, 0);
        direct.visitEnd();
        var reference = writer.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "reference", "()Ljava/util/function/Supplier;", null, null);
        reference.visitCode();
        reference.visitInvokeDynamicInsn("get", "()Ljava/util/function/Supplier;",
                new Handle(Opcodes.H_INVOKESTATIC, "java/lang/invoke/LambdaMetafactory", "metafactory",
                        "(Ljava/lang/invoke/MethodHandles$Lookup;Ljava/lang/String;Ljava/lang/invoke/MethodType;Ljava/lang/invoke/MethodType;Ljava/lang/invoke/MethodHandle;Ljava/lang/invoke/MethodType;)Ljava/lang/invoke/CallSite;", false),
                Type.getType("()Ljava/lang/Object;"),
                new Handle(Opcodes.H_INVOKESTATIC, owner, "getParticleShader", "()L" + shader + ";", false),
                Type.getType("()L" + shader + ";"));
        reference.visitInsn(Opcodes.ARETURN);
        reference.visitMaxs(0, 0);
        reference.visitEnd();
        writer.visitEnd();

        Universe target = new Universe(List.of(Map.of(owner,
                new ClassInfo(owner, Opcodes.ACC_PUBLIC, "java/lang/Object", List.of()))));
        ClassNode adapted = new ClassNode();
        new org.objectweb.asm.ClassReader(new NeoAdapter(target, Set.of(), new Report()).adapt(writer.toByteArray())).accept(adapted, 0);
        MethodInsnNode call = (MethodInsnNode) adapted.methods.stream().filter(m -> m.name.equals("direct"))
                .findFirst().orElseThrow().instructions.getFirst();
        assertEquals("dev/universalcraft/shim/LegacyShaderFallbacks26", call.owner);
        InvokeDynamicInsnNode indy = (InvokeDynamicInsnNode) adapted.methods.stream().filter(m -> m.name.equals("reference"))
                .findFirst().orElseThrow().instructions.getFirst();
        Handle fallback = (Handle) indy.bsmArgs[1];
        assertEquals("dev/universalcraft/shim/LegacyShaderFallbacks26", fallback.getOwner());
        assertEquals("getParticleShader", fallback.getName());
    }

    @Test
    void legacyShaderGettersStayOnTargetsThatStillHaveShaderInstance() {
        assertFalse(NeoAdapter.legacyShaderGetter(
                "net/minecraft/client/renderer/GameRenderer", "getRendertypeEntityCutoutShader",
                Set.of("getRendertypeEntityCutoutShader")));
        assertTrue(NeoAdapter.legacyShaderGetter(
                "net/minecraft/client/renderer/GameRenderer", "getRendertypeEntityCutoutShader", Set.of()));
    }
}
