package dev.universalcraft.core;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * An "extend" rule gives a mod's class a shim as its superclass. A mixin must keep the game class: its superclass says
 * what its target extends, and Mixin refuses one the target does not have.
 */
class MixinSuperclassTest {
    private static String superclassAfter(boolean mixin) {
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "mod/Thing", null, "game/Old", null);
        if (mixin) {
            var a = w.visitAnnotation("Lorg/spongepowered/asm/mixin/Mixin;", false);
            var values = a.visitArray("value");
            values.visit(null, Type.getObjectType("game/Sub"));
            values.visitEnd();
            a.visitEnd();
        }
        w.visitEnd();
        Rules rules = Rules.of("extend game/Old dev/universalcraft/shim/C32Level");
        return new ClassReader(rules.classes(w.toByteArray(), Map.of())).getSuperName();
    }

    @Test
    void onlyOrdinaryClassesChangeTheirSuperclass() {
        assertEquals("dev/universalcraft/shim/C32Level", superclassAfter(false));
        assertEquals("game/Old", superclassAfter(true));
    }
}
