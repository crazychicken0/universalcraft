package dev.universalcraft.neo;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NeoPayloadRegistryTest {
    @AfterEach
    void cleanup() {
        NeoPayloadRegistry.clear();
    }

    @Test
    void tracksDirectionsAndProtocols() {
        NeoPayloadRegistry.record(new NeoPayloadRegistry.Entry(
                "example:s2c", NeoPayloadRegistry.Protocol.PLAY, NeoPayloadRegistry.Direction.CLIENTBOUND, true, false));
        NeoPayloadRegistry.record(new NeoPayloadRegistry.Entry(
                "example:c2s", NeoPayloadRegistry.Protocol.PLAY, NeoPayloadRegistry.Direction.SERVERBOUND, false, false));
        NeoPayloadRegistry.record(new NeoPayloadRegistry.Entry(
                "example:both", NeoPayloadRegistry.Protocol.CONFIGURATION, NeoPayloadRegistry.Direction.BIDIRECTIONAL, true, true));

        assertTrue(NeoPayloadRegistry.isRegistered(NeoPayloadRegistry.Protocol.PLAY, "example:s2c", true));
        assertFalse(NeoPayloadRegistry.isRegistered(NeoPayloadRegistry.Protocol.PLAY, "example:s2c", false));
        assertFalse(NeoPayloadRegistry.isRegistered(NeoPayloadRegistry.Protocol.PLAY, "example:c2s", true));
        assertTrue(NeoPayloadRegistry.isRegistered(NeoPayloadRegistry.Protocol.PLAY, "example:c2s", false));
        assertTrue(NeoPayloadRegistry.isRegistered(NeoPayloadRegistry.Protocol.CONFIGURATION, "example:both", true));
        assertTrue(NeoPayloadRegistry.isRegistered(NeoPayloadRegistry.Protocol.CONFIGURATION, "example:both", false));
        assertFalse(NeoPayloadRegistry.isRegistered(NeoPayloadRegistry.Protocol.PLAY, "example:both", true));
        assertFalse(NeoPayloadRegistry.isRegistered(NeoPayloadRegistry.Protocol.PLAY, "example:missing", true));
        assertFalse(NeoPayloadRegistry.get(NeoPayloadRegistry.Protocol.PLAY, "example:c2s").mainThread());
    }

    @Test
    void parsesFlowsAndProtocols() {
        assertEquals(NeoPayloadRegistry.Direction.BIDIRECTIONAL, NeoPayloadRegistry.directionOf(null));
        assertEquals(NeoPayloadRegistry.Direction.BIDIRECTIONAL, NeoPayloadRegistry.directionOf(""));
        assertEquals(NeoPayloadRegistry.Direction.CLIENTBOUND, NeoPayloadRegistry.directionOf("CLIENTBOUND"));
        assertEquals(NeoPayloadRegistry.Direction.SERVERBOUND, NeoPayloadRegistry.directionOf("SERVERBOUND"));
        assertThrows(IllegalArgumentException.class, () -> NeoPayloadRegistry.directionOf("SIDEWAYS"));

        assertEquals(NeoPayloadRegistry.Protocol.PLAY, NeoPayloadRegistry.protocolOf("PLAY"));
        assertEquals(NeoPayloadRegistry.Protocol.CONFIGURATION, NeoPayloadRegistry.protocolOf("CONFIGURATION"));
        assertThrows(IllegalArgumentException.class, () -> NeoPayloadRegistry.protocolOf("LOGIN"));
    }

    @Test
    void filtersTrackingRecipientsWithAndWithoutSelf() {
        String self = "self";
        String other = "other";
        assertEquals(List.of(other), NeoPayloadRegistry.trackingRecipients(List.of(self, other), self, false));
        assertEquals(List.of(self, other), NeoPayloadRegistry.trackingRecipients(List.of(self, other), self, true));
        assertEquals(List.of(other, self), NeoPayloadRegistry.trackingRecipients(List.of(other), self, true));
    }

    @Test
    void deduplicatesWarningsAndDirectionLogs() {
        assertTrue(NeoPayloadRegistry.shouldWarnUnwired("example:missing"));
        assertFalse(NeoPayloadRegistry.shouldWarnUnwired("example:missing"));
        assertTrue(NeoPayloadRegistry.shouldLogReceive("example:ping", "client"));
        assertFalse(NeoPayloadRegistry.shouldLogReceive("example:ping", "client"));
        assertTrue(NeoPayloadRegistry.shouldLogReceive("example:ping", "server"));
        assertTrue(NeoPayloadRegistry.shouldLogSend("example:ping", "client"));
        assertFalse(NeoPayloadRegistry.shouldLogSend("example:ping", "client"));
    }
}
