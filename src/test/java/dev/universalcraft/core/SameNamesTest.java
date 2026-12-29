package dev.universalcraft.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SameNamesTest {
    @Test
    void onlyFixReleasesAreReadAlike() {
        assertTrue(ForgePath.sameNames("1.20", "1.20.1"));
        assertTrue(ForgePath.sameNames("1.20.1", "1.20"));
        assertTrue(ForgePath.sameNames("1.20.4", "1.20.4"));
        assertFalse(ForgePath.sameNames("1.20.1", "1.20.4"));
        assertFalse(ForgePath.sameNames("1.20", "1.20.2"));
        assertFalse(ForgePath.sameNames("1.20.4", "1.20.6"));
        assertFalse(ForgePath.sameNames("1.21.1", "1.21.4"));
        assertFalse(ForgePath.sameNames("1.19.2", "1.20.1"));
    }
}