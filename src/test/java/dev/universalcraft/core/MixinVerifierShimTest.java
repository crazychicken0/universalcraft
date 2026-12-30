package dev.universalcraft.core;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;

class MixinVerifierShimTest {
    @Test
    void accessorCanTargetAUniversalCraftShimThatPreservesTheOldField() {
        String target = "dev/universalcraft/shim/T20PotionBrewing";
        ClassNode mixin = new ClassNode();
        mixin.name = "mod/AccessorPotionBrewing";
        mixin.access = Opcodes.ACC_PUBLIC | Opcodes.ACC_INTERFACE | Opcodes.ACC_ABSTRACT;
        AnnotationNode mixinAnnotation = new AnnotationNode(Mixins.MIXIN + "Mixin;");
        mixinAnnotation.values = List.of("value", List.of(Type.getObjectType(target)));
        mixin.visibleAnnotations = List.of(mixinAnnotation);

        MethodNode accessor = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC | Opcodes.ACC_ABSTRACT,
                "getPotionMixes", "()Ljava/util/List;", null, null);
        AnnotationNode accessorAnnotation = new AnnotationNode(Mixins.MIXIN + "gen/Accessor;");
        accessorAnnotation.values = List.of("value", "POTION_MIXES");
        accessor.visibleAnnotations = List.of(accessorAnnotation);
        mixin.methods.add(accessor);

        Report report = new Report();
        new MixinVerifier(null, new Universe(List.of(Map.of())), null, false, report).verify(mixin);

        assertTrue(report.blockers.isEmpty(), () -> report.blockers.toString());
    }
}
