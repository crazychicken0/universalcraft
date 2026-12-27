package org.apache.maven.artifact.versioning;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/** Written for UniversalCraft from Maven's documentation of version ranges. */
public class VersionRange {
    private final ArtifactVersion recommended;
    private final List<Restriction> restrictions;

    private VersionRange(ArtifactVersion recommended, List<Restriction> restrictions) {
        this.recommended = recommended;
        this.restrictions = restrictions;
    }

    public static VersionRange createFromVersion(String version) {
        return new VersionRange(new DefaultArtifactVersion(version), List.of());
    }

    public static VersionRange createFromVersionSpec(String spec) throws InvalidVersionSpecificationException {
        if (spec == null) return null;
        List<Restriction> out = new ArrayList<>();
        String rest = spec.strip();
        while (rest.startsWith("[") || rest.startsWith("(")) {
            int round = rest.indexOf(')'), square = rest.indexOf(']');
            int end = round < 0 ? square : square < 0 ? round : Math.min(round, square);
            if (end < 0) throw new InvalidVersionSpecificationException("Unbounded range: " + spec);
            out.add(restriction(rest.substring(0, end + 1), spec));
            rest = rest.substring(end + 1).strip();
            if (rest.startsWith(",")) rest = rest.substring(1).strip();
        }
        // NeoForge uses the empty range to mean any version.
        if (spec.isBlank()) return new VersionRange(null, List.of(Restriction.EVERYTHING));
        if (rest.isEmpty()) return new VersionRange(null, List.copyOf(out));
        if (!out.isEmpty()) throw new InvalidVersionSpecificationException("Only fully-qualified sets allowed in multiple set scenario: " + spec);
        return new VersionRange(new DefaultArtifactVersion(rest), List.of(Restriction.EVERYTHING));
    }

    private static Restriction restriction(String s, String spec) throws InvalidVersionSpecificationException {
        boolean from = s.startsWith("["), to = s.endsWith("]");
        String inner = s.substring(1, s.length() - 1).strip();
        int comma = inner.indexOf(',');
        if (comma < 0) {
            if (!from || !to) throw new InvalidVersionSpecificationException("Single version must be surrounded by []: " + spec);
            ArtifactVersion v = new DefaultArtifactVersion(inner);
            return new Restriction(v, true, v, true);
        }
        String a = inner.substring(0, comma).strip(), b = inner.substring(comma + 1).strip();
        ArtifactVersion low = a.isEmpty() ? null : new DefaultArtifactVersion(a), high = b.isEmpty() ? null : new DefaultArtifactVersion(b);
        if (low != null && high != null && high.compareTo(low) < 0) throw new InvalidVersionSpecificationException("Range defies version ordering: " + spec);
        return new Restriction(low, from, high, to);
    }

    public ArtifactVersion getRecommendedVersion() {
        return recommended;
    }

    public List<Restriction> getRestrictions() {
        return restrictions;
    }

    public boolean hasRestrictions() {
        return !restrictions.isEmpty() && recommended == null;
    }

    public boolean containsVersion(ArtifactVersion version) {
        return restrictions.stream().anyMatch(r -> r.containsVersion(version));
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof VersionRange r && Objects.equals(recommended, r.recommended) && restrictions.equals(r.restrictions);
    }

    @Override
    public int hashCode() {
        return Objects.hash(recommended, restrictions);
    }

    @Override
    public String toString() {
        return recommended != null ? recommended.toString() : restrictions.stream().map(Restriction::toString).collect(Collectors.joining(","));
    }
}
