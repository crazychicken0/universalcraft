package dev.universalcraft.core;

import dev.universalcraft.shim.C27ClampedItemProperty;
import dev.universalcraft.shim.C27ItemProperties;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class ClampedItemPropertyRulesTest {
    @Test
    void rewritesTheCallbackAndBothRegistrationDescriptors() throws IOException {
        var rules = Rules.of(Files.readAllLines(Path.of("src/main/resources/universalcraft/rules/client27-26.rules"))
                .stream().filter(line -> line.contains("ClampedItemProperty")).toArray(String[]::new));
        rules.sourceNeoForge("1.21.1");
        String type = "Lnet/minecraft/client/renderer/item/ClampedItemPropertyFunction;";
        String property = "Ldev/universalcraft/shim/C27ClampedItemProperty;";
        String owner = "net/minecraft/client/renderer/item/ItemProperties";
        String name = "Lnet/minecraft/resources/Identifier;";
        String params = "(Lnet/minecraft/world/item/Item;" + name + type + ")";
        var writer = new ClassWriter(0);
        writer.visit(Opcodes.V21, Opcodes.ACC_PUBLIC, "test/Properties", null, "java/lang/Object", null);
        var method = writer.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "setup", params + type, null, null);
        method.visitCode();
        method.visitVarInsn(Opcodes.ALOAD, 0);
        method.visitVarInsn(Opcodes.ALOAD, 1);
        method.visitVarInsn(Opcodes.ALOAD, 2);
        method.visitMethodInsn(Opcodes.INVOKESTATIC, owner, "register", params + "V", false);
        method.visitVarInsn(Opcodes.ALOAD, 1);
        method.visitVarInsn(Opcodes.ALOAD, 2);
        method.visitMethodInsn(Opcodes.INVOKESTATIC, owner, "registerGeneric", "(" + name + type + ")" + type, false);
        method.visitInsn(Opcodes.ARETURN);
        method.visitMaxs(3, 3);
        method.visitEnd();
        writer.visitEnd();

        var converted = new ClassNode();
        byte[] renamed = rules.classes(writer.toByteArray(), Map.of());
        new ClassReader(rules.members(renamed, new Universe(List.of()))).accept(converted, 0);
        var setup = converted.methods.getFirst();
        assertEquals((params + type).replace(type, property), setup.desc);
        var item = (MethodInsnNode) setup.instructions.get(3);
        assertEquals("dev/universalcraft/shim/C27ItemProperties", item.owner);
        assertEquals("registerClamped", item.name);
        assertEquals(params.replace(type, property) + "V", item.desc);
        var generic = (MethodInsnNode) setup.instructions.get(6);
        assertEquals(item.owner, generic.owner);
        assertEquals("registerGenericClamped", generic.name);
        assertEquals("(" + name + property + ")" + property, generic.desc);
    }

    @Test
    void lambdasClampButTheModsOwnCallOverrideTakesPrecedence() {
        C27ClampedItemProperty lambda = (stack, level, living, seed) -> seed * 0.5F;
        RangeSelectItemModelProperty wider = lambda;
        assertEquals(0.0F, wider.get(null, null, null, -1));
        assertEquals(0.5F, wider.get(null, null, null, 1));
        assertEquals(1.0F, wider.get(null, null, null, 4));
        assertSame(lambda, C27ItemProperties.registerGenericClamped(Identifier.parse("test:clamped"), lambda));

        C27ClampedItemProperty override = new C27ClampedItemProperty() {
            public float call(ItemStack stack, ClientLevel level, LivingEntity living, int seed) { return seed; }
            public float unclampedCall(ItemStack stack, ClientLevel level, LivingEntity living, int seed) { return 0; }
        };
        assertEquals(3.0F, override.get(null, null, null, 3));
    }
}
