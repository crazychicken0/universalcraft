package dev.universalcraft.shim;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class T20TriggersTest {
    @Test
    void matchesGameTriggerInstancesToTheirEnclosingTriggerType() {
        assertTrue(T20Triggers.instanceOwnedBy(Trigger.TriggerInstance.class, new Trigger()));
        assertFalse(T20Triggers.instanceOwnedBy(Trigger.TriggerInstance.class, new OtherTrigger()));
    }

    private static final class Trigger {
        private static final class TriggerInstance {}
    }

    private static final class OtherTrigger {}
}
