package dev.universalcraft.core;

import net.minecraft.world.entity.SpawnPlacements;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** tinkers11: the old spawn placement type constants and getDispensePosition (tinkers11.rules), and the placement merge. */
class Tinkers11Test {
    private static byte[] mod() {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "mod/World", null, "java/lang/Object", null);
        MethodVisitor m = w.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "run", "(Lnet/minecraft/class_2342;)V", null, null);
        m.visitCode();
        m.visitFieldInsn(Opcodes.GETSTATIC, "net/minecraft/class_1317$class_1319", "field_6317", "Lnet/minecraft/class_1317$class_1319;");
        m.visitInsn(Opcodes.POP);
        m.visitVarInsn(Opcodes.ALOAD, 0);
        m.visitMethodInsn(Opcodes.INVOKESTATIC, "net/minecraft/class_2315", "method_10010", "(Lnet/minecraft/class_2342;)Lnet/minecraft/class_2374;", false);
        m.visitInsn(Opcodes.POP);
        m.visitInsn(Opcodes.RETURN);
        m.visitMaxs(0, 0);
        m.visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    @Test
    void oldPlacementTypeBecomesTheNewInterface() throws java.io.IOException {
        Rules rules = Rules.load();
        rules.source("1.20.1", true);
        ClassNode n = new ClassNode();
        new ClassReader(rules.classes(mod(), Map.of())).accept(n, 0);
        List<String> seen = new ArrayList<>();
        for (AbstractInsnNode i : n.methods.stream().filter(x -> x.name.equals("run")).findFirst().orElseThrow().instructions) {
            if (i instanceof MethodInsnNode c) seen.add(c.owner + "." + c.name + c.desc);
            if (i instanceof FieldInsnNode f) seen.add(f.owner + "." + f.name);
        }
        // The class pass: the old enum is the new interface (the member rules run in the conversion's member pass).
        assertTrue(seen.contains("net/minecraft/class_9168.field_6317"), seen.toString());
    }

    @Test
    void mergedPlacementsOrAndAndReplace() {
        boolean[] game = {false}, or = {false}, and = {true};
        SpawnPlacements.SpawnPredicate<net.minecraft.world.entity.Mob> g = (t, l, r, p, x) -> game[0], o = (t, l, r, p, x) -> or[0], a = (t, l, r, p, x) -> and[0];
        java.util.Map<net.minecraft.world.entity.EntityType<?>, SpawnPlacementRegisterEvent.Merged<?>> map = new java.util.HashMap<>();
        SpawnPlacementRegisterEvent.Merged<net.minecraft.world.entity.Mob> m = new SpawnPlacementRegisterEvent.Merged<>(g, null, null, false);
        assertFalse(m.changed());
        map.put(null, m);
        SpawnPlacementRegisterEvent e = new SpawnPlacementRegisterEvent(map);
        e.register(null, null, null, o, SpawnPlacementRegisterEvent.Operation.OR);
        e.register(null, null, null, a, SpawnPlacementRegisterEvent.Operation.AND);
        assertTrue(m.changed());
        SpawnPlacements.SpawnPredicate<net.minecraft.world.entity.Mob> built = m.build();
        assertFalse(built.test(null, null, null, null, null), "neither the game's nor the OR-ed check passes");
        or[0] = true;
        assertTrue(built.test(null, null, null, null, null), "the OR-ed check passes");
        and[0] = false;
        assertFalse(built.test(null, null, null, null, null), "the AND-ed check fails");
        e.register(null, null, null, (t, l, r, p, x) -> true, SpawnPlacementRegisterEvent.Operation.REPLACE);
        assertTrue(m.build().test(null, null, null, null, null), "replaced");
        assertEquals(1, map.size());
    }
}
