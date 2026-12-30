package dev.universalcraft.core;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NeoAdapterTest {
    @Test
    void missingNeoForgeEventClassGetsTypedListenerFallback() {
        String event = "net/neoforged/neoforge/event/BuildCreativeModeTabContentsEvent";
        ClassWriter eventWriter = new ClassWriter(0);
        eventWriter.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, event, null, "net/neoforged/bus/api/Event", null);
        eventWriter.visitEnd();
        String helper = "net/neoforged/neoforge/event/SomeHelperEvent";
        ClassWriter helperWriter = new ClassWriter(0);
        helperWriter.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, helper, null, "java/lang/Object", null);
        helperWriter.visitEnd();
        Universe universe = new Universe(List.of(Map.of(
                event, ClassInfo.read(eventWriter.toByteArray()),
                helper, ClassInfo.read(helperWriter.toByteArray()))));

        assertTrue(NeoAdapter.isEventType(event, universe));
        assertFalse(NeoAdapter.isEventType(helper, universe));
        assertFalse(NeoAdapter.isEventType("example/mod/CustomEvent", universe));
    }
}
