package org.apache.maven.artifact.versioning;

/** A version as Maven sees it. Written for UniversalCraft; only the shape and the documented ordering are Maven's. */
public interface ArtifactVersion extends Comparable<ArtifactVersion> {
    int getMajorVersion();

    int getMinorVersion();

    int getIncrementalVersion();

    int getBuildNumber();

    String getQualifier();

    void parseVersion(String version);
}
