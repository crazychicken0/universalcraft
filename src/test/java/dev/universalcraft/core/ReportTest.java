package dev.universalcraft.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReportTest {
    @Test
    void doesNotOfferToForceLoadBytecodeTheJvmWillReject() {
        Report report = new Report();
        report.blockers.add("bytecode the game would refuse: Example has a duplicate method");
        assertFalse(report.canLoadAnyway());
        assertTrue(report.verdict().contains("canLoad\tfalse"));
    }

    @Test
    void stillOffersForcedLoadForOtherConversionProblems() {
        Report report = new Report();
        report.blockers.add("a converted hook is not called by the target");
        assertTrue(report.canLoadAnyway());
    }
}
