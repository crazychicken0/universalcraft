package dev.universalcraft.core;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Forge mods without a minecraft dependency: the version comes from the Forge ranges and the pack format. */
class GuessForgeVersionTest {
    private static List<String> guess(String forge, String loader, int pack) {
        byte[] meta = pack == 0 ? null : ("{\"pack\": {\"pack_format\": " + pack + "}}").getBytes(StandardCharsets.UTF_8);
        return List.copyOf(SourceVersion.guessForge(forge, loader, meta));
    }

    @Test
    void thePackFormatNamesTheRelease() {
        assertEquals(List.of("1.20.1"), guess("[43.0.8,)", "[41,)", 15));
    }

    @Test
    void withoutOneEveryCommonReleaseFromTheOldestIsCompared() {
        assertEquals(List.of("1.19.2", "1.19.4", "1.20.1", "1.20.4"), guess("[43.0.8,)", "[41,)", 0));
        assertEquals(List.of("1.20.1", "1.20.4"), guess(null, "[47,)", 0));
    }

    @Test
    void aPackFormatOlderThanTheOldestForgeIsNotBelieved() {
        assertEquals(List.of("1.20.1", "1.20.4"), guess("[47,)", null, 9));
    }

    @Test
    void nothingToGoBy() {
        assertEquals(List.of(), guess(null, "*", 15));
    }
}
