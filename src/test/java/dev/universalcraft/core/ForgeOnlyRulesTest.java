package dev.universalcraft.core;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Rules prefixed "&lt;VERSION:forge" hold for Forge mods of older versions; a class rule so prefixed also holds for other
 * mods' own classes, while their mixins, and the targets they name, keep the game's class.
 */
class ForgeOnlyRulesTest {
    private static final String OLD = "net/minecraft/class_1087", SHIM = "dev/universalcraft/shim/ModelsBakedModel";

    private static String firstInterface(byte[] bytes) {
        ClassNode n = new ClassNode();
        new ClassReader(bytes).accept(n, 0);
        return n.interfaces.get(0);
    }

    private static byte[] mod() {
        return mod(false);
    }

    private static byte[] mod(boolean mixin) {
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, mixin ? "mod/mixin/ModelMixin" : "mod/Model", null, "java/lang/Object", new String[] {OLD});
        if (mixin) w.visitAnnotation("Lorg/spongepowered/asm/mixin/Mixin;", false).visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    @Test
    void olderVersionsAndMixins() {
        Map<String, ClassInfo> target = Map.of(OLD, new ClassInfo(OLD, Opcodes.ACC_INTERFACE | Opcodes.ACC_PUBLIC, null, java.util.List.of()));
        Rules rules = Rules.of("<1.21.2:forge class " + OLD + " " + SHIM);
        rules.source("1.20.1");
        assertEquals(SHIM, firstInterface(rules.classes(mod(), target)), "a Fabric or NeoForge mod's own class gets the shim");
        assertEquals(OLD, firstInterface(rules.classes(mod(true), target)), "a Fabric or NeoForge mod's mixin keeps the game's class");
        assertEquals(OLD, rules.after(new org.objectweb.asm.commons.Remapper() { }, target).map(OLD), "and so do the targets its mixins name");
        rules.source("1.20.1", true);
        assertEquals(SHIM, firstInterface(rules.classes(mod(), target)), "a Forge mod of an older version gets the shim");
        assertEquals(SHIM, firstInterface(rules.classes(mod(true), target)), "in its mixins too, as before");
        rules.source("1.21.4", true);
        assertEquals(OLD, firstInterface(rules.classes(mod(), target)), "a Forge mod made after the change keeps the class");
    }

    private static byte[] fallingFieldRead() {
        String owner = "net/minecraft/world/level/block/state/properties/BlockStateProperties";
        String property = "Lnet/minecraft/world/level/block/state/properties/BooleanProperty;";
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "mod/FluidBlock", null, "java/lang/Object", null);
        var m = w.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "falling", "()" + property, null, null);
        m.visitCode();
        m.visitFieldInsn(Opcodes.GETSTATIC, owner, "FALLING", property);
        m.visitInsn(Opcodes.ARETURN);
        m.visitMaxs(1, 0);
        m.visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    private static MethodInsnNode fallingCall(byte[] bytes) throws java.io.IOException {
        ClassNode n = new ClassNode();
        new ClassReader(bytes).accept(n, 0);
        for (var instruction : n.methods.get(0).instructions) {
            if (instruction instanceof MethodInsnNode call) return call;
            if (instruction instanceof FieldInsnNode) return null;
        }
        return null;
    }

    @Test
    void removedFallingPropertyIsTranslatedForOlderMods() throws java.io.IOException {
        String owner = "net/minecraft/world/level/block/state/properties/BlockStateProperties";
        String property = "Lnet/minecraft/world/level/block/state/properties/BooleanProperty;";
        String rule = "<26.4 get " + owner + ".FALLING:" + property + " Fluids26.falling";
        byte[] bytes = fallingFieldRead();
        ClassInfo info = ClassInfo.read(bytes);

        Rules old = Rules.of(rule);
        old.source("1.20.1");
        MethodInsnNode call = fallingCall(old.members(bytes, new Universe(List.of(Map.of(info.name, info)))));
        assertEquals("dev/universalcraft/shim/Fluids26", call.owner);
        assertEquals("falling", call.name);
        assertEquals("()" + property, call.desc);

        Rules current = Rules.of(rule);
        current.source("26.4");
        assertEquals(null, fallingCall(current.members(bytes, new Universe(List.of(Map.of(info.name, info))))));
    }
}
