package org.apache.maven.artifact.versioning;

import java.util.Objects;

public class Restriction {
    public static final Restriction EVERYTHING = new Restriction(null, false, null, false);

    private final ArtifactVersion lower, upper;
    private final boolean lowerInclusive, upperInclusive;

    public Restriction(ArtifactVersion lowerBound, boolean lowerBoundInclusive, ArtifactVersion upperBound, boolean upperBoundInclusive) {
        lower = lowerBound;
        lowerInclusive = lowerBoundInclusive;
        upper = upperBound;
        upperInclusive = upperBoundInclusive;
    }

    public ArtifactVersion getLowerBound() {
        return lower;
    }

    public boolean isLowerBoundInclusive() {
        return lowerInclusive;
    }

    public ArtifactVersion getUpperBound() {
        return upper;
    }

    public boolean isUpperBoundInclusive() {
        return upperInclusive;
    }

    public boolean containsVersion(ArtifactVersion version) {
        if (lower != null) {
            int c = lower.compareTo(version);
            if (c > 0 || c == 0 && !lowerInclusive) return false;
        }
        if (upper != null) {
            int c = upper.compareTo(version);
            return c > 0 || c == 0 && upperInclusive;
        }
        return true;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Restriction r && Objects.equals(lower, r.lower) && Objects.equals(upper, r.upper)
                && lowerInclusive == r.lowerInclusive && upperInclusive == r.upperInclusive;
    }

    @Override
    public int hashCode() {
        return Objects.hash(lower, upper, lowerInclusive, upperInclusive);
    }

    @Override
    public String toString() {
        return (lowerInclusive ? "[" : "(") + (lower == null ? "" : lower) + "," + (upper == null ? "" : upper) + (upperInclusive ? "]" : ")");
    }
}
