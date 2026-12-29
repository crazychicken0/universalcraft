package dev.universalcraft.core;

import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** A version limit cannot tell NeoForge mods from Forge 1.20.1 ones, so a rule may say it is NeoForge's. */
class RulesLoaderTest {
    @Test
    void aNeoForgeRuleLeavesAForgeModAloneAndStillChangesANeoForgeOne() throws IOException {
        Rules rules = Rules.load();
        rules.add("<1.21.2:neoforge class example/Old example/New".split(" "));

        rules.source("1.20.1", true);
        assertNull(rules.classRule("example/Old"));

        rules.sourceNeoForge("1.21.1");
        assertEquals("example/New", rules.classRule("example/Old"));

        rules.source("1.21.1");
        assertNull(rules.classRule("example/Old"), "a Fabric mod is not a NeoForge one");
    }
}
