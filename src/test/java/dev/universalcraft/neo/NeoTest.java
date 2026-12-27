package dev.universalcraft.neo;

import dev.universalcraft.forge.ConfigFile;
import org.apache.maven.artifact.versioning.DefaultArtifactVersion;
import org.apache.maven.artifact.versioning.VersionRange;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NeoTest {
    private static int cmp(String a, String b) {
        return Integer.signum(new DefaultArtifactVersion(a).compareTo(new DefaultArtifactVersion(b)));
    }

    @Test
    void versionsOrderAsMavenDocuments() {
        assertEquals(0, cmp("1.0", "1.0.0"));
        assertEquals(0, cmp("1.0-ga", "1"));
        assertEquals(-1, cmp("1.0-alpha1", "1.0-beta1"));
        assertEquals(-1, cmp("1.0-rc1", "1.0-SNAPSHOT"));
        assertEquals(-1, cmp("1.0-SNAPSHOT", "1.0"));
        assertEquals(-1, cmp("1.0", "1.0-sp"));
        assertEquals(-1, cmp("1.9", "1.10"));
        assertEquals(-1, cmp("21.1.9", "21.10.64"));
        assertEquals(1, cmp("1.0.1", "1.0"));
    }

    @Test
    void rangesContainWhatTheySay() throws Exception {
        VersionRange r = VersionRange.createFromVersionSpec("[21.10,)");
        assertTrue(r.containsVersion(new DefaultArtifactVersion("21.10.64")));
        assertFalse(r.containsVersion(new DefaultArtifactVersion("21.9.5")));
        VersionRange exact = VersionRange.createFromVersionSpec("[1.21.10]");
        assertTrue(exact.containsVersion(new DefaultArtifactVersion("1.21.10")));
        assertFalse(exact.containsVersion(new DefaultArtifactVersion("1.21.11")));
        VersionRange two = VersionRange.createFromVersionSpec("(,1.0),(1.0,2]");
        assertFalse(two.containsVersion(new DefaultArtifactVersion("1.0")));
        assertTrue(two.containsVersion(new DefaultArtifactVersion("2")));
        assertTrue(VersionRange.createFromVersionSpec("").containsVersion(new DefaultArtifactVersion("5")));
    }

    @Test
    @SuppressWarnings("unchecked")
    void modsTomlTablesNestUnderTheLastArrayEntry() {
        Map<String, Object> t = ConfigFile.parseTables("""
                modLoader="javafml"
                [[mods]]
                modId="a"
                [[mods]]
                modId="b"
                [mods."b:options"]
                x = { y = 1, z = "q" }
                [[dependencies.b]]
                modId="a"
                type="required"
                """);
        List<Map<String, Object>> mods = (List<Map<String, Object>>) t.get("mods");
        assertEquals(2, mods.size());
        assertEquals(Map.of("x", Map.of("y", 1, "z", "q")), mods.get(1).get("b:options"));
        assertEquals("a", new NeoTable(t).getConfigList("dependencies", "b").get(0).getConfigElement("modId").orElseThrow());
        assertThrows(IllegalArgumentException.class, () -> ConfigFile.parse("[[a]]"));
    }
}
