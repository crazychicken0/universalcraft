package net.minecraftforge.forgespi.language;

public interface IModInfo {
    String getModId();

    String getDisplayName();

    String getDescription();

    String getNamespace();

    org.apache.maven.artifact.versioning.ArtifactVersion getVersion();

    IModFileInfo getOwningFile();

    java.util.Optional<java.net.URL> getModURL();

    java.util.Optional<String> getLogoFile();
}
