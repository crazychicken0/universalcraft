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

    @Test
    void namesInAMixinsAnnotationsFollowAMovedClass() {
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "mod/Thing", null, "java/lang/Object", null);
        var a = w.visitAnnotation("Lorg/spongepowered/asm/mixin/Mixin;", false);
        var targets = a.visitArray("targets");
        targets.visit(null, "game.Old");
        targets.visit(null, "Lgame/Old;tick(Lgame/Old;I)V");
        targets.visit(null, "game.Older");
        targets.visitEnd();
        a.visitEnd();
        w.visitEnd();
        byte[] out = Rules.of("class game/Old game/New").classes(w.toByteArray(), Map.of());
        java.util.List<Object> seen = new java.util.ArrayList<>();
        new ClassReader(out).accept(new org.objectweb.asm.ClassVisitor(Opcodes.ASM9) {
            @Override
            public org.objectweb.asm.AnnotationVisitor visitAnnotation(String desc, boolean visible) {
                return new org.objectweb.asm.AnnotationVisitor(Opcodes.ASM9) {
                    @Override
                    public org.objectweb.asm.AnnotationVisitor visitArray(String name) {
                        return new org.objectweb.asm.AnnotationVisitor(Opcodes.ASM9) {
                            @Override
                            public void visit(String n, Object value) {
                                seen.add(value);
                            }
                        };
                    }
                };
            }
        }, 0);
        assertEquals(java.util.List.of("game.New", "Lgame/New;tick(Lgame/New;I)V", "game.Older"), seen);
    }
}