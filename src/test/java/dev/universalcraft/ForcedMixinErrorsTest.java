package dev.universalcraft;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

class ForcedMixinErrorsTest {
    private static MethodNode hook(String name) {
        MethodNode m = new MethodNode(Opcodes.ACC_PRIVATE, name, "()V", null, null);
        AnnotationNode merged = new AnnotationNode("Lorg/spongepowered/asm/mixin/transformer/meta/MixinMerged;");
        merged.values = List.of("mixin", "mod.mixin.FooMixin");
        m.visibleAnnotations = List.of(merged);
        return m;
    }

    @Test
    void findsTheHookNothingCalls() {
        ClassNode target = new ClassNode();
        target.name = "game/Thing";
        MethodNode tick = new MethodNode(Opcodes.ACC_PUBLIC, "tick", "()V", null, null);
        tick.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "game/Thing", "handler$aaa000$mod$placed", "()V"));
        tick.instructions.add(new InsnNode(Opcodes.RETURN));
        target.methods.add(tick);
        target.methods.add(hook("handler$aaa000$mod$placed"));
        target.methods.add(hook("redirect$aaa001$mod$lost"));
        target.methods.add(hook("helper"));

        List<String[]> unused = ForcedMixinErrors.unused(target);

        assertEquals(1, unused.size());
        assertEquals("mod.mixin.FooMixin", unused.get(0)[0]);
        assertEquals("lost", unused.get(0)[1]);
    }
}
