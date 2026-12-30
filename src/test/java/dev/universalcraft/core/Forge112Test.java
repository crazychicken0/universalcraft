package dev.universalcraft.core;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.TypeInsnNode;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Forge112Test {
    private static final String SHIM = "dev/universalcraft/legacy/game/LThing";
    private static final List<String> TABLE = List.of("# comment", "net/minecraft/item/Thing net/minecraft/world/Thing ~game/LThing",
            "net/minecraft/block/Block ~Block");

    private static byte[] type(String name, java.util.function.Consumer<ClassWriter> members) {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, name, null, "java/lang/Object", null);
        members.accept(w);
        return w.toByteArray();
    }

    private static void method(ClassWriter w, int access, String name, String desc, java.util.function.Consumer<MethodVisitor> code) {
        MethodVisitor m = w.visitMethod(access, name, desc, null, null);
        m.visitCode();
        code.accept(m);
        m.visitMaxs(0, 0);
        m.visitEnd();
    }

    @Test
    void constructorsAndCallsOfGameTypesGoToTheShim() {
        int stat = Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC;
        ClassInfo shim = ClassInfo.read(type(SHIM, w -> {
            method(w, stat, "create", "(I)Lnet/minecraft/world/Thing;", m -> {
                m.visitInsn(Opcodes.ACONST_NULL);
                m.visitInsn(Opcodes.ARETURN);
            });
            method(w, stat, "func_1_a", "(Lnet/minecraft/world/Thing;)I", m -> {
                m.visitInsn(Opcodes.ICONST_0);
                m.visitInsn(Opcodes.IRETURN);
            });
        }));
        Forge112 layer = new Forge112(TABLE, Map.of(SHIM, shim)::get);
        byte[] mod = type("demo/Mod", w -> method(w, stat, "use", "()I", m -> {
            m.visitTypeInsn(Opcodes.NEW, "net/minecraft/item/Thing");
            m.visitInsn(Opcodes.DUP);
            m.visitInsn(Opcodes.ICONST_1);
            m.visitMethodInsn(Opcodes.INVOKESPECIAL, "net/minecraft/item/Thing", "<init>", "(I)V", false);
            m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "net/minecraft/item/Thing", "func_1_a", "()I", false);
            m.visitInsn(Opcodes.IRETURN);
        }));
        ClassNode node = layer.rename(mod);
        layer.rewrite(node);
        var code = Arrays.asList(node.methods.getFirst().instructions.toArray());
        assertFalse(code.stream().anyMatch(i -> i instanceof TypeInsnNode || i.getOpcode() == Opcodes.DUP));
        var calls = code.stream().filter(MethodInsnNode.class::isInstance).map(MethodInsnNode.class::cast).toList();
        assertTrue(calls.stream().allMatch(c -> c.owner.equals(SHIM) && c.getOpcode() == Opcodes.INVOKESTATIC));
        assertEquals("(Lnet/minecraft/world/Thing;)I", calls.get(1).desc);
    }

    @Test
    void anUnknownGameClassNeverMeansTheCurrentOneOfThatName() {
        Forge112 layer = new Forge112(TABLE, n -> null);
        assertEquals("dev/universalcraft/legacy/Block", layer.map("net/minecraft/block/Block"));
        assertEquals("dev/universalcraft/legacy/Block$Sub", layer.map("net/minecraft/block/Block$Sub"));
        assertEquals("dev/universalcraft/legacy/forge/fml/common/Mod", layer.map("net/minecraftforge/fml/common/Mod"));
        assertEquals("dev/universalcraft/legacy/missing/world/level/block/Block", layer.map("net/minecraft/world/level/block/Block"));
    }

    @Test
    void worldProviderFieldReadsGoThroughWorldShim() {
        int stat = Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC;
        String worldShim = "dev/universalcraft/legacy/game/LWorld";
        List<String> table = List.of(
                "net/minecraft/world/World net/minecraft/world/level/Level ~game/LWorld",
                "net/minecraft/world/WorldProvider ~WorldProvider",
                "net/minecraft/world/DimensionType ~DimensionType");
        ClassInfo shim = ClassInfo.read(type(worldShim, w ->
                method(w, stat, "field_73011_w", "(Lnet/minecraft/world/level/Level;)Ldev/universalcraft/legacy/WorldProvider;", m -> {
                    m.visitInsn(Opcodes.ACONST_NULL);
                    m.visitInsn(Opcodes.ARETURN);
                })));
        Forge112 layer = new Forge112(table, Map.of(worldShim, shim)::get);
        byte[] mod = type("demo/Tile", w -> method(w, stat, "dim", "(Lnet/minecraft/world/World;)I", m -> {
            m.visitVarInsn(Opcodes.ALOAD, 0);
            m.visitFieldInsn(Opcodes.GETFIELD, "net/minecraft/world/World", "field_73011_w", "Lnet/minecraft/world/WorldProvider;");
            m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "net/minecraft/world/WorldProvider", "getDimension", "()I", false);
            m.visitInsn(Opcodes.IRETURN);
        }));
        ClassNode node = layer.rename(mod);
        layer.rewrite(node);
        var code = Arrays.asList(node.methods.getFirst().instructions.toArray());
        assertFalse(code.stream().anyMatch(FieldInsnNode.class::isInstance));
        var calls = code.stream().filter(MethodInsnNode.class::isInstance).map(MethodInsnNode.class::cast).toList();
        assertEquals(worldShim, calls.get(0).owner);
        assertEquals("field_73011_w", calls.get(0).name);
        assertEquals(Opcodes.INVOKESTATIC, calls.get(0).getOpcode());
        assertEquals("(Lnet/minecraft/world/level/Level;)Ldev/universalcraft/legacy/WorldProvider;", calls.get(0).desc);
        assertEquals("dev/universalcraft/legacy/WorldProvider", calls.get(1).owner);
        assertEquals("getDimension", calls.get(1).name);
        assertEquals("dev/universalcraft/legacy/DimensionType", layer.map("net/minecraft/world/DimensionType"));
    }

    @Test
    void serverPlayerAdvancementsGoThroughShim() {
        int stat = Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC;
        String shimName = "dev/universalcraft/legacy/game/LServerPlayer";
        List<String> table = List.of(
                "net/minecraft/entity/player/EntityPlayerMP net/minecraft/server/level/ServerPlayer ~game/LServerPlayer",
                "net/minecraft/advancements/PlayerAdvancements net/minecraft/server/PlayerAdvancements ~game/LPlayerAdvancements");
        ClassInfo shim = ClassInfo.read(type(shimName, w ->
                method(w, stat, "func_192039_O", "(Lnet/minecraft/server/level/ServerPlayer;)Lnet/minecraft/server/PlayerAdvancements;", m -> {
                    m.visitInsn(Opcodes.ACONST_NULL);
                    m.visitInsn(Opcodes.ARETURN);
                })));
        Forge112 layer = new Forge112(table, Map.of(shimName, shim)::get);
        byte[] mod = type("demo/Trigger", w -> method(w, stat, "fire", "(Lnet/minecraft/entity/player/EntityPlayerMP;)Lnet/minecraft/advancements/PlayerAdvancements;", m -> {
            m.visitVarInsn(Opcodes.ALOAD, 0);
            m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "net/minecraft/entity/player/EntityPlayerMP", "func_192039_O", "()Lnet/minecraft/advancements/PlayerAdvancements;", false);
            m.visitInsn(Opcodes.ARETURN);
        }));
        ClassNode node = layer.rename(mod);
        layer.rewrite(node);
        var call = Arrays.stream(node.methods.getFirst().instructions.toArray())
                .filter(MethodInsnNode.class::isInstance).map(MethodInsnNode.class::cast).findFirst().orElseThrow();
        assertEquals(shimName, call.owner);
        assertEquals("func_192039_O", call.name);
        assertEquals(Opcodes.INVOKESTATIC, call.getOpcode());
    }
}
