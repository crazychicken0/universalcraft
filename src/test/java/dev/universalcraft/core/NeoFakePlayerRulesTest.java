package dev.universalcraft.core;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;

import java.io.IOException;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NeoFakePlayerRulesTest {
    @Test
    void carriedModelDataStillUsesTheSharedClientApiType() {
        String original = "net/neoforged/neoforge/client/model/data/ModelData";
        String replacement = "net/minecraftforge/client/model/data/ModelData";
        Rules rules = Rules.of("<26.4:neoforge class " + original + " " + replacement);
        rules.sourceNeoForge("1.21.1");
        rules.preferProvidedClasses(java.util.Set.of(original));
        assertEquals(replacement, rules.classRule(original));
    }

    @Test
    void neoforgeFakePlayerSubclassUsesTheTargetEntityClass() throws IOException {
        Rules rules = Rules.load();
        rules.sourceNeoForge("1.21.1");
        ClassWriter writer = new ClassWriter(0);
        writer.visit(Opcodes.V21, Opcodes.ACC_PUBLIC, "mod/AutomationFakePlayer", null,
                "net/neoforged/neoforge/common/util/FakePlayer", null);
        writer.visitEnd();

        ClassNode converted = new ClassNode();
        new ClassReader(rules.classes(writer.toByteArray(), Map.of())).accept(converted, 0);

        assertEquals("net/fabricmc/fabric/api/entity/FakePlayer", converted.superName);
        rules.preferProvidedClasses(java.util.Set.of("net/neoforged/neoforge/common/util/FakePlayer"));
        ClassNode withLibrary = new ClassNode();
        new ClassReader(rules.classes(writer.toByteArray(), Map.of())).accept(withLibrary, 0);
        assertEquals("net/neoforged/neoforge/common/util/FakePlayer", withLibrary.superName);
        rules.sourceNeoForge("1.21.1");
        assertEquals(converted.superName, rules.classRule(withLibrary.superName));
    }
}
