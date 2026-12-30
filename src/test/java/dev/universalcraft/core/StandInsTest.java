package dev.universalcraft.core;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;

import java.util.HashMap;
import java.util.List;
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

    @Test
    void unknownNeoEventStandInDoesNotGuessItsBus() throws Exception {
        String event = "net/neoforged/neoforge/event/TagsUpdatedEvent";
        ClassWriter writer = new ClassWriter(0);
        writer.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "example/TagListener", null, "java/lang/Object", null);
        writer.visitField(Opcodes.ACC_PRIVATE, "event", "L" + event + ";", null, null).visitEnd();
        writer.visitEnd();
        Map<String, byte[]> files = new HashMap<>();
        files.put("example/TagListener.class", writer.toByteArray());

        StandIns.apply(files, new Universe(List.of(Map.of())), new Universe(List.of(Map.of())));

        byte[] standIn = files.get(StandIns.FOLDER + event + ".class");
        assertTrue(standIn != null, "a missing event reference should receive a stand-in");
        ClassNode node = new ClassNode();
        new ClassReader(standIn).accept(node, 0);
        assertEquals("net/neoforged/bus/api/Event", node.superName);
        assertEquals(List.of("dev/universalcraft/neo/UnknownBusEvent"), node.interfaces,
                "without source metadata the stand-in must defer bus validation");
    }
}
