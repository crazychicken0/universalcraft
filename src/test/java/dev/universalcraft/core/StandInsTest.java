package dev.universalcraft.core;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StandInsTest {
    @Test
    void movedClientInterfaceGetsServerSafeCommonParentStandIn() {
        String moved = "net/minecraft/client/renderer/block/BlockAndTintGetter";
        ClassWriter writer = new ClassWriter(0);
        writer.visit(Opcodes.V21, Opcodes.ACC_PUBLIC, "example/FluidPipeBlock", null, "java/lang/Object", null);
        writer.visitField(Opcodes.ACC_PRIVATE, "level", "L" + moved + ";", null, null).visitEnd();
        writer.visitEnd();

        Map<String, byte[]> files = new HashMap<>();
        files.put("example/FluidPipeBlock.class", writer.toByteArray());
        StandIns.moved(files);

        byte[] standIn = files.get("META-INF/universalcraft/standins/" + moved + ".class");
        assertTrue(standIn != null, "a forced mod's reference should get a stand-in");
        ClassNode node = new ClassNode();
        new ClassReader(standIn).accept(node, 0);
        assertTrue((node.access & Opcodes.ACC_INTERFACE) != 0);
        assertEquals("java/lang/Object", node.superName);
        assertEquals(java.util.List.of("net/minecraft/world/level/BlockAndLightGetter"), node.interfaces);
        assertTrue(node.fields.isEmpty());
        assertTrue(node.methods.isEmpty(), "server-side shim must not link to client rendering types");
    }
}
