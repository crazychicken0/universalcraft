package dev.universalcraft.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class VersionRangesTest {
    @Test
    void mavenRanges() {
        assertTrue(VersionRanges.maven("[1.11.113,)", "1.11.128"));
        assertFalse(VersionRanges.maven("[1.11.113,)", "1.11.100"));
        assertTrue(VersionRanges.maven("[1.0,2.0)", "1.0"));
        assertFalse(VersionRanges.maven("[1.0,2.0)", "2.0"));
        assertFalse(VersionRanges.maven("(1.0,2.0]", "1.0"));
        assertTrue(VersionRanges.maven("(,3.0]", "3.0"));
        assertFalse(VersionRanges.maven("(,3.0]", "3.0.1"));
        assertTrue(VersionRanges.maven("[1.0]", "1.0.0"));
        assertFalse(VersionRanges.maven("[1.0]", "1.1"));
        assertTrue(VersionRanges.maven("[1.0,1.5),[2.0,)", "2.3"));
        assertFalse(VersionRanges.maven("[1.0,1.5),[2.0,)", "1.7"));
        assertTrue(VersionRanges.maven("1.2", "0.1"), "a plain version is only a preference");
        assertTrue(VersionRanges.maven("", "0.1"));
        assertFalse(VersionRanges.maven("[1.9,)", "1.10-beta") && VersionRanges.maven("[1.10,)", "1.10-beta"));
        assertTrue(VersionRanges.compare("1.10", "1.9") > 0);
    }

    @Test
    void fabricPredicates() {
        assertTrue(VersionRanges.fabric(">=1.2", "1.2.0+mc1.20.1"));
        assertFalse(VersionRanges.fabric(">=1.2 <2", "2.0"));
        assertTrue(VersionRanges.fabric("*", "1"));
        assertTrue(VersionRanges.fabric("~1.2", "9"), "what is not understood holds");
    }

    @Test
    void neoForgeRangesCompareModVersionAcrossMinecraftPatchVersions() {
        assertTrue(VersionRanges.neoForge("[1.21-3.1.3,)", "1.21.1-3.3.0"));
        assertFalse(VersionRanges.neoForge("[1.21-3.4.0,)", "1.21.1-3.3.0"));
        assertTrue(VersionRanges.neoForge("[1.21.1-3.3.0]", "1.21.1-3.3.0"));
    }

    @Test
    void reportNamesTheMismatchAndLeftOutMixins() {
        Report r = new Report();
        r.modId = "a";
        r.requires.add("b");
        r.range("b", "[2,)", "1.0");
        r.broken("x/y/FooMixin", "", ForcedMixins.Fix.MIXIN);
        r.broken("x/y/BarMixin", "go(I)V", ForcedMixins.Fix.OPTIONAL);
        String v = r.verdict();
        assertTrue(v.contains("problems\t1\n") && v.contains("canLoad\ttrue\n"));
        assertTrue(v.contains("range\tb\t[2,)\t1.0\n"));
        assertTrue(v.contains("leftout\tFooMixin\n") && v.contains("optional\tBarMixin.go\n"));
    }
}
