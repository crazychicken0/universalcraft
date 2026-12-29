package dev.universalcraft.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

class GameTagsTest {
    private static final String TAGS = "net/minecraft/tags/ItemTags", KEY = "Lnet/minecraft/tags/TagKey;";

    private static ClassNode type(String name, MethodNode m) {
        ClassNode c = new ClassNode();
        c.version = Opcodes.V21;
        c.name = name;
        c.superName = "java/lang/Object";
        c.methods.add(m);
        return c;
    }

    @Test
    void aDroppedConstantIsMadeFromItsOldId() {
        MethodNode init = new MethodNode(Opcodes.ACC_STATIC, "<clinit>", "()V", null, null);
        init.instructions.add(new LdcInsnNode("stairs"));
        init.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, TAGS, "bind", "(Ljava/lang/String;)" + KEY));
        init.instructions.add(new FieldInsnNode(Opcodes.PUTSTATIC, TAGS, "STAIRS", KEY));
        ClassNode old = type(TAGS, init);

        MethodNode use = new MethodNode(Opcodes.ACC_STATIC, "use", "()Ljava/lang/Object;", null, null);
        use.instructions.add(new FieldInsnNode(Opcodes.GETSTATIC, TAGS, "STAIRS", KEY));
        use.instructions.add(new InsnNode(Opcodes.ARETURN));
        use.maxStack = 1;
        ClassWriter w = new ClassWriter(0);
        type("mod/A", use).accept(w);

        ClassWriter now = new ClassWriter(0);
        ClassNode tags = type(TAGS, new MethodNode(Opcodes.ACC_STATIC, "x", "()V", null, null));
        tags.accept(now);
        Universe universe = new Universe(List.of(Map.of(TAGS, ClassInfo.read(now.toByteArray()))));

        GameTags rewrite = new GameTags(name -> name.equals(TAGS) ? old : null);
        ClassNode out = new ClassNode();
        new ClassReader(rewrite.apply(w.toByteArray(), universe)).accept(out, 0);

        assertEquals("[item/minecraft:stairs]", rewrite.used.toString());
        assertEquals("minecraft:stairs", ((LdcInsnNode) out.methods.get(0).instructions.get(1)).cst);
    }
}
