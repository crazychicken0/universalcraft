package dev.universalcraft.client;

import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModelProbeReportTest {
    @Test
    void menuCountsUnboundRegistrationsWithoutClaimingAnItemModelPass() {
        var items = Set.of(Identifier.parse("example:tool"), Identifier.parse("minecraft:stone"));
        var loaded = Set.of("example", "library");
        assertEquals("""
                MENU_PASS
                MOD library loaded items=0 componentsBound=0 unbound=0
                MOD example loaded items=1 componentsBound=0 unbound=1
                """, ModelProbeReport.menu("library,example+", loaded, items, id -> false));

        var joined = ModelProbeReport.run("library,example+", loaded, items, id -> "unbound item components after join");
        assertTrue(joined.startsWith("MODELS_FAIL\n"));
        assertTrue(joined.contains("FAIL example:tool unbound item components after join"));
    }

    @Test
    void menuRequiresEveryRequestedModAndRegistration() {
        String result = ModelProbeReport.menu("library,example+", Set.of("example"), Set.of(), id -> true);

        assertTrue(result.startsWith("MENU_FAIL\n"));
        assertTrue(result.contains("FAIL library mod not loaded"));
        assertTrue(result.contains("FAIL example no registered items"));
    }

    @Test
    void acceptsAnItemlessLibraryAndInspectsOnlyRequestedNamespaces() {
        String result = ModelProbeReport.run("library,example+", Set.of("library", "example"),
                Set.of(Identifier.parse("example:tool"), Identifier.parse("minecraft:stone")), id -> null);

        assertEquals("""
                MODELS_PASS
                MOD library loaded items=0 passed=0 failed=0
                MOD example loaded items=1 passed=1 failed=0
                OK example:tool
                """, result);
    }

    @Test
    void missingModAndEmptyContentModBothFail() {
        String result = ModelProbeReport.run("library,example+", Set.of("example"), Set.of(), id -> null);

        assertTrue(result.startsWith("MODELS_FAIL\n"));
        assertTrue(result.contains("FAIL library mod not loaded"));
        assertTrue(result.contains("FAIL example no registered items"));
    }

    @Test
    void recordsBrokenModelsAndChecksTheRemainingItemsAfterALinkageError() {
        String result = ModelProbeReport.run("example+", Set.of("example"),
                Set.of(Identifier.parse("example:a"), Identifier.parse("example:b"), Identifier.parse("example:c")),
                id -> switch (id.getPath()) {
                    case "a" -> throw new NoSuchMethodError("draw");
                    case "b" -> "missing texture";
                    default -> null;
                });

        assertTrue(result.startsWith("MODELS_FAIL\nMOD example loaded items=3 passed=1 failed=2\n"));
        assertTrue(result.contains("FAIL example:a java.lang.NoSuchMethodError: draw"));
        assertTrue(result.contains("FAIL example:b missing texture"));
        assertTrue(result.contains("OK example:c"));
    }
}
