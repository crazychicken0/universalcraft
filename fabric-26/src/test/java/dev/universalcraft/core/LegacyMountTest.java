package dev.universalcraft.core;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LegacyMountTest {
    @Test
    void transientMountsKeepSerializableTypesForServerRiding() throws IOException, NoSuchMethodException {
        // Building another entity type after bootstrap would mutate the frozen game registry.
        var registry = new ClassNode();
        try (var stream = getClass().getResourceAsStream(
                "/dev/universalcraft/legacy/forge/fml/common/registry/EntityRegistry.class")) {
            new ClassReader(stream).accept(registry, 0);
        }
        var registration = registry.methods.stream().filter(m -> m.name.equals("registerModEntity")).findFirst().orElseThrow();
        var calls = new HashSet<String>();
        for (var instruction : registration.instructions) {
            if (instruction instanceof MethodInsnNode call && call.owner.equals("net/minecraft/world/entity/EntityType$Builder")) {
                calls.add(call.name);
            }
        }
        assertTrue(calls.contains("build"));
        assertTrue(calls.contains("noSummon"));
        assertFalse(calls.contains("noSave"), "26.4 rejects passengers on non-serializable vehicle types");
        assertEquals(boolean.class, dev.universalcraft.legacy.LegacyMount.class.getDeclaredMethod("shouldBeSaved").getReturnType());
    }

    @Test
    void playerAndSeatCallsResolveThroughTheActualEntityHierarchy() throws IOException {
        var layer = new Forge112(Files.readAllLines(Path.of("src/main/resources/universalcraft/forge112/classes.txt")), name -> {
            try (var stream = getClass().getResourceAsStream("/" + name + ".class")) {
                return stream == null ? null : ClassInfo.read(stream.readAllBytes());
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        });
        var seat = new ClassNode();
        seat.superName = "dev/universalcraft/legacy/LegacyMount";
        var method = new MethodNode();
        seat.methods.add(method);
        var ride = new MethodInsnNode(Opcodes.INVOKEVIRTUAL, layer.map("net/minecraft/entity/player/EntityPlayer"),
                "func_184220_m", "(L" + layer.map("net/minecraft/entity/Entity") + ";)Z", false);
        var occupied = new MethodInsnNode(Opcodes.INVOKEVIRTUAL, seat.superName, "func_184207_aI", "()Z", false);
        method.instructions.add(ride);
        method.instructions.add(occupied);
        layer.rewrite(seat);
        assertEquals("dev/universalcraft/legacy/game/LEntity", ride.owner);
        assertEquals(ride.owner, occupied.owner);
        var report = new Report();
        layer.check(List.of(seat), report);
        assertTrue(report.blockers.isEmpty(), report.blockers::toString);
    }
}
