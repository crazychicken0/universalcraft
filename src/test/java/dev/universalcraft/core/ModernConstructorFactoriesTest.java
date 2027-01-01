package dev.universalcraft.core;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModernConstructorFactoriesTest {
    @Test
    void replacesRemovedHoverEventConstructorWithConcreteFactory() {
        ClassNode node = read(example());
        var method = node.methods.stream().filter(m -> m.name.equals("make")).findFirst().orElseThrow();

        assertTrue(ModernConstructorFactories.adapt(node));

        assertFalse(method.instructions.iterator().hasNext() && java.util.Arrays.stream(method.instructions.toArray())
                .anyMatch(i -> i instanceof TypeInsnNode t && t.getOpcode() == Opcodes.NEW
                        && t.desc.equals("net/minecraft/network/chat/HoverEvent")));
        assertTrue(java.util.Arrays.stream(method.instructions.toArray()).anyMatch(i -> i instanceof MethodInsnNode call
                && call.getOpcode() == Opcodes.INVOKESTATIC
                && call.owner.equals("dev/universalcraft/shim/WorldText") && call.name.equals("hover")
                && call.desc.equals("(Lnet/minecraft/network/chat/HoverEvent$Action;Ljava/lang/Object;)Lnet/minecraft/network/chat/HoverEvent;")));
    }

    @Test
    void choosesConcretePotionFromTheItemStackAtCreateDispenserSite() {
        ClassNode node = new ClassNode();
        node.name = "com/simibubi/create/AllMountedDispenseItemBehaviors$6";
        var method = new org.objectweb.asm.tree.MethodNode(Opcodes.ACC_PUBLIC, "getProjectile",
                "(Lnet/minecraft/world/level/Level;DDDLnet/minecraft/world/item/ItemStack;Lnet/minecraft/core/Direction;)Lnet/minecraft/world/entity/projectile/Projectile;",
                null, null);
        node.methods.add(method);
        method.maxLocals = 10;
        method.instructions.add(new TypeInsnNode(Opcodes.NEW, "net/minecraft/world/entity/projectile/throwableitemprojectile/AbstractThrownPotion"));
        method.instructions.add(new InsnNode(Opcodes.DUP));
        method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        method.instructions.add(new VarInsnNode(Opcodes.DLOAD, 2));
        method.instructions.add(new VarInsnNode(Opcodes.DLOAD, 4));
        method.instructions.add(new VarInsnNode(Opcodes.DLOAD, 6));
        method.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL,
                "net/minecraft/world/entity/projectile/throwableitemprojectile/AbstractThrownPotion", "<init>",
                "(Lnet/minecraft/world/level/Level;DDD)V", false));

        assertTrue(ModernConstructorFactories.adapt(node));
        assertFalse(java.util.Arrays.stream(method.instructions.toArray()).anyMatch(i -> i instanceof TypeInsnNode t
                && t.getOpcode() == Opcodes.NEW && t.desc.endsWith("/AbstractThrownPotion")));
        assertTrue(java.util.Arrays.stream(method.instructions.toArray()).anyMatch(i -> i instanceof MethodInsnNode call
                && call.getOpcode() == Opcodes.INVOKESTATIC && call.owner.equals("dev/universalcraft/shim/WorldEntities26")
                && call.name.equals("potion") && call.desc.equals("(Lnet/minecraft/world/level/Level;DDDLnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/entity/projectile/throwableitemprojectile/AbstractThrownPotion;")));
    }

    private static byte[] example() {
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        writer.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "example/Factories", null, "java/lang/Object", null);
        MethodVisitor method = writer.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "make",
                "(Lnet/minecraft/network/chat/HoverEvent$Action;Ljava/lang/Object;)Lnet/minecraft/network/chat/HoverEvent;", null, null);
        method.visitCode();
        method.visitTypeInsn(Opcodes.NEW, "net/minecraft/network/chat/HoverEvent");
        method.visitInsn(Opcodes.DUP);
        method.visitVarInsn(Opcodes.ALOAD, 0);
        method.visitVarInsn(Opcodes.ALOAD, 1);
        method.visitMethodInsn(Opcodes.INVOKESPECIAL, "net/minecraft/network/chat/HoverEvent", "<init>",
                "(Lnet/minecraft/network/chat/HoverEvent$Action;Ljava/lang/Object;)V", false);
        method.visitInsn(Opcodes.ARETURN);
        method.visitMaxs(4, 2);
        method.visitEnd();
        writer.visitEnd();
        return writer.toByteArray();
    }

    private static ClassNode read(byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        return node;
    }
}
