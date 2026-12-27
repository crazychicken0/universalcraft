package dev.universalcraft.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A mixin method that the port leaves out fails the build unless it is listed with its reason (Port.droppedHooks). */
class PortDroppedTest {
    @TempDir
    Path dir;

    private final Set<String> mixins = Set.of("a/Mixin");

    @Test
    void aLostHookFails() {
        IOException e = assertThrows(IOException.class,
                () -> Port.droppedHooks(mixins, Map.of("a/Mixin.hook()V", "a/Gone"), null, "26.4"));
        assertTrue(e.getMessage().contains("a/Mixin.hook()V"));
        assertThrows(IOException.class, () -> Port.droppedHooks(mixins, Map.of("a/Mixin", "a/Gone"), null, "26.4"));
    }

    @Test
    void otherClassesMayLoseMethods() {
        assertDoesNotThrow(() -> Port.droppedHooks(mixins, Map.of("a/Shim.gone()V", "a/Gone", "a/Shim", "a/Gone"), null, "26.4"));
    }

    @Test
    void aListedLossPassesAndAStaleLineFails() throws IOException {
        Path file = Files.writeString(dir.resolve("dropped.txt"), "# comment\na/Mixin.hook()V no such thing there\n");
        assertDoesNotThrow(() -> Port.droppedHooks(mixins, Map.of("a/Mixin.hook()V", "a/Gone"), file.toString(), "26.4"));
        assertThrows(IOException.class, () -> Port.droppedHooks(mixins, Map.of(), file.toString(), "26.4"));
        Path bare = Files.writeString(dir.resolve("bare.txt"), "a/Mixin.hook()V\n");
        assertThrows(IOException.class, () -> Port.droppedHooks(mixins, Map.of("a/Mixin.hook()V", "a/Gone"), bare.toString(), "26.4"));
    }
}
